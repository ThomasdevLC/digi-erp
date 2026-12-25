package com.digicheese.digi_v2.exceptions;

// The email could not leave: disabled or unreachable server
public class EmailException extends RuntimeException {

    public EmailException(String message) {
        super(message);
    }
}
