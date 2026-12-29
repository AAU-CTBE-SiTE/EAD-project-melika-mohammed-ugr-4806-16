package com.equb.equb.exception;

public class EqubNotFoundException extends RuntimeException {

    public EqubNotFoundException(Long id) {
        super("There is no equb with id " + id);
    }
}
