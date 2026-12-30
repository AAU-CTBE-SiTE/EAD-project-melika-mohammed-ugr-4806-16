package com.equb.payment.exception;

public class NotCollectingException extends RuntimeException {

    public NotCollectingException() {
        super("This equb is not collecting payments now");
    }
}
