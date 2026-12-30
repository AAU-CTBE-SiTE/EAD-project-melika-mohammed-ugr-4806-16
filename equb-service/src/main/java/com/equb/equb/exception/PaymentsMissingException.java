package com.equb.equb.exception;

public class PaymentsMissingException extends RuntimeException {

    public PaymentsMissingException(int missing, int members) {
        super(missing + " of " + members + " members have no confirmed payment for this round");
    }
}
