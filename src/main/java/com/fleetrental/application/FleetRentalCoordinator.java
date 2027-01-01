package com.fleetrental.application;

import com.fleetrental.domain.*;

import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class FleetRentalCoordinator {
    private final RentalRepository repository;
    private final Map<CustomerTier, RentalPolicy> policies;
    private final DateProvider dateProvider;
    private final NotificationSender notificationSender;
    private final FeatureFlagProvider featureFlagProvider;
    private final InsuranceWaiverGate insuranceWaiverGate;

    public FleetRentalCoordinator(
        RentalRepository repository,
        Map<CustomerTier, RentalPolicy> policies,
        DateProvider dateProvider,
        NotificationSender notificationSender
    ) {
        this(
            repository,
            policies,
            dateProvider,
            notificationSender,
            flagName -> false,
            new InsuranceWaiverGate((driver, vClass, period) ->
                WaiverCheckResult.registerUnavailable("No insurance waiver register configured."))
        );
    }

    public FleetRentalCoordinator(
        RentalRepository repository,
        Map<CustomerTier, RentalPolicy> policies,
        DateProvider dateProvider,
        NotificationSender notificationSender,
        FeatureFlagProvider featureFlagProvider,
        InsuranceWaiverGate insuranceWaiverGate
    ) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        Objects.requireNonNull(policies, "policies must not be null");
        Map<CustomerTier, RentalPolicy> copy = new EnumMap<>(CustomerTier.class);
        copy.putAll(policies);
        this.policies = Collections.unmodifiableMap(copy);
        this.dateProvider = Objects.requireNonNull(dateProvider, "dateProvider must not be null");
        this.notificationSender = Objects.requireNonNull(notificationSender, "notificationSender must not be null");
        this.featureFlagProvider = Objects.requireNonNull(featureFlagProvider, "featureFlagProvider must not be null");
        this.insuranceWaiverGate = Objects.requireNonNull(insuranceWaiverGate, "insuranceWaiverGate must not be null");
    }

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
        Optional<RentalRecord> conflict = repository.findConflict(vehicleId, candidate);
        if (conflict.isPresent()) {
            RentalRecord existing = conflict.get();
            return AvailabilityResult.unavailable(
                vehicleId, existing.getRentalId(),
                vehicleId + " is already reserved by " + existing.getRentalId() + " during " + existing.getPeriod()
            );
        }
        return AvailabilityResult.available(vehicleId, candidate);
    }

    public RentalOutcome reserveVehicle(
        String customerId, CustomerTier tier, String vehicleId, LocalDate start, LocalDate end
    ) {
        return reserveVehicle(customerId, tier, vehicleId, "STANDARD", start, end);
    }

    public RentalOutcome reserveVehicle(
        String customerId, CustomerTier tier, String vehicleId, String vehicleClass, LocalDate start, LocalDate end
    ) {
        if (customerId == null || customerId.isBlank() || vehicleId == null || vehicleId.isBlank()
            || vehicleClass == null || vehicleClass.isBlank() || tier == null) {
            return RentalOutcome.rejected("INVALID_INPUT", "Customer ID, tier, vehicle ID, and class are required.");
        }
        // CR-01 Rollout Guard: short-circuit TEMP_PERMIT before touching external waiver register
        if (tier == CustomerTier.TEMP_PERMIT
            && !featureFlagProvider.isEnabled(FeatureFlagProvider.TEMP_PERMIT_ENABLED)) {
            return RentalOutcome.rejected(
                "FEATURE_DISABLED",
                "Temporary International Permit bookings are disabled by feature flag "
                    + FeatureFlagProvider.TEMP_PERMIT_ENABLED + "."
            );
        }
        final RentalPeriod candidate;
        try {
            candidate = RentalPeriod.of(start, end);
        } catch (IllegalArgumentException ex) {
            return RentalOutcome.rejected("INVALID_PERIOD", ex.getMessage());
        }
        LocalDate today = dateProvider.today();
        if (candidate.getStart().isBefore(today)) {
            return RentalOutcome.rejected("PAST_START_DATE",
                "Pickup date " + candidate.getStart() + " cannot be before current date " + today + ".");
        }
        RentalPolicy policy = policies.get(tier);
        if (policy == null) {
            return RentalOutcome.rejected("UNSUPPORTED_TIER", "No rental policy registered for tier: " + tier);
        }
        long currentActive = repository.countActiveByCustomer(customerId);
        Optional<PolicyViolation> violation = policy.validate(candidate, currentActive);
        if (violation.isPresent()) {
            return RentalOutcome.rejected(violation.get().getCode(), violation.get().getMessage());
        }
        if (tier == CustomerTier.TEMP_PERMIT) {
            WaiverCheckResult waiverResult = insuranceWaiverGate.verify(customerId, vehicleClass, candidate);
            if (!waiverResult.isApproved()) {
                return RentalOutcome.rejected(waiverResult.getRejectionCode(), waiverResult.getMessage());
            }
        }
        Optional<RentalRecord> conflict = repository.findConflict(vehicleId, candidate);
        if (conflict.isPresent()) {
            RentalRecord existing = conflict.get();
            return RentalOutcome.rejected("VEHICLE_CONFLICT",
                vehicleId + " is already reserved by " + existing.getRentalId() + " during " + existing.getPeriod());
        }
        RentalRecord record = new RentalRecord(repository.nextRentalId(), vehicleId, customerId, tier, candidate);
        repository.save(record);
        try {
            notificationSender.sendConfirmation(record);
            return RentalOutcome.confirmed(record);
        } catch (NotificationDeliveryException ex) {
            return RentalOutcome.confirmedWithNotificationWarning(record, ex.getMessage());
        }
    }

    public List<RentalRecord> getActiveRentalsSnapshot() {
        return repository.findAllSnapshot();
    }
}
