package com.equb.equb.controller;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.equb.equb.TestTokens;
import com.equb.equb.config.SecurityConfig;
import com.equb.equb.config.SecurityErrorHandler;
import com.equb.equb.dto.CurrentRoundResponse;
import com.equb.equb.entity.EqubStatus;
import com.equb.equb.entity.RoundStatus;
import com.equb.equb.exception.EqubNotFoundException;
import com.equb.equb.service.EqubService;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@WebMvcTest(InternalEqubController.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class})
class InternalEqubControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EqubService equbService;

    private ResultActions currentRound(long userId, String role) throws Exception {
        return mockMvc.perform(get("/internal/equbs/5/current-round")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + TestTokens.create(userId, "abebe", role)));
    }

    @Test
    void noTokenReturns401() throws Exception {
        mockMvc.perform(get("/internal/equbs/5/current-round")).andExpect(status().isUnauthorized());
        verifyNoInteractions(equbService);
    }

    @ParameterizedTest
    @CsvSource({"1, ADMIN", "7, USER"})
    void anyLoggedInUserReadsTheCurrentRound(long userId, String role) throws Exception {
        when(equbService.findCurrentRound(5L, userId)).thenReturn(new CurrentRoundResponse(
                EqubStatus.ACTIVE, 2, RoundStatus.COLLECTING, new BigDecimal("500.50"), true));

        // payment-service reads exactly these names.
        currentRound(userId, role)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$.equbStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.roundNo").value(2))
                .andExpect(jsonPath("$.roundStatus").value("COLLECTING"))
                .andExpect(jsonPath("$.contributionAmount").value(500.50))
                .andExpect(jsonPath("$.member").value(true));
    }

    @Test
    void missingEqubReturns404() throws Exception {
        when(equbService.findCurrentRound(5L, 7L)).thenThrow(new EqubNotFoundException(5L));

        currentRound(7, "USER").andExpect(status().isNotFound());
    }
}
