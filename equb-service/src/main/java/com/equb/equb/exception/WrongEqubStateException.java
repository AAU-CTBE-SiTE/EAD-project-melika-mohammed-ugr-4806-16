package com.equb.equb.exception;

import com.equb.equb.entity.EqubStatus;

public class WrongEqubStateException extends RuntimeException {

    // action is a word such as "open" or "join".
    public WrongEqubStateException(String action, EqubStatus status) {
        super("You cannot " + action + " this equb because it is " + status);
    }
}
