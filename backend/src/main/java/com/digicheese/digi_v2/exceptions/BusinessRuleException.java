package com.digicheese.digi_v2.exceptions;

import java.util.Map;

public class BusinessRuleException extends RuntimeException {

    private final transient Map<String, String> fieldErrors;

    public BusinessRuleException(String message) {
        this(message, null);
    }

    public BusinessRuleException(String message, Map<String, String> fieldErrors) {
        super(message);
        this.fieldErrors = fieldErrors;
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
