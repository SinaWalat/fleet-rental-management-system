package com.fleetrental.domain;

public final class CancelledState implements RentalState {
    @Override public RentalStatus status() { return RentalStatus.CANCELLED; }
    @Override public StateTransitionResult confirm(RentalLifecycle ctx) { return terminal(); }
    @Override public StateTransitionResult checkOut(RentalLifecycle ctx) { return terminal(); }
    @Override public StateTransitionResult complete(RentalLifecycle ctx) { return terminal(); }
    @Override public StateTransitionResult cancel(RentalLifecycle ctx) { return terminal(); }

    private StateTransitionResult terminal() {
        return StateTransitionResult.rejected("TERMINAL_STATE", status(), "Cancelled rental cannot transition.");
    }
}
