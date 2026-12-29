package com.equb.equb.exception;

public class EqubFullException extends RuntimeException {

    public EqubFullException(int memberLimit) {
        super("This equb is full. It has " + memberLimit + " members");
    }
}
