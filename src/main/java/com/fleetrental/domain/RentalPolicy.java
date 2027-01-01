package com.fleetrental.domain;

import java.util.Optional;

public interface RentalPolicy {
    CustomerTier tier();
    int maxConcurrentRentals();
    int maxRentalDays();
    Optional<PolicyViolation> validate(RentalPeriod period, long currentActiveRentals);
}
