package com.equb.equb.controller;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.equb.equb.TestTokens;
import com.equb.equb.config.SecurityConfig;
import com.equb.equb.config.SecurityErrorHandler;
import com.equb.equb.dto.CurrentRoundStatusResponse;
import com.equb.equb.dto.MemberPaymentResponse;
import com.equb.equb.dto.MemberResponse;
import com.equb.equb.dto.RoundResponse;
import com.equb.equb.entity.RoundStatus;
import com.equb.equb.exception.NoCurrentRoundException;
import com.equb.equb.exception.NotAMemberException;
import com.equb.equb.exception.PaymentServiceUnavailableException;
import com.equb.equb.exception.PaymentsMissingException;
import com.equb.equb.exception.RoundAlreadyPaidOutException;
import com.equb.equb.service.CurrentRoundService;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest(CurrentRoundController.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class})
class CurrentRoundControllerTest {

    private static final String ADMIN = TestTokens.create(1, "admin", "ADMIN");
    private static final String USER = TestTokens.create(7, "abebe", "USER");
    private static final String PAYOUT = "/api/equbs/5/rounds/current/payout";
    private static final String STATUS = "/api/equbs/5/rounds/current/status";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CurrentRoundService currentRoundService;

    private ResultActions perform(String token, MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
    }

    @Test
    void noTokenReturns401() throws Exception {
        mockMvc.perform(post(PAYOUT)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(STATUS)).andExpect(status().isUnauthorized());
        verifyNoInteractions(currentRoundService);
    }

    @Test
    void userCannotPayOut() throws Exception {
        perform(USER, post(PAYOUT)).andExpect(status().isForbidden());
        verifyNoInteractions(currentRoundService);
    }

    @Test
    void adminPaysOut() throws Exception {
        when(currentRoundService.payOut(5L)).thenReturn(new RoundResponse(2, new MemberResponse(7L, "abebe"),
                RoundStatus.PAID_OUT, LocalDate.of(2027, 3, 11), Instant.parse("2027-03-10T09:00:00Z")));

        perform(ADMIN, post(PAYOUT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roundNo").value(2))
                .andExpect(jsonPath("$.recipient.username").value("abebe"))
                .andExpect(jsonPath("$.status").value("PAID_OUT"))
                .andExpect(jsonPath("$.paidOutAt").value("2027-03-10T09:00:00Z"));
    }

    static Stream<Arguments> payoutErrors() {
        return Stream.of(
                Arguments.of(new PaymentsMissingException(1, 3), 409),
                Arguments.of(new RoundAlreadyPaidOutException(2), 409),
                Arguments.of(new PaymentServiceUnavailableException(new RuntimeException("secret detail")), 503));
    }

    @ParameterizedTest
    @MethodSource("payoutErrors")
    void eachPayoutErrorHasItsOwnStatus(RuntimeException error, int status) throws Exception {
        when(currentRoundService.payOut(5L)).thenThrow(error);

        perform(ADMIN, post(PAYOUT))
                .andExpect(status().is(status))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(error.getMessage()));
    }

    @Test
    void theAdminGetsTheMembersAndAUserOnlyTheirOwnStatus() throws Exception {
        when(currentRoundService.statusForAdmin(5L)).thenReturn(new CurrentRoundStatusResponse(
                2, RoundStatus.COLLECTING, 1, 3, null, List.of(new MemberPaymentResponse(7L, "abebe", true))));
        when(currentRoundService.statusForMember(5L, 7L)).thenReturn(new CurrentRoundStatusResponse(
                2, RoundStatus.COLLECTING, 1, 3, "CONFIRMED", null));

        perform(ADMIN, get(STATUS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members[0].username").value("abebe"))
                .andExpect(jsonPath("$.members[0].paid").value(true))
                .andExpect(jsonPath("$.ownStatus").doesNotExist());
        perform(USER, get(STATUS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paidCount").value(1))
                .andExpect(jsonPath("$.memberCount").value(3))
                .andExpect(jsonPath("$.ownStatus").value("CONFIRMED"))
                .andExpect(jsonPath("$.members").doesNotExist());
    }

    @Test
    void statusErrors() throws Exception {
        when(currentRoundService.statusForMember(5L, 7L)).thenThrow(new NotAMemberException());
        when(currentRoundService.statusForAdmin(5L)).thenThrow(new NoCurrentRoundException());

        perform(USER, get(STATUS)).andExpect(status().isForbidden());
        perform(ADMIN, get(STATUS)).andExpect(status().isConflict());
    }
}
