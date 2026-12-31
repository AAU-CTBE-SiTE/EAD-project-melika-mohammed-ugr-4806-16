package com.equb.payment.controller;

import com.equb.payment.dto.PaymentSummaryResponse;
import com.equb.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Only other services call these paths. The Gateway has no route for /internal, but a token is still needed.
// @Hidden keeps them out of the API docs.
@Hidden
@RestController
@RequestMapping("/internal/payments")
public class InternalPaymentController {

    private final PaymentService paymentService;

    public InternalPaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    // Everyone gets the count. An ADMIN also gets the user ids, and a USER their own status.
    @GetMapping("/summary")
    public PaymentSummaryResponse summary(@RequestParam Long equbId, @RequestParam int round,
            @AuthenticationPrincipal Jwt jwt) {
        return PaymentController.isAdmin(jwt)
                ? paymentService.summaryForAdmin(equbId, round)
                : paymentService.summaryForUser(equbId, round, Long.valueOf(jwt.getSubject()));
    }
}
