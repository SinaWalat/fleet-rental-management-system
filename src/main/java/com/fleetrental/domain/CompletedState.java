package com.fleetrental.domain;

public final class CompletedState implements RentalState {
    @Override public RentalStatus status() { return RentalStatus.COMPLETED; }
    @Override public StateTransitionResult confirm(RentalLifecycle ctx) { return terminal(); }
    @Override public StateTransitionResult checkOut(RentalLifecycle ctx) { return terminal(); }
    @Override public StateTransitionResult complete(RentalLifecycle ctx) { return terminal(); }
    @Override public StateTransitionResult cancel(RentalLifecycle ctx) { return terminal(); }

    private StateTransitionResult terminal() {
        return StateTransitionResult.rejected("TERMINAL_STATE", status(), "Completed rental cannot transition.");
    }
}
