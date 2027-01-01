package com.fleetrental.domain;

public final class ActiveState implements RentalState {
    @Override public RentalStatus status() { return RentalStatus.ACTIVE; }

    @Override
    public StateTransitionResult confirm(RentalLifecycle ctx) {
        return StateTransitionResult.rejected("ILLEGAL_TRANSITION", status(), "Active rental is already confirmed.");
    }

    @Override
    public StateTransitionResult checkOut(RentalLifecycle ctx) {
        return StateTransitionResult.rejected("ALREADY_ACTIVE", status(), "Vehicle is already checked out.");
    }

    @Override
    public StateTransitionResult complete(RentalLifecycle ctx) {
        ctx.transitionTo(new CompletedState());
        return StateTransitionResult.accepted(RentalStatus.COMPLETED, "Vehicle returned; rental completed.");
    }

    @Override
    public StateTransitionResult cancel(RentalLifecycle ctx) {
        return StateTransitionResult.rejected("CANNOT_CANCEL_ACTIVE", status(), "Cannot cancel an active rental.");
    }
}
