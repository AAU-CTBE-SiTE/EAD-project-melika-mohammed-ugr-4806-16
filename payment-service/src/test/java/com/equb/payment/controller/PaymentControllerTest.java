package com.equb.payment.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.equb.payment.TestTokens;
import com.equb.payment.config.SecurityConfig;
import com.equb.payment.config.SecurityErrorHandler;
import com.equb.payment.dto.PageResponse;
import com.equb.payment.dto.PaymentResponse;
import com.equb.payment.dto.PaymentSummaryResponse;
import com.equb.payment.dto.SubmitPaymentRequest;
import com.equb.payment.entity.PaymentStatus;
import com.equb.payment.exception.EqubNotFoundException;
import com.equb.payment.exception.EqubServiceUnavailableException;
import com.equb.payment.exception.NotAMemberException;
import com.equb.payment.exception.NotCollectingException;
import com.equb.payment.exception.PaymentAlreadyExistsException;
import com.equb.payment.exception.PaymentNotFoundException;
import com.equb.payment.exception.WrongAmountException;
import com.equb.payment.exception.WrongPaymentStateException;
import com.equb.payment.service.PaymentService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

// Starts only the web layer. Uses real signed tokens, so the decoder and the role converter are tested too.
@WebMvcTest({PaymentController.class, InternalPaymentController.class})
@Import({SecurityConfig.class, SecurityErrorHandler.class})
class PaymentControllerTest {

    private static final String ADMIN = TestTokens.create(1, "admin", "ADMIN");
    private static final String USER = TestTokens.create(7, "abebe", "USER");

