package com.fleetrental.domain;

import java.util.Objects;
import java.util.Optional;

public final class IndividualRentalPolicy implements RentalPolicy {
    private static final int MAX_CONCURRENT_RENTALS = 1;
    private static final int MAX_RENTAL_DAYS = 7;

    @Override
    public CustomerTier tier() { return CustomerTier.INDIVIDUAL; }

    @Override
    public int maxConcurrentRentals() { return MAX_CONCURRENT_RENTALS; }

    @Override
    public int maxRentalDays() { return MAX_RENTAL_DAYS; }

    @Override
    public Optional<PolicyViolation> validate(RentalPeriod period, long currentActiveRentals) {
        Objects.requireNonNull(period, "period must not be null");
        if (currentActiveRentals < 0) {
            throw new IllegalArgumentException("currentActiveRentals must be >= 0");
        }
        if (period.durationDays() > MAX_RENTAL_DAYS) {
            return Optional.of(new PolicyViolation(
                "DURATION_EXCEEDED",
                "INDIVIDUAL tier allows up to " + MAX_RENTAL_DAYS + " days; requested " + period.durationDays() + "."
            ));
        }
        if (currentActiveRentals >= MAX_CONCURRENT_RENTALS) {
            return Optional.of(new PolicyViolation(
                "QUOTA_EXCEEDED",
                "INDIVIDUAL tier allows at most " + MAX_CONCURRENT_RENTALS + " concurrent active rental."
            ));
        }
        return Optional.empty();
    }
}
