package com.equb.auth.exception;

public class InvalidCredentialsException extends RuntimeException {

    // The same message for both cases, so it does not say which part was wrong.
    public InvalidCredentialsException() {
        super("Wrong username or password");
    }
}