    private static final String SUMMARY = "/internal/payments/summary?equbId=5&round=3";
    private static final String VALID_BODY = """
            {"equbId": 5, "amount": 500.50, "reference": "TX-1"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    private static PaymentResponse paymentWith(PaymentStatus status) {
        return new PaymentResponse(10L, 5L, 3, 7L, "abebe", new BigDecimal("500.50"), "TX-1", status,
                Instant.parse("2027-01-10T09:00:00Z"), null, null);
    }

    private ResultActions perform(String token, MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    private ResultActions submit(String token, String body) throws Exception {
        return perform(token, post("/api/payments").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static void expectProblem(ResultActions result, int status) throws Exception {
        result.andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    // --- Who may do what ---

    @ParameterizedTest
    @CsvSource({
            "GET, /api/payments", "POST, /api/payments", "POST, /api/payments/10/confirm",
            "POST, /api/payments/10/reject", "GET, " + SUMMARY})
    void noTokenReturns401(String method, String path) throws Exception {
        ResultActions result = mockMvc.perform(method.equals("GET") ? get(path) : post(path));

        expectProblem(result, 401);
        result.andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"));
        verifyNoInteractions(paymentService);
    }

    static Stream<String> badTokens() {
        Instant later = Instant.now().plusSeconds(3600);
        Instant twoHoursAgo = Instant.now().minusSeconds(7200);
        return Stream.of(
                "not-a-token",
                TestTokens.create("another-secret-with-more-than-32-characters", 7, "abebe", "USER", later),
                TestTokens.create(TestTokens.SECRET, 7, "abebe", "USER", twoHoursAgo));
    }

    @ParameterizedTest
    @MethodSource("badTokens")
    void brokenForgedOrExpiredTokenReturns401(String token) throws Exception {
        expectProblem(perform(token, get("/api/payments")), 401);
        verifyNoInteractions(paymentService);
    }

    @Test
    void adminCannotSubmit() throws Exception {
        expectProblem(submit(ADMIN, VALID_BODY), 403);
        verifyNoInteractions(paymentService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"confirm", "reject"})
    void userCannotConfirmOrReject(String action) throws Exception {
        expectProblem(perform(USER, post("/api/payments/10/" + action)), 403);
        verifyNoInteractions(paymentService);
    }

    // --- Submit ---

    // The body tries to choose the user, the round and the status. Only the token and equb-service decide them.
    @Test
    void submitUsesTheUserFromTheTokenAndIgnoresExtraFields() throws Exception {
        when(paymentService.submit(new SubmitPaymentRequest(5L, new BigDecimal("500.50"), "TX-1"), 7L, "abebe"))
                .thenReturn(paymentWith(PaymentStatus.SUBMITTED));

        submit(USER, """
                {"equbId": 5, "amount": 500.50, "reference": "TX-1",
                 "userId": 8, "username": "sara", "roundNo": 9, "status": "CONFIRMED"}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.roundNo").value(3))
                .andExpect(jsonPath("$.userId").value(7))
                .andExpect(jsonPath("$.status").value("SUBMITTED"));
    }

    @Test
    void emptySubmitReturns400WithOneMessagePerField() throws Exception {
        submit(USER, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.equbId").exists())
                .andExpect(jsonPath("$.errors.amount").exists())
                .andExpect(jsonPath("$.errors.reference").exists());
        verifyNoInteractions(paymentService);
    }

    @ParameterizedTest
    @CsvSource({
            "amount, 0, TX-1",
            "amount, 10.555, TX-1",
            "reference, 500, ' '"})
    void wrongFieldsReturn400(String field, String amount, String reference) throws Exception {
        submit(USER, """
                {"equbId": 5, "amount": %s, "reference": "%s"}
                """.formatted(amount, reference))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors." + field).exists());
        verifyNoInteractions(paymentService);
    }

    static Stream<Arguments> submitErrors() {
        return Stream.of(
                Arguments.of(new EqubNotFoundException(5L), 404),
                Arguments.of(new NotAMemberException(), 403),
                Arguments.of(new NotCollectingException(), 409),
                Arguments.of(new PaymentAlreadyExistsException(), 409),
                Arguments.of(new EqubServiceUnavailableException(new RuntimeException("secret detail")), 503));
    }

    @ParameterizedTest
    @MethodSource("submitErrors")
    void eachErrorHasItsOwnStatus(RuntimeException error, int status) throws Exception {
        when(paymentService.submit(any(), any(), any())).thenThrow(error);

        ResultActions result = submit(USER, VALID_BODY);

        expectProblem(result, status);
        result.andExpect(jsonPath("$.detail").value(error.getMessage()));
    }

    @Test
    void wrongAmountReturns400OnThatField() throws Exception {
        when(paymentService.submit(any(), any(), any()))
                .thenThrow(new WrongAmountException(new BigDecimal("500.00")));

        ResultActions result = submit(USER, VALID_BODY);

        expectProblem(result, 400);
        result.andExpect(jsonPath("$.errors.amount").value("must be exactly 500.00"));
    }

    // --- Confirm and reject ---

    @Test
    void adminConfirmsAndRejectsWithTheIdFromTheToken() throws Exception {
        when(paymentService.confirm(10L, 1L)).thenReturn(paymentWith(PaymentStatus.CONFIRMED));
        when(paymentService.reject(10L, 1L)).thenReturn(paymentWith(PaymentStatus.REJECTED));

        perform(ADMIN, post("/api/payments/10/confirm"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));
        perform(ADMIN, post("/api/payments/10/reject"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REJECTED"));
    }

    static Stream<Arguments> decideErrors() {
        return Stream.of(
                Arguments.of(new PaymentNotFoundException(10L), 404),
                Arguments.of(new WrongPaymentStateException("confirm", PaymentStatus.REJECTED), 409),
                Arguments.of(new ObjectOptimisticLockingFailureException("Payment", 10L), 409));
    }

    @ParameterizedTest
    @MethodSource("decideErrors")
    void failedConfirmHasTheRightStatus(RuntimeException error, int status) throws Exception {
        when(paymentService.confirm(10L, 1L)).thenThrow(error);

        expectProblem(perform(ADMIN, post("/api/payments/10/confirm")), status);
    }

    // --- Read ---

    // null means "every user". Only the ADMIN may get it.
    @Test
    void adminListsEveryUserAndAUserOnlyThemselves() throws Exception {
        when(paymentService.findPayments(null, null, null, 0, 20)).thenReturn(
                new PageResponse<>(List.of(paymentWith(PaymentStatus.SUBMITTED)), 0, 20, 1, 1));
        when(paymentService.findPayments(7L, 5L, PaymentStatus.SUBMITTED, 2, 10)).thenReturn(
                new PageResponse<>(List.of(), 2, 10, 0, 0));

        perform(ADMIN, get("/api/payments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(10));
        perform(USER, get("/api/payments?equbId=5&status=SUBMITTED&page=2&size=10&userId=8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(2));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "/api/payments?page=-1", "/api/payments?size=0", "/api/payments?size=101", "/api/payments?status=BROKEN",
            "/internal/payments/summary?equbId=5", "/internal/payments/summary?round=3"})
    void wrongParametersReturn400(String path) throws Exception {
        expectProblem(perform(USER, get(path)), 400);
        verifyNoInteractions(paymentService);
    }

    @Test
    void onlyTheAdminSeesTheUserIdsInTheSummary() throws Exception {
        when(paymentService.summaryForAdmin(5L, 3)).thenReturn(new PaymentSummaryResponse(1, List.of(7L), null));
        when(paymentService.summaryForUser(5L, 3, 7L)).thenReturn(
                new PaymentSummaryResponse(1, null, PaymentStatus.CONFIRMED));

        perform(ADMIN, get(SUMMARY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmedCount").value(1))
                .andExpect(jsonPath("$.confirmedUserIds[0]").value(7))
                .andExpect(jsonPath("$.ownStatus").doesNotExist());
        perform(USER, get(SUMMARY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.confirmedCount").value(1))
                .andExpect(jsonPath("$.confirmedUserIds").doesNotExist())
                .andExpect(jsonPath("$.ownStatus").value("CONFIRMED"));
    }
}
