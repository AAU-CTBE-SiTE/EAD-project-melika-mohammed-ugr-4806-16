package com.equb.equb.exception;

public class PaymentServiceUnavailableException extends RuntimeException {

    public PaymentServiceUnavailableException(Throwable cause) {
        super("payment-service is not available now. Try again later", cause);
    }
}
