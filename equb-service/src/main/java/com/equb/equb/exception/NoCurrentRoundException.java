package com.equb.equb.exception;

public class NoCurrentRoundException extends RuntimeException {

    public NoCurrentRoundException() {
        super("This equb has no round yet, because it has not started");
    }
}
