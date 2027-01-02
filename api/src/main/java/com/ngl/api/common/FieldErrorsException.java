package com.ngl.api.common;

import java.util.Map;

/**
 * One or more answers broke a rule that Bean Validation can't check on its own,
 * such as a phone number that doesn't parse. Answered as 400 in the same shape as
 * a validation failure, by {@link ApiExceptionHandler}.
 */
public class FieldErrorsException extends RuntimeException {

    private final Map<String, String> fields;

    public FieldErrorsException(Map<String, String> fields) {
        // The message names fields only, never what the user typed.
        super("Invalid fields: " + fields.keySet());
        this.fields = Map.copyOf(fields);
    }

    public Map<String, String> fields() {
        return fields;
    }
}
