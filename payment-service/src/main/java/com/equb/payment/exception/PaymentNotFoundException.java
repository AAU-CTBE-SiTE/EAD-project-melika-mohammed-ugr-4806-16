package com.equb.payment.exception;

public class PaymentNotFoundException extends RuntimeException {

    public PaymentNotFoundException(Long id) {
        super("There is no payment with id " + id);
    }
}
