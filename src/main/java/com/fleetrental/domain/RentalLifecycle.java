package com.fleetrental.domain;

import java.util.Objects;

public final class RentalLifecycle {
    private final String rentalId;
    private RentalState currentState;

    public RentalLifecycle(String rentalId) {
        if (rentalId == null || rentalId.isBlank()) {
            throw new IllegalArgumentException("rentalId must not be blank");
        }
        this.rentalId = rentalId;
        this.currentState = new RequestedState();
    }

    public String getRentalId() { return rentalId; }
    public RentalStatus getStatus() { return currentState.status(); }

    public StateTransitionResult confirm() { return currentState.confirm(this); }
    public StateTransitionResult checkOut() { return currentState.checkOut(this); }
    public StateTransitionResult complete() { return currentState.complete(this); }
    public StateTransitionResult cancel() { return currentState.cancel(this); }

    void transitionTo(RentalState next) {
        this.currentState = Objects.requireNonNull(next, "next state must not be null");
    }
}
