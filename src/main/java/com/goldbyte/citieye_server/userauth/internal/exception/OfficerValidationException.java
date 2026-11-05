package com.goldbyte.citieye_server.userauth.internal.exception;

import java.util.Collections;
import java.util.Map;

/**
 * Exception thrown when validation fails on officer registration or employment details.
 * Contains structured field-level errors compatible with client and mobile error envelopes.
 */
public class OfficerValidationException extends RuntimeException {

    private final Map<String, String> errors;

    public OfficerValidationException(String message, Map<String, String> errors) {
        super(message);
        this.errors = errors != null ? Collections.unmodifiableMap(errors) : Collections.emptyMap();
    }

    public OfficerValidationException(String field, String message) {
        super(message);
        this.errors = Collections.singletonMap(field, message);
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}

