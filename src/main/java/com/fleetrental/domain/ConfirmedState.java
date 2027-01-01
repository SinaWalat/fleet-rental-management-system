package com.fleetrental.domain;

public final class ConfirmedState implements RentalState {
    @Override public RentalStatus status() { return RentalStatus.CONFIRMED; }

    @Override
    public StateTransitionResult confirm(RentalLifecycle ctx) {
        return StateTransitionResult.rejected("ALREADY_CONFIRMED", status(), "Reservation is already confirmed.");
    }

    @Override
    public StateTransitionResult checkOut(RentalLifecycle ctx) {
        ctx.transitionTo(new ActiveState());
        return StateTransitionResult.accepted(RentalStatus.ACTIVE, "Vehicle checked out; rental active.");
    }

    @Override
    public StateTransitionResult complete(RentalLifecycle ctx) {
        return StateTransitionResult.rejected("ILLEGAL_TRANSITION", status(), "Cannot complete before check-out.");
    }

    @Override
    public StateTransitionResult cancel(RentalLifecycle ctx) {
        ctx.transitionTo(new CancelledState());
        return StateTransitionResult.accepted(RentalStatus.CANCELLED, "Confirmed reservation cancelled.");
    }
}
