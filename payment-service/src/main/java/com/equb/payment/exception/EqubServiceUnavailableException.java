package com.equb.payment.exception;

public class EqubServiceUnavailableException extends RuntimeException {

    public EqubServiceUnavailableException(Throwable cause) {
        super("equb-service is not available now. Try again later", cause);
    }
}
