package com.ngl.api.common;

import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    private static final String FIELDS_MESSAGE = "Some answers need fixing";
    private static final String SERVER_ERROR_MESSAGE =
            "Something went wrong on our side. Please try again in a minute.";

    // A field broke one of the rules in EntryRequest.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fields.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        return Map.of(
                "message", FIELDS_MESSAGE,
                "fields", fields);
    }

    // A field broke a rule the service checks, like a phone number that doesn't parse.
    // Same shape as above, so the form handles both the same way.
    @ExceptionHandler(FieldErrorsException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> handleFieldErrors(FieldErrorsException ex) {
        return Map.of(
                "message", FIELDS_MESSAGE,
                "fields", ex.fields());
    }

    // The request wasn't readable at all: broken JSON, or a wrong type like "is18Plus": "maybe".
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, Object> handleUnreadable(HttpMessageNotReadableException ex) {
        // Log only the exception type: Jackson's message can quote what the user typed.
        log.warn("Unreadable request body: {}", ex.getMostSpecificCause().getClass().getSimpleName());
        return Map.of("message", "The form could not be read. Please reload the page and try again.");
    }

    // Anything else. The more specific handlers above always win over this one.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleUnexpected(Exception ex) {
        // Spring's own request errors (404 unknown path, 405 wrong method, 415 wrong
        // content type...) also land here. They aren't our bugs: keep their status.
        if (ex instanceof ErrorResponse springError) {
            return ResponseEntity.status(springError.getStatusCode()).body(springError.getBody());
        }
        // Safe to log in full: logServerErrorDetail=false keeps database key values
        // (phone numbers, emails) out of SQL exception messages.
        log.error("Unexpected error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("message", SERVER_ERROR_MESSAGE));
    }
}
