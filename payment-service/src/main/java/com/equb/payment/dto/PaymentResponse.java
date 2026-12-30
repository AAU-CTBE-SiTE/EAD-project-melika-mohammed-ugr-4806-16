package com.equb.payment.dto;

import com.equb.payment.entity.Payment;
import com.equb.payment.entity.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
        Long id,
        Long equbId,
        int roundNo,
        Long userId,
        String username,
        BigDecimal amount,
        String reference,
        PaymentStatus status,
        Instant submittedAt,
        Long decidedBy,
        Instant decidedAt) {

    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.getEqubId(), payment.getRoundNo(), payment.getUserId(),
                payment.getUsername(), payment.getAmount(), payment.getReference(), payment.getStatus(),
                payment.getSubmittedAt(), payment.getDecidedBy(), payment.getDecidedAt());
    }
}
