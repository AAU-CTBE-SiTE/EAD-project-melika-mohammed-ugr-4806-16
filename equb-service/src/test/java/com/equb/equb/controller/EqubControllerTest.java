package com.equb.equb.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.equb.equb.TestTokens;
import com.equb.equb.config.SecurityConfig;
import com.equb.equb.config.SecurityErrorHandler;
import com.equb.equb.dto.CreateEqubRequest;
import com.equb.equb.dto.EqubDetailResponse;
import com.equb.equb.dto.EqubResponse;
import com.equb.equb.dto.MemberResponse;
import com.equb.equb.dto.MyEqubResponse;
import com.equb.equb.dto.PageResponse;
import com.equb.equb.dto.RoundResponse;
import com.equb.equb.entity.EqubStatus;
import com.equb.equb.entity.RoundStatus;
import com.equb.equb.exception.AlreadyMemberException;
import com.equb.equb.exception.EqubFullException;
import com.equb.equb.exception.EqubNotFoundException;
import com.equb.equb.exception.MemberLimitTooHighException;
import com.equb.equb.exception.NotEnoughMembersException;
import com.equb.equb.exception.WrongEqubStateException;
import com.equb.equb.service.EqubService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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
@WebMvcTest(EqubController.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class})
class EqubControllerTest {

    private static final String ADMIN = TestTokens.create(1, "admin", "ADMIN");
    private static final String USER = TestTokens.create(7, "abebe", "USER");

