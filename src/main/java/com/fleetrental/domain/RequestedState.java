package com.fleetrental.domain;

public final class RequestedState implements RentalState {
    @Override public RentalStatus status() { return RentalStatus.REQUESTED; }

    @Override
    public StateTransitionResult confirm(RentalLifecycle ctx) {
        ctx.transitionTo(new ConfirmedState());
        return StateTransitionResult.accepted(RentalStatus.CONFIRMED, "Reservation confirmed.");
    }

    @Override
    public StateTransitionResult checkOut(RentalLifecycle ctx) {
        return StateTransitionResult.rejected("ILLEGAL_TRANSITION", status(), "Cannot check out before confirmation.");
    }

    @Override
    public StateTransitionResult complete(RentalLifecycle ctx) {
        return StateTransitionResult.rejected("ILLEGAL_TRANSITION", status(), "Cannot complete a requested reservation.");
    }

    @Override
    public StateTransitionResult cancel(RentalLifecycle ctx) {
        ctx.transitionTo(new CancelledState());
        return StateTransitionResult.accepted(RentalStatus.CANCELLED, "Requested reservation cancelled.");
    }
}
