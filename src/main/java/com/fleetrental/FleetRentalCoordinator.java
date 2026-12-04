package com.fleetrental;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public final class FleetRentalCoordinator {
    private final List<RentalRecord> activeRentals = new ArrayList<>();
    private int nextRentalSequence = 1;

    public AvailabilityResult checkAvailability(String vehicleId, LocalDate start, LocalDate end) {
        if (vehicleId == null || vehicleId.isBlank()) {
            return AvailabilityResult.invalidPeriod(vehicleId, "Vehicle ID must not be null or blank.");
        }

        final RentalPeriod candidate;
        try {
            candidate = RentalPeriod.of(start, end);
        } catch (IllegalArgumentException ex) {
            return AvailabilityResult.invalidPeriod(vehicleId, ex.getMessage());
        }

        Optional<RentalRecord> conflict = findConflictingRental(vehicleId, candidate);
        if (conflict.isPresent()) {
            RentalRecord existing = conflict.get();
            return AvailabilityResult.unavailable(
                vehicleId,
                existing.getRentalId(),
                vehicleId + " is already reserved by " + existing.getRentalId() + " during " + existing.getPeriod()
            );
        }

        return AvailabilityResult.available(vehicleId, candidate);
    }

    public RentalOutcome reserveVehicle(
        String customerId,
        CustomerTier tier,
        String vehicleId,
        LocalDate start,
        LocalDate end
    ) {
        if (customerId == null || customerId.isBlank() || vehicleId == null || vehicleId.isBlank() || tier == null) {
            return RentalOutcome.rejected("INVALID_INPUT", "Customer ID, tier, and vehicle ID are required.");
        }

        final RentalPeriod candidate;
        try {
            candidate = RentalPeriod.of(start, end);
        } catch (IllegalArgumentException ex) {
            return RentalOutcome.rejected("INVALID_PERIOD", ex.getMessage());
        }

        if (!tier.allowsDuration(candidate.durationDays())) {
            return RentalOutcome.rejected(
                "DURATION_EXCEEDED",
                tier + " tier allows up to " + tier.getMaxRentalDays() + " days; requested " + candidate.durationDays() + "."
            );
        }

        long currentActive = countActiveRentalsForCustomer(customerId);
        if (!tier.allowsConcurrentCount(currentActive)) {
            return RentalOutcome.rejected(
                "QUOTA_EXCEEDED",
                tier + " tier allows at most " + tier.getMaxConcurrentRentals() + " concurrent active rentals."
            );
        }

        Optional<RentalRecord> conflict = findConflictingRental(vehicleId, candidate);
        if (conflict.isPresent()) {
            RentalRecord existing = conflict.get();
            return RentalOutcome.rejected(
                "VEHICLE_CONFLICT",
                vehicleId + " is already reserved by " + existing.getRentalId() + " during " + existing.getPeriod()
            );
        }

        String rentalId = String.format("RNT-%04d", nextRentalSequence++);
        RentalRecord record = new RentalRecord(rentalId, vehicleId, customerId, tier, candidate);
        activeRentals.add(record);
        return RentalOutcome.confirmed(record);
    }

    public List<RentalRecord> getActiveRentalsSnapshot() {
        return Collections.unmodifiableList(new ArrayList<>(activeRentals));
    }

    private long countActiveRentalsForCustomer(String customerId) {
        return activeRentals.stream()
            .filter(r -> r.getCustomerId().equals(customerId))
            .count();
    }

    private Optional<RentalRecord> findConflictingRental(String vehicleId, RentalPeriod period) {
        return activeRentals.stream()
            .filter(r -> r.overlaps(vehicleId, period))
            .findFirst();
    }
}
