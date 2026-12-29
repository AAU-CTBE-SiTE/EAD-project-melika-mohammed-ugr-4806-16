package com.equb.equb.exception;

public class NotEnoughMembersException extends RuntimeException {

    public NotEnoughMembersException(int minimum, int members) {
        super("An equb needs at least " + minimum + " members to start. This one has " + members);
    }
}
