package com.equb.equb.exception;

public class AlreadyMemberException extends RuntimeException {

    public AlreadyMemberException() {
        super("You already joined this equb");
    }
}
