package com.equb.payment.exception;

public class PaymentAlreadyExistsException extends RuntimeException {

    public PaymentAlreadyExistsException() {
        super("You already have a payment for this round");
    }
}
