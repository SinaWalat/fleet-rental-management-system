package com.fleetrental;

import com.fleetrental.application.*;
import com.fleetrental.domain.*;
import com.fleetrental.infrastructure.*;
import com.fleetrental.ui.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class PatternChecks {
    private static final LocalDate FIXED_TODAY = LocalDate.of(2026, 12, 10);

    public static void main(String[] args) {
        tc13StateHappyPath();
        tc14StatePermittedCancellations();
        tc15StateIllegalJumpsRemainUnchanged();
        tc16TerminalStatesRejectAllOperations();
        tc17AdapterValidAndUnknown();
        tc18AdapterCorruptedAndOutage();
        tc19DecoratorExecutionOrderAndFailureRethrow();
        System.out.println("ALL 7 MILESTONE 3 PATTERN CHECKS (TC-13..TC-19) PASSED.");
    }

    private static void tc13StateHappyPath() {
        RentalLifecycle lc = new RentalLifecycle("RNT-0001");
        assertEqual(RentalStatus.REQUESTED, lc.getStatus(), "TC-13 starts REQUESTED");
        assertTrue(lc.confirm().isAccepted(), "TC-13 confirm accepted");
        assertEqual(RentalStatus.CONFIRMED, lc.getStatus(), "TC-13 now CONFIRMED");
        assertTrue(lc.checkOut().isAccepted(), "TC-13 checkOut accepted");
        assertEqual(RentalStatus.ACTIVE, lc.getStatus(), "TC-13 now ACTIVE");
        assertTrue(lc.complete().isAccepted(), "TC-13 complete accepted");
        assertEqual(RentalStatus.COMPLETED, lc.getStatus(), "TC-13 now COMPLETED");
    }

    private static void tc14StatePermittedCancellations() {
        RentalLifecycle req = new RentalLifecycle("RNT-0002");
        assertTrue(req.cancel().isAccepted(), "TC-14 cancel from REQUESTED");
        assertEqual(RentalStatus.CANCELLED, req.getStatus(), "TC-14 req CANCELLED");

        RentalLifecycle conf = new RentalLifecycle("RNT-0003");
        conf.confirm();
        assertTrue(conf.cancel().isAccepted(), "TC-14 cancel from CONFIRMED");
        assertEqual(RentalStatus.CANCELLED, conf.getStatus(), "TC-14 conf CANCELLED");
    }

    private static void tc15StateIllegalJumpsRemainUnchanged() {
        RentalLifecycle req = new RentalLifecycle("RNT-0004");
        StateTransitionResult r1 = req.checkOut();
        assertTrue(!r1.isAccepted() && "ILLEGAL_TRANSITION".equals(r1.getCode()), "TC-15 req.checkOut rejected");
        assertEqual(RentalStatus.REQUESTED, req.getStatus(), "TC-15 req unchanged after checkOut");

        StateTransitionResult r2 = req.complete();
        assertTrue(!r2.isAccepted() && "ILLEGAL_TRANSITION".equals(r2.getCode()), "TC-15 req.complete rejected");
        assertEqual(RentalStatus.REQUESTED, req.getStatus(), "TC-15 req unchanged after complete");

        RentalLifecycle conf = new RentalLifecycle("RNT-0005");
        conf.confirm();
        StateTransitionResult r3 = conf.complete();
        assertTrue(!r3.isAccepted() && "ILLEGAL_TRANSITION".equals(r3.getCode()), "TC-15 conf.complete rejected");
        assertEqual(RentalStatus.CONFIRMED, conf.getStatus(), "TC-15 conf unchanged");

        RentalLifecycle act = new RentalLifecycle("RNT-0006");
        act.confirm();
        act.checkOut();
        StateTransitionResult r4 = act.cancel();
        assertTrue(!r4.isAccepted() && "CANNOT_CANCEL_ACTIVE".equals(r4.getCode()), "TC-15 active.cancel rejected");
        assertEqual(RentalStatus.ACTIVE, act.getStatus(), "TC-15 active unchanged");
    }

    private static void tc16TerminalStatesRejectAllOperations() {
        RentalLifecycle completed = new RentalLifecycle("RNT-0007");
        completed.confirm();
        completed.checkOut();
        completed.complete();
        assertTerminalLocked(completed, RentalStatus.COMPLETED);

        RentalLifecycle cancelled = new RentalLifecycle("RNT-0008");
        cancelled.cancel();
        assertTerminalLocked(cancelled, RentalStatus.CANCELLED);
    }

    private static void assertTerminalLocked(RentalLifecycle lc, RentalStatus expected) {
        for (StateTransitionResult r : List.of(lc.confirm(), lc.checkOut(), lc.complete(), lc.cancel())) {
            assertTrue(!r.isAccepted(), "TC-16 terminal rejects");
            assertEqual("TERMINAL_STATE", r.getCode(), "TC-16 terminal code");
            assertEqual(expected, lc.getStatus(), "TC-16 terminal status unchanged");
        }
    }

    private static void tc17AdapterValidAndUnknown() {
        LegacyLicenseService stub = id -> switch (id) {
            case "CUST-01" -> "ACTIVE|IND";
            case "CORP-01" -> "ACTIVE|CORP";
            default -> "NOT_FOUND";
        };
        DriverDirectory adapter = new LegacyDriverDirectoryAdapter(stub);

        DriverVerificationResult ind = adapter.lookupDriver("CUST-01");
        assertTrue(ind.isVerified() && ind.getVerifiedTier() == CustomerTier.INDIVIDUAL, "TC-17 valid IND");

        DriverVerificationResult corp = adapter.lookupDriver("CORP-01");
        assertTrue(corp.isVerified() && corp.getVerifiedTier() == CustomerTier.CORPORATE, "TC-17 valid CORP");

        DriverVerificationResult missing = adapter.lookupDriver("GHOST-99");
        assertEqual(DriverVerificationResult.Status.NOT_FOUND, missing.getStatus(), "TC-17 unknown NOT_FOUND");
        assertTrue(missing.getVerifiedTier() == null, "TC-17 unknown tier null");
    }

    private static void tc18AdapterCorruptedAndOutage() {
        DriverDirectory corruptedAdapter = new LegacyDriverDirectoryAdapter(id -> "ACTIVE|VIP99");
        DriverVerificationResult corrupt = corruptedAdapter.lookupDriver("CUST-99");
        assertEqual(DriverVerificationResult.Status.CORRUPTED_DATA, corrupt.getStatus(), "TC-18 corrupted code");
        assertTrue(corrupt.getVerifiedTier() == null, "TC-18 never defaults to INDIVIDUAL");

        DriverDirectory outageAdapter = new LegacyDriverDirectoryAdapter(id -> {
            throw new LegacyServiceException("Legacy license gateway timeout");
        });
        DriverVerificationResult outage = outageAdapter.lookupDriver("CUST-01");
        assertEqual(DriverVerificationResult.Status.SERVICE_UNAVAILABLE, outage.getStatus(), "TC-18 outage translated");
    }

    private static void tc19DecoratorExecutionOrderAndFailureRethrow() {
        List<RentalRecord> spyDelivered = new ArrayList<>();
        AuditLoggingNotificationDecorator okDecorator = new AuditLoggingNotificationDecorator(spyDelivered::add);
        FleetRentalCoordinator okCoord = FleetRentalCompositionRoot.createWith(
                new InMemoryRentalRepository(), () -> FIXED_TODAY, okDecorator);

        RentalOutcome okOutcome = okCoord.reserveVehicle(
                "CUST-01", CustomerTier.INDIVIDUAL, "VEH-101", FIXED_TODAY, FIXED_TODAY.plusDays(3));
        assertTrue(okOutcome.isConfirmed() && okOutcome.isNotificationSent(), "TC-19 ok booking confirmed");
        assertEqual(1, spyDelivered.size(), "TC-19 delegate invoked once");
        assertEqual(1, okDecorator.getAuditEntriesSnapshot().size(), "TC-19 one audit entry");
        assertTrue(okDecorator.getAuditEntriesSnapshot().get(0).startsWith("AUDIT:DELIVERED:"), "TC-19 delivered log");

        AuditLoggingNotificationDecorator failDecorator = new AuditLoggingNotificationDecorator(rec -> {
            throw new NotificationDeliveryException("SMTP gateway timeout");
        });
        FleetRentalCoordinator failCoord = FleetRentalCompositionRoot.createWith(
                new InMemoryRentalRepository(), () -> FIXED_TODAY, failDecorator);

        RentalOutcome failOutcome = failCoord.reserveVehicle(
                "CUST-01", CustomerTier.INDIVIDUAL, "VEH-101", FIXED_TODAY, FIXED_TODAY.plusDays(3));
        assertTrue(failOutcome.isConfirmed() && !failOutcome.isNotificationSent(), "TC-19 booking kept on fault");
        assertEqual("CONFIRMED_NOTIFICATION_FAILED", failOutcome.getCode(), "TC-19 partial failure preserved");
        assertEqual(1, failDecorator.getAuditEntriesSnapshot().size(), "TC-19 one failure audit entry");
        assertTrue(failDecorator.getAuditEntriesSnapshot().get(0).startsWith("AUDIT:FAILED:"), "TC-19 failed log");
    }

    private static void assertTrue(boolean condition, String label) {
        if (!condition) throw new AssertionError("FAILED: " + label);
    }

    private static void assertEqual(Object expected, Object actual, String label) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError("FAILED: " + label + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }
}
