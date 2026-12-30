package com.equb.payment.exception;

import com.equb.payment.entity.PaymentStatus;

public class WrongPaymentStateException extends RuntimeException {

    // action is "confirm" or "reject".
    public WrongPaymentStateException(String action, PaymentStatus status) {
        super("You cannot " + action + " this payment because it is " + status);
    }
}
