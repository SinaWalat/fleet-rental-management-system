package com.fleetrental.domain;

import java.util.Optional;

public final class TempPermitRentalPolicy implements RentalPolicy {
    private static final int MAX_CONCURRENT = 1;
    private static final int MAX_DAYS = 3;

    @Override
    public CustomerTier tier() {
        return CustomerTier.TEMP_PERMIT;
    }

    @Override
    public int maxConcurrentRentals() {
        return MAX_CONCURRENT;
    }

    @Override
    public int maxRentalDays() {
        return MAX_DAYS;
    }

    @Override
    public Optional<PolicyViolation> validate(RentalPeriod period, long currentActiveRentals) {
        if (period.durationDays() > MAX_DAYS) {
            return Optional.of(new PolicyViolation(
                "DURATION_EXCEEDED",
                "Temporary International Permit rentals cannot exceed " + MAX_DAYS + " days."
            ));
        }
        if (currentActiveRentals >= MAX_CONCURRENT) {
            return Optional.of(new PolicyViolation(
                "QUOTA_EXCEEDED",
                "Temporary International Permit customers may hold at most " + MAX_CONCURRENT + " active rental."
            ));
        }
        return Optional.empty();
    }
}