    private static final String VALID_BODY = """
            {"name": "Family", "contributionAmount": 500.50, "memberLimit": 3, "roundDays": 30}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EqubService equbService;

    private static EqubResponse equbWith(EqubStatus status) {
        return new EqubResponse(5L, "Family", new BigDecimal("500.50"), 3, 30, null, status, 1L, 2, 1);
    }

    private ResultActions perform(String token, MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    private ResultActions create(String token, String body) throws Exception {
        return perform(token, post("/api/equbs").contentType(MediaType.APPLICATION_JSON).content(body));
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
            "GET, /api/equbs", "GET, /api/equbs/5", "POST, /api/equbs",
            "GET, /api/equbs/mine", "GET, /api/equbs/5/rounds", "POST, /api/equbs/5/start",
            "POST, /api/equbs/5/open", "POST, /api/equbs/5/cancel", "POST, /api/equbs/5/join"})
    void noTokenReturns401(String method, String path) throws Exception {
        ResultActions result = mockMvc.perform(method.equals("GET") ? get(path) : post(path));

        expectProblem(result, 401);
        result.andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"));
        verifyNoInteractions(equbService);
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
        expectProblem(perform(token, get("/api/equbs")), 401);
        verifyNoInteractions(equbService);
    }

    @Test
    void userCannotCreate() throws Exception {
        expectProblem(create(USER, VALID_BODY), 403);
        verifyNoInteractions(equbService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"open", "cancel", "start"})
    void userCannotOpenCancelOrStart(String action) throws Exception {
        expectProblem(perform(USER, post("/api/equbs/5/" + action)), 403);
        verifyNoInteractions(equbService);
    }

    @Test
    void adminCannotJoin() throws Exception {
        expectProblem(perform(ADMIN, post("/api/equbs/5/join")), 403);
        verifyNoInteractions(equbService);
    }

    // These have no controller in this test, so 404 proves that security let them through.
    @ParameterizedTest
    @ValueSource(strings = {"/actuator/health", "/actuator/refresh", "/v3/api-docs"})
    void openPathsNeedNoToken(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isNotFound());
    }

    // --- Create, open, cancel and join ---

    @Test
    void createReturns201AndUsesTheAdminIdFromTheToken() throws Exception {
        CreateEqubRequest request = new CreateEqubRequest("Family", new BigDecimal("500.50"), 3, 30);
        when(equbService.create(request, 1L)).thenReturn(equbWith(EqubStatus.DRAFT));

        create(ADMIN, VALID_BODY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.contributionAmount").value(500.50))
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void emptyCreateReturns400WithOneMessagePerField() throws Exception {
        create(ADMIN, "{}")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.contributionAmount").exists())
                .andExpect(jsonPath("$.errors.memberLimit").exists())
                .andExpect(jsonPath("$.errors.roundDays").exists());
        verifyNoInteractions(equbService);
    }

    @ParameterizedTest
    @CsvSource({
            "contributionAmount, 0, 3, 30",
            "contributionAmount, 10.555, 3, 30",
            "memberLimit, 500, 1, 30",
            "roundDays, 500, 3, 0"})
    void wrongNumbersReturn400(String field, String amount, String limit, String days) throws Exception {
        create(ADMIN, """
                {"name": "Family", "contributionAmount": %s, "memberLimit": %s, "roundDays": %s}
                """.formatted(amount, limit, days))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors." + field).exists());
        verifyNoInteractions(equbService);
    }

    @Test
    void memberLimitAboveTheSettingReturns400OnThatField() throws Exception {
        when(equbService.create(any(), any())).thenThrow(new MemberLimitTooHighException(12));

        ResultActions result = create(ADMIN, VALID_BODY);

        expectProblem(result, 400);
        result.andExpect(jsonPath("$.errors.memberLimit").value("must be less than or equal to 12"));
    }

    @Test
    void adminOpensAndCancels() throws Exception {
        when(equbService.open(5L)).thenReturn(equbWith(EqubStatus.OPEN));
        when(equbService.cancel(5L)).thenReturn(equbWith(EqubStatus.CANCELLED));

        perform(ADMIN, post("/api/equbs/5/open"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("OPEN"));
        perform(ADMIN, post("/api/equbs/5/cancel"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void adminStarts() throws Exception {
        when(equbService.start(5L)).thenReturn(new EqubResponse(5L, "Family", new BigDecimal("500.50"), 3, 30,
                LocalDate.of(2027, 1, 10), EqubStatus.ACTIVE, 1L, 3, 0));

        perform(ADMIN, post("/api/equbs/5/start"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.startDate").value("2027-01-10"));
    }

    @Test
    void joinUsesTheUserFromTheToken() throws Exception {
        when(equbService.join(5L, 7L, "abebe")).thenReturn(new MemberResponse(7L, "abebe"));

        perform(USER, post("/api/equbs/5/join"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(7))
                .andExpect(jsonPath("$.username").value("abebe"));
    }

    static Stream<RuntimeException> conflicts() {
        return Stream.of(
                new WrongEqubStateException("join", EqubStatus.ACTIVE),
                new EqubFullException(3),
                new AlreadyMemberException(),
                new NotEnoughMembersException(2, 1));
    }

    @ParameterizedTest
    @MethodSource("conflicts")
    void conflictReturns409WithTheMessage(RuntimeException conflict) throws Exception {
        when(equbService.join(5L, 7L, "abebe")).thenThrow(conflict);

        ResultActions result = perform(USER, post("/api/equbs/5/join"));

        expectProblem(result, 409);
        result.andExpect(jsonPath("$.detail").value(conflict.getMessage()));
    }

    @Test
    void twoChangesAtTheSameMomentReturn409() throws Exception {
        when(equbService.open(5L)).thenThrow(new ObjectOptimisticLockingFailureException("Equb", 5L));

        expectProblem(perform(ADMIN, post("/api/equbs/5/open")), 409);
    }

    // --- Read ---

    @Test
    void anyLoggedInUserReadsOneEqubWithItsMembers() throws Exception {
        when(equbService.findEqub(5L)).thenReturn(new EqubDetailResponse(
                equbWith(EqubStatus.OPEN), List.of(new MemberResponse(7L, "abebe"))));

        for (String token : List.of(ADMIN, USER)) {
            perform(token, get("/api/equbs/5"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.equb.name").value("Family"))
                    .andExpect(jsonPath("$.members[0].username").value("abebe"));
        }
    }

    @Test
    void anyLoggedInUserReadsTheRounds() throws Exception {
        when(equbService.findRounds(5L)).thenReturn(List.of(new RoundResponse(1, new MemberResponse(7L, "abebe"),
                RoundStatus.COLLECTING, LocalDate.of(2027, 2, 9), null)));

        for (String token : List.of(ADMIN, USER)) {
            perform(token, get("/api/equbs/5/rounds"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].roundNo").value(1))
                    .andExpect(jsonPath("$[0].recipient.username").value("abebe"))
                    .andExpect(jsonPath("$[0].status").value("COLLECTING"))
                    .andExpect(jsonPath("$[0].dueDate").value("2027-02-09"));
        }
    }

    // If /mine were read as an {id}, this would be 400, because "mine" is not a number.
    @Test
    void mineIsNotReadAsAnIdAndUsesTheUserFromTheToken() throws Exception {
        when(equbService.findMyEqubs(7L)).thenReturn(List.of(
                new MyEqubResponse(equbWith(EqubStatus.ACTIVE), 2, LocalDate.of(2027, 3, 11))));

        perform(USER, get("/api/equbs/mine"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].equb.id").value(5))
                .andExpect(jsonPath("$[0].payoutTurn").value(2))
                .andExpect(jsonPath("$[0].payoutDueDate").value("2027-03-11"));
    }

    @Test
    void missingEqubReturns404() throws Exception {
        when(equbService.findEqub(9L)).thenThrow(new EqubNotFoundException(9L));

        expectProblem(perform(USER, get("/api/equbs/9")), 404);
    }

    @Test
    void listUsesTheDefaultPage() throws Exception {
        when(equbService.findEqubs(null, 0, 20)).thenReturn(
                new PageResponse<>(List.of(equbWith(EqubStatus.OPEN)), 0, 20, 1, 1));

        perform(USER, get("/api/equbs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(5))
                .andExpect(jsonPath("$.content[0].memberCount").value(2))
                .andExpect(jsonPath("$.content[0].paidRounds").value(1))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void listUsesTheChosenStatusAndPage() throws Exception {
        when(equbService.findEqubs(EqubStatus.OPEN, 2, 5)).thenReturn(new PageResponse<>(List.of(), 2, 5, 3, 1));

        perform(USER, get("/api/equbs?status=OPEN&page=2&size=5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(2));
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "size=0", "size=101", "status=BROKEN"})
    void wrongParametersReturn400(String query) throws Exception {
        expectProblem(perform(USER, get("/api/equbs?" + query)), 400);
        verifyNoInteractions(equbService);
    }
}
