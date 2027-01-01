package com.fleetrental.domain;

import java.util.Objects;

public final class StateTransitionResult {
    private final boolean accepted;
    private final String code;
    private final RentalStatus currentStatus;
    private final String message;

    private StateTransitionResult(boolean accepted, String code, RentalStatus currentStatus, String message) {
        this.accepted = accepted;
        this.code = Objects.requireNonNull(code);
        this.currentStatus = Objects.requireNonNull(currentStatus);
        this.message = Objects.requireNonNull(message);
    }

    public static StateTransitionResult accepted(RentalStatus newStatus, String message) {
        return new StateTransitionResult(true, "ACCEPTED", newStatus, message);
    }

    public static StateTransitionResult rejected(String code, RentalStatus currentStatus, String message) {
        return new StateTransitionResult(false, code, currentStatus, message);
    }

    public boolean isAccepted() { return accepted; }
    public String getCode() { return code; }
    public RentalStatus getCurrentStatus() { return currentStatus; }
    public String getMessage() { return message; }
}
