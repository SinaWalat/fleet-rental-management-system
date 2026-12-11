package com.fleetrental;

import java.time.LocalDate;
import java.util.List;

public final class FleetRentalChecks {
    private static final LocalDate FIXED_TODAY = LocalDate.of(2026, 12, 5);

    public static void main(String[] args) {
        checkAQ01EmptySchedule();
        checkAQ02OverlappingInterval();
        checkAQ03AdjacentBoundary();
        checkAQ04DifferentVehicleSameDates();
        checkAQ05EqualAndReversedDates();
        checkEncapsulationAndTierLimits();
        System.out.println("PASS: All FleetRentalChecks succeeded on refactored SOLID coordinator.");
    }

    private static FleetRentalCoordinator newCoordinator() {
        return FleetRentalCompositionRoot.createWith(
            new InMemoryRentalRepository(),
            () -> FIXED_TODAY,
            new AuditLogNotificationSender()
        );
    }

    private static void checkAQ01EmptySchedule() {
        FleetRentalCoordinator coordinator = newCoordinator();
        AvailabilityResult res = coordinator.checkAvailability(
            "VEH-101", LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 14)
        );
        assertEqual("AVAILABLE", res.getStatus(), "AQ-01 status");
        assertEqual(0, coordinator.getActiveRentalsSnapshot().size(), "AQ-01 state unchanged");
    }

    private static void checkAQ02OverlappingInterval() {
        FleetRentalCoordinator coordinator = seededCoordinator();
        AvailabilityResult res = coordinator.checkAvailability(
            "VEH-101", LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 16)
        );
        assertEqual("UNAVAILABLE", res.getStatus(), "AQ-02 status");
        assertEqual("RNT-0001", res.getConflictingRentalId(), "AQ-02 conflict id");
        assertEqual(1, coordinator.getActiveRentalsSnapshot().size(), "AQ-02 state unchanged");
    }

    private static void checkAQ03AdjacentBoundary() {
        FleetRentalCoordinator coordinator = seededCoordinator();
        AvailabilityResult res = coordinator.checkAvailability(
            "VEH-101", LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 18)
        );
        assertEqual("AVAILABLE", res.getStatus(), "AQ-03 adjacent boundary status");
        assertEqual(1, coordinator.getActiveRentalsSnapshot().size(), "AQ-03 state unchanged");
    }

    private static void checkAQ04DifferentVehicleSameDates() {
        FleetRentalCoordinator coordinator = seededCoordinator();
        AvailabilityResult res = coordinator.checkAvailability(
            "VEH-202", LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 14)
        );
        assertEqual("AVAILABLE", res.getStatus(), "AQ-04 different vehicle status");
        assertEqual(1, coordinator.getActiveRentalsSnapshot().size(), "AQ-04 state unchanged");
    }

    private static void checkAQ05EqualAndReversedDates() {
        FleetRentalCoordinator coordinator = seededCoordinator();
        AvailabilityResult equalRes = coordinator.checkAvailability(
            "VEH-101", LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 15)
        );
        AvailabilityResult reversedRes = coordinator.checkAvailability(
            "VEH-101", LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 15)
        );
        assertEqual("INVALID_PERIOD", equalRes.getStatus(), "AQ-05 equal dates status");
        assertEqual("INVALID_PERIOD", reversedRes.getStatus(), "AQ-05 reversed dates status");
        assertEqual(1, coordinator.getActiveRentalsSnapshot().size(), "AQ-05 state unchanged");
    }

    private static void checkEncapsulationAndTierLimits() {
        FleetRentalCoordinator coordinator = seededCoordinator();

        List<RentalRecord> snapshot = coordinator.getActiveRentalsSnapshot();
        boolean threw = false;
        try {
            snapshot.clear();
        } catch (UnsupportedOperationException expected) {
            threw = true;
        }
        if (!threw) {
            throw new AssertionError("Encapsulation leak: snapshot list was mutable.");
        }

        RentalOutcome quotaReject = coordinator.reserveVehicle(
            "CUST-01", CustomerTier.INDIVIDUAL, "VEH-202",
            LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 12)
        );
        assertEqual("QUOTA_EXCEEDED", quotaReject.getCode(), "Individual quota enforcement");

        RentalOutcome durationReject = coordinator.reserveVehicle(
            "CUST-99", CustomerTier.INDIVIDUAL, "VEH-202",
            LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 20)
        );
        assertEqual("DURATION_EXCEEDED", durationReject.getCode(), "Individual duration cap");
    }

    private static FleetRentalCoordinator seededCoordinator() {
        FleetRentalCoordinator coordinator = newCoordinator();
        RentalOutcome seed = coordinator.reserveVehicle(
            "CUST-01", CustomerTier.INDIVIDUAL, "VEH-101",
            LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 14)
        );
        if (!seed.isConfirmed()) {
            throw new AssertionError("Failed to seed initial rental: " + seed.getMessage());
        }
        return coordinator;
    }

    private static void assertEqual(Object expected, Object actual, String label) {
        if ((expected == null && actual != null) || (expected != null && !expected.equals(actual))) {
            throw new AssertionError(label + " -> expected: " + expected + ", actual: " + actual);
        }
    }
}
