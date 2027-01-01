package com.fleetrental.domain;

public interface RentalState {
    RentalStatus status();
    StateTransitionResult confirm(RentalLifecycle ctx);
    StateTransitionResult checkOut(RentalLifecycle ctx);
    StateTransitionResult complete(RentalLifecycle ctx);
    StateTransitionResult cancel(RentalLifecycle ctx);
}
