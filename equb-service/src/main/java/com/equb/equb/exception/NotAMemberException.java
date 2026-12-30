package com.equb.equb.exception;

public class NotAMemberException extends RuntimeException {

    public NotAMemberException() {
        super("You are not a member of this equb");
    }
}
