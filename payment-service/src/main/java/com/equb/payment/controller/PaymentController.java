package com.equb.payment.controller;

import com.equb.payment.dto.PageResponse;
import com.equb.payment.dto.PaymentResponse;
import com.equb.payment.dto.SubmitPaymentRequest;
import com.equb.payment.entity.PaymentStatus;
import com.equb.payment.service.PaymentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('USER')")
    public PaymentResponse submit(@Valid @RequestBody SubmitPaymentRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return paymentService.submit(request, userId(jwt), jwt.getClaimAsString("username"));
    }

    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasRole('ADMIN')")
    public PaymentResponse confirm(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return paymentService.confirm(id, userId(jwt));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public PaymentResponse reject(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return paymentService.reject(id, userId(jwt));
    }

    @GetMapping
    public PageResponse<PaymentResponse> list(
            @RequestParam(required = false) Long equbId,
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @AuthenticationPrincipal Jwt jwt) {
        // Everyone who is not an ADMIN sees only their own payments.
        Long onlyUserId = isAdmin(jwt) ? null : userId(jwt);
        return paymentService.findPayments(onlyUserId, equbId, status, page, size);
    }

    static boolean isAdmin(Jwt jwt) {
        return "ADMIN".equals(jwt.getClaimAsString("role"));
    }

    // auth-user-service puts the user id in the subject of the token.
    private static Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
