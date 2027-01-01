package com.fleetrental.domain;

import java.util.Objects;

public final class PolicyViolation {
    private final String code;
    private final String message;

    public PolicyViolation(String code, String message) {
        this.code = Objects.requireNonNull(code, "code must not be null");
        this.message = Objects.requireNonNull(message, "message must not be null");
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
