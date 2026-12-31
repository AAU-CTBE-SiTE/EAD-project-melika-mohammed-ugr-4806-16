package com.equb.payment.controller;

import com.equb.payment.dto.PageResponse;
import com.equb.payment.dto.PaymentResponse;
import com.equb.payment.dto.SubmitPaymentRequest;
import com.equb.payment.entity.PaymentStatus;
import com.equb.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Payments")
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @Operation(summary = "Submit my payment for the current round",
            description = "USER only. A rejected payment can be submitted again.")
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", description = "A field is not valid, or the amount is not the fixed amount")
    @ApiResponse(responseCode = "401", description = "The token is missing, wrong or expired")
    @ApiResponse(responseCode = "403", description = "Only a USER who is a member of the equb can do this")
    @ApiResponse(responseCode = "404", description = "There is no equb with this id")
    @ApiResponse(responseCode = "409", description = "You already have a payment for this round, or the equb is not collecting payments")
    @ApiResponse(responseCode = "503", description = "equb-service is not available")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('USER')")
    public PaymentResponse submit(@Valid @RequestBody SubmitPaymentRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        return paymentService.submit(request, userId(jwt), jwt.getClaimAsString("username"));
    }

    @Operation(summary = "Confirm a payment",
            description = "ADMIN only. Works only for a SUBMITTED payment.")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "The id is not a number")
    @ApiResponse(responseCode = "401", description = "The token is missing, wrong or expired")
    @ApiResponse(responseCode = "403", description = "Only an ADMIN can do this")
    @ApiResponse(responseCode = "404", description = "There is no payment with this id")
    @ApiResponse(responseCode = "409", description = "The payment is not SUBMITTED")
    @PostMapping("/{id}/confirm")
    @PreAuthorize("hasRole('ADMIN')")
    public PaymentResponse confirm(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return paymentService.confirm(id, userId(jwt));
    }

    @Operation(summary = "Reject a payment",
            description = "ADMIN only. The member can then submit it again.")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "The id is not a number")
    @ApiResponse(responseCode = "401", description = "The token is missing, wrong or expired")
    @ApiResponse(responseCode = "403", description = "Only an ADMIN can do this")
    @ApiResponse(responseCode = "404", description = "There is no payment with this id")
    @ApiResponse(responseCode = "409", description = "The payment is not SUBMITTED")
    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public PaymentResponse reject(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        return paymentService.reject(id, userId(jwt));
    }

    @Operation(summary = "List payments",
            description = "An ADMIN sees all payments. A USER sees only their own.")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "A filter or page value is not valid")
    @ApiResponse(responseCode = "401", description = "The token is missing, wrong or expired")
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
