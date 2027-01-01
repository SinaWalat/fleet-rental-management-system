package com.fleetrental;

import com.fleetrental.application.*;
import com.fleetrental.domain.*;
import com.fleetrental.infrastructure.*;
import com.fleetrental.ui.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class FleetRentalChecks {
    private static final LocalDate FIXED_TODAY = LocalDate.of(2026, 12, 10);

    private static final class SpyNotificationSender implements NotificationSender {
        private final List<RentalRecord> sentRecords = new ArrayList<>();

        @Override
        public void sendConfirmation(RentalRecord record) {
            sentRecords.add(record);
        }

        int callCount() {
            return sentRecords.size();
        }

        RentalRecord lastRecord() {
            return sentRecords.get(sentRecords.size() - 1);
        }
    }

    private static final class FaultNotificationSender implements NotificationSender {
        private int attempts = 0;

        @Override
        public void sendConfirmation(RentalRecord record) throws NotificationDeliveryException {
            attempts++;
            throw new NotificationDeliveryException("SMTP gateway timeout");
        }

        int attempts() {
            return attempts;
        }
    }

    public static void main(String[] args) {
        tc01EmptySchedule();
        tc02OverlappingInterval();
        tc03AdjacentBoundary();
        tc04EqualAndReversedDates();
        tc05IndividualHappyPathAndSpy();
        tc06IndividualExactDurationBoundary();
        tc07IndividualOffByOneDuration();
        tc08IndividualQuotaCap();
        tc09CorporateExactCapsAndOffByOne();
        tc10PastStartDateViaFixedClockStub();
        tc11VehicleConflictStateInvariance();
        tc12NotificationFaultDoublePartialFailure();
        verifySnapshotImmutability();
        System.out.println("PASS: All 12 AAA Test Cases (TC-01..TC-12), 4 Test Doubles, and immutability checks succeeded.");
    }

    private static FleetRentalCoordinator coordinatorWith(
        RentalRepository repo,
        NotificationSender sender
    ) {
        DateProvider fixedClockStub = () -> FIXED_TODAY;
        return FleetRentalCompositionRoot.createWith(repo, fixedClockStub, sender);
    }

    private static FleetRentalCoordinator seededCoordinator(SpyNotificationSender spy) {
        FleetRentalCoordinator coordinator = coordinatorWith(new InMemoryRentalRepository(), spy);
        RentalOutcome seed = coordinator.reserveVehicle(
            "CUST-01", CustomerTier.INDIVIDUAL, "VEH-101",
            LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 14)
        );
        assertEqual(true, seed.isConfirmed(), "Seed reservation confirmed");
        return coordinator;
    }

    private static void tc01EmptySchedule() {
        FleetRentalCoordinator coordinator = coordinatorWith(new InMemoryRentalRepository(), new SpyNotificationSender());
        AvailabilityResult res = coordinator.checkAvailability(
            "VEH-101", LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 14)
        );
        assertEqual("AVAILABLE", res.getStatus(), "TC-01 status");
        assertEqual(0, coordinator.getActiveRentalsSnapshot().size(), "TC-01 state unchanged");
    }

    private static void tc02OverlappingInterval() {
        FleetRentalCoordinator coordinator = seededCoordinator(new SpyNotificationSender());
        AvailabilityResult res = coordinator.checkAvailability(
            "VEH-101", LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 16)
        );
        assertEqual("UNAVAILABLE", res.getStatus(), "TC-02 status");
        assertEqual("RNT-0001", res.getConflictingRentalId(), "TC-02 conflict id");
        assertEqual(1, coordinator.getActiveRentalsSnapshot().size(), "TC-02 state unchanged");
    }

    private static void tc03AdjacentBoundary() {
        FleetRentalCoordinator coordinator = seededCoordinator(new SpyNotificationSender());
        AvailabilityResult res = coordinator.checkAvailability(
            "VEH-101", LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 18)
        );
        assertEqual("AVAILABLE", res.getStatus(), "TC-03 adjacent boundary");
        assertEqual(1, coordinator.getActiveRentalsSnapshot().size(), "TC-03 state unchanged");
    }

    private static void tc04EqualAndReversedDates() {
        FleetRentalCoordinator coordinator = seededCoordinator(new SpyNotificationSender());
        AvailabilityResult equalRes = coordinator.checkAvailability(
            "VEH-101", LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 15)
        );
        AvailabilityResult reversedRes = coordinator.checkAvailability(
            "VEH-101", LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 15)
        );
        assertEqual("INVALID_PERIOD", equalRes.getStatus(), "TC-04 equal dates");
        assertEqual("INVALID_PERIOD", reversedRes.getStatus(), "TC-04 reversed dates");
        assertEqual(1, coordinator.getActiveRentalsSnapshot().size(), "TC-04 state unchanged");
    }

    private static void tc05IndividualHappyPathAndSpy() {
        SpyNotificationSender spy = new SpyNotificationSender();
        FleetRentalCoordinator coordinator = coordinatorWith(new InMemoryRentalRepository(), spy);

        RentalOutcome out = coordinator.reserveVehicle(
            "CUST-01", CustomerTier.INDIVIDUAL, "VEH-101",
            LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 14)
        );
        assertEqual(true, out.isConfirmed(), "TC-05 confirmed");
        assertEqual(true, out.isNotificationSent(), "TC-05 notification sent");
        assertEqual("CONFIRMED", out.getCode(), "TC-05 code");
        assertEqual(1, coordinator.getActiveRentalsSnapshot().size(), "TC-05 stored");
        assertEqual(1, spy.callCount(), "TC-05 spy invoked once");
        assertEqual("RNT-0001", spy.lastRecord().getRentalId(), "TC-05 spy rentalId");
        assertEqual("VEH-101", spy.lastRecord().getVehicleId(), "TC-05 spy vehicleId");
    }

    private static void tc06IndividualExactDurationBoundary() {
        SpyNotificationSender spy = new SpyNotificationSender();
        FleetRentalCoordinator coordinator = coordinatorWith(new InMemoryRentalRepository(), spy);

        RentalOutcome out = coordinator.reserveVehicle(
            "CUST-01", CustomerTier.INDIVIDUAL, "VEH-101",
            LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 17)
        );
        assertEqual(true, out.isConfirmed(), "TC-06 exact 7-day boundary allowed");
        assertEqual(1, spy.callCount(), "TC-06 spy count");
    }

    private static void tc07IndividualOffByOneDuration() {
        SpyNotificationSender spy = new SpyNotificationSender();
        FleetRentalCoordinator coordinator = coordinatorWith(new InMemoryRentalRepository(), spy);

        RentalOutcome out = coordinator.reserveVehicle(
            "CUST-01", CustomerTier.INDIVIDUAL, "VEH-101",
            LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 18)
        );
        assertEqual(false, out.isConfirmed(), "TC-07 8-day rejected");
        assertEqual("DURATION_EXCEEDED", out.getCode(), "TC-07 code");
        assertEqual(0, coordinator.getActiveRentalsSnapshot().size(), "TC-07 state unchanged");
        assertEqual(0, spy.callCount(), "TC-07 spy never invoked");
    }

    private static void tc08IndividualQuotaCap() {
        SpyNotificationSender spy = new SpyNotificationSender();
        FleetRentalCoordinator coordinator = seededCoordinator(spy);

        RentalOutcome out = coordinator.reserveVehicle(
            "CUST-01", CustomerTier.INDIVIDUAL, "VEH-202",
            LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 12)
        );
        assertEqual(false, out.isConfirmed(), "TC-08 2nd individual rental rejected");
        assertEqual("QUOTA_EXCEEDED", out.getCode(), "TC-08 code");
        assertEqual(1, coordinator.getActiveRentalsSnapshot().size(), "TC-08 state unchanged");
        assertEqual(1, spy.callCount(), "TC-08 zero additional notifications");
    }

    private static void tc09CorporateExactCapsAndOffByOne() {
        SpyNotificationSender spy = new SpyNotificationSender();
        FleetRentalCoordinator coordinator = coordinatorWith(new InMemoryRentalRepository(), spy);

        for (int i = 1; i <= 5; i++) {
            RentalOutcome out = coordinator.reserveVehicle(
                "CORP-01", CustomerTier.CORPORATE, "VEH-30" + i,
                LocalDate.of(2026, 12, 10), LocalDate.of(2027, 1, 9)
            );
            assertEqual(true, out.isConfirmed(), "TC-09 corporate booking #" + i + " (30 days)");
        }

        RentalOutcome sixthReject = coordinator.reserveVehicle(
            "CORP-01", CustomerTier.CORPORATE, "VEH-306",
            LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 12)
        );
        assertEqual("QUOTA_EXCEEDED", sixthReject.getCode(), "TC-09 6th corporate rejected");

        RentalOutcome over30Days = coordinator.reserveVehicle(
            "CORP-02", CustomerTier.CORPORATE, "VEH-307",
            LocalDate.of(2026, 12, 10), LocalDate.of(2027, 1, 10)
        );
        assertEqual("DURATION_EXCEEDED", over30Days.getCode(), "TC-09 31-day corporate rejected");
        assertEqual(5, coordinator.getActiveRentalsSnapshot().size(), "TC-09 state invariant at 5");
        assertEqual(5, spy.callCount(), "TC-09 spy invariant at 5");
    }

    private static void tc10PastStartDateViaFixedClockStub() {
        SpyNotificationSender spy = new SpyNotificationSender();
        FleetRentalCoordinator coordinator = coordinatorWith(new InMemoryRentalRepository(), spy);

        RentalOutcome out = coordinator.reserveVehicle(
            "CUST-01", CustomerTier.INDIVIDUAL, "VEH-101",
            LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 12)
        );
        assertEqual(false, out.isConfirmed(), "TC-10 past date rejected");
        assertEqual("PAST_START_DATE", out.getCode(), "TC-10 code");
        assertEqual(0, coordinator.getActiveRentalsSnapshot().size(), "TC-10 state unchanged");
        assertEqual(0, spy.callCount(), "TC-10 spy never invoked");
    }

    private static void tc11VehicleConflictStateInvariance() {
        SpyNotificationSender spy = new SpyNotificationSender();
        FleetRentalCoordinator coordinator = seededCoordinator(spy);

        RentalOutcome out = coordinator.reserveVehicle(
            "CORP-01", CustomerTier.CORPORATE, "VEH-101",
            LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 15)
        );
        assertEqual(false, out.isConfirmed(), "TC-11 conflict rejected");
        assertEqual("VEHICLE_CONFLICT", out.getCode(), "TC-11 code");
        assertEqual(1, coordinator.getActiveRentalsSnapshot().size(), "TC-11 state unchanged");
        assertEqual(1, spy.callCount(), "TC-11 zero additional notifications");
    }

    private static void tc12NotificationFaultDoublePartialFailure() {
        FaultNotificationSender faultDouble = new FaultNotificationSender();
        FleetRentalCoordinator coordinator = coordinatorWith(new InMemoryRentalRepository(), faultDouble);

        RentalOutcome out = coordinator.reserveVehicle(
            "CUST-01", CustomerTier.INDIVIDUAL, "VEH-101",
            LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 14)
        );
        assertEqual(true, out.isConfirmed(), "TC-12 booking remains confirmed");
        assertEqual(false, out.isNotificationSent(), "TC-12 notification flagged failed");
        assertEqual("CONFIRMED_NOTIFICATION_FAILED", out.getCode(), "TC-12 partial-failure code");
        assertEqual(1, coordinator.getActiveRentalsSnapshot().size(), "TC-12 booking persisted");
        assertEqual(1, faultDouble.attempts(), "TC-12 single attempt with no hidden retries");
    }

    private static void verifySnapshotImmutability() {
        FleetRentalCoordinator coordinator = seededCoordinator(new SpyNotificationSender());
        boolean threw = false;
        try {
            coordinator.getActiveRentalsSnapshot().clear();
        } catch (UnsupportedOperationException expected) {
            threw = true;
        }
        if (!threw) {
            throw new AssertionError("Encapsulation leak: snapshot list was mutable.");
        }
    }

    private static void assertEqual(Object expected, Object actual, String label) {
        if ((expected == null && actual != null) || (expected != null && !expected.equals(actual))) {
            throw new AssertionError(label + " -> expected: " + expected + ", actual: " + actual);
        }
    }
}
