package com.equb.payment.exception;

import java.math.BigDecimal;

public class WrongAmountException extends RuntimeException {

    public WrongAmountException(BigDecimal expected) {
        super("must be exactly " + expected.toPlainString());
    }
}
