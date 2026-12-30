package com.equb.payment.exception;

public class EqubNotFoundException extends RuntimeException {

    public EqubNotFoundException(Long id) {
        super("There is no equb with id " + id);
    }
}
