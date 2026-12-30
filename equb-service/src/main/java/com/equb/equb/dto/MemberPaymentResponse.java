package com.equb.equb.dto;

// paid is true only when the ADMIN has confirmed the payment.
public record MemberPaymentResponse(Long userId, String username, boolean paid) {
}
