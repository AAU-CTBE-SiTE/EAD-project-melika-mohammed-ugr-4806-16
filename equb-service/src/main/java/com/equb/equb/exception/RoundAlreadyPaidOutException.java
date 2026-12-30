package com.equb.equb.exception;

public class RoundAlreadyPaidOutException extends RuntimeException {

    public RoundAlreadyPaidOutException(int roundNo) {
        super("Round " + roundNo + " is already paid out");
    }
}
