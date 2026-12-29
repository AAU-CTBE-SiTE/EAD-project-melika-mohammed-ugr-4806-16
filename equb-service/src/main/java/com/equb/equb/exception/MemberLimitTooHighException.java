package com.equb.equb.exception;

public class MemberLimitTooHighException extends RuntimeException {

    public MemberLimitTooHighException(int maxMembers) {
        super("must be less than or equal to " + maxMembers);
    }
}
