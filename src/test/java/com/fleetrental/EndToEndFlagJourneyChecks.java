package com.fleetrental;

import com.fleetrental.application.FleetRentalCoordinator;
import com.fleetrental.domain.*;
import com.fleetrental.infrastructure.*;
import com.fleetrental.ui.FleetRentalCompositionRoot;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class EndToEndFlagJourneyChecks {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    public static void main(String[] args) throws IOException {
        e2e01FlagOffDefaultShortCircuitsBeforeRegister();
        e2e02FlagOnValidCsvWaiverSucceedsAndAudits();
        e2e03FlagOnExceedsLimitsOrExpiredWaiverRejected();
        e2e04FlagOnCorruptedRegisterFailsClosedPreservingExistingState();
        System.out.println("ALL 4 E2E FEATURE FLAG JOURNEYS (E2E-01..E2E-04) PASSED.");
    }

    private static void e2e01FlagOffDefaultShortCircuitsBeforeRegister() {
        InMemoryRentalRepository repo = new InMemoryRentalRepository();
        List<RentalRecord> sent = new ArrayList<>();
        ConfigFeatureFlagProvider flags = new ConfigFeatureFlagProvider(); // default OFF
        InsuranceWaiverRegister sentinel = (driver, vClass, period) -> {
            throw new AssertionError("E2E-01 violation: waiver register must NOT be consulted when flag is OFF!");
        };
        FleetRentalCoordinator coord = FleetRentalCompositionRoot.createWithCr01(
            repo, () -> TODAY, sent::add, flags, sentinel
        );

        assertTrue(coord.reserveVehicle("IND-1", CustomerTier.INDIVIDUAL, "VEH-01", TODAY, TODAY.plusDays(2))
            .isConfirmed(), "E2E-01 individual works when flag OFF");
        assertTrue(coord.reserveVehicle("CORP-1", CustomerTier.CORPORATE, "VEH-02", TODAY, TODAY.plusDays(10))
            .isConfirmed(), "E2E-01 corporate works when flag OFF");

        RentalOutcome refused = coord.reserveVehicle(
            "DRV-T1", CustomerTier.TEMP_PERMIT, "VEH-03", "SEDAN", TODAY, TODAY.plusDays(2));
        assertTrue(!refused.isConfirmed(), "E2E-01 temp permit refused");
        assertEqual("FEATURE_DISABLED", refused.getCode(), "E2E-01 code FEATURE_DISABLED");
        assertEqual(2, repo.findAllSnapshot().size(), "E2E-01 repo unchanged");
        assertEqual(2, sent.size(), "E2E-01 zero notifications for refused temp permit");
    }

    private static void e2e02FlagOnValidCsvWaiverSucceedsAndAudits() throws IOException {
        Path file = writeTemp("e2e02-", ".csv",
            "driverId,vehicleClass,validFrom,validTo,status\n"
          + "DRV-T1,SEDAN,2026-12-01,2026-12-31,ACTIVE\n");
        try {
            InMemoryRentalRepository repo = new InMemoryRentalRepository();
            AuditLoggingNotificationDecorator decorator =
                new AuditLoggingNotificationDecorator(new AuditLogNotificationSender());
            FleetRentalCoordinator coord = FleetRentalCompositionRoot.createWithCr01(
                repo, () -> TODAY, decorator, new ConfigFeatureFlagProvider(true), new FileInsuranceWaiverAdapter(file)
            );

            RentalOutcome ok = coord.reserveVehicle(
                "DRV-T1", CustomerTier.TEMP_PERMIT, "VEH-201", "SEDAN", TODAY, TODAY.plusDays(3));
            assertTrue(ok.isConfirmed() && ok.isNotificationSent(), "E2E-02 3-day cap confirmed & notified");
            assertEqual(1, repo.findAllSnapshot().size(), "E2E-02 stored in repo");
            assertEqual(1, decorator.getAuditEntriesSnapshot().size(), "E2E-02 audit logged");
            assertTrue(decorator.getAuditEntriesSnapshot().get(0).startsWith("AUDIT:DELIVERED:"), "E2E-02 delivered");
        } finally { Files.deleteIfExists(file); }
    }

    private static void e2e03FlagOnExceedsLimitsOrExpiredWaiverRejected() throws IOException {
        Path file = writeTemp("e2e03-", ".csv",
            "driverId,vehicleClass,validFrom,validTo,status\n"
          + "DRV-T1,SEDAN,2026-12-01,2026-12-31,ACTIVE\n"
          + "DRV-EXP,SEDAN,2026-12-01,2026-12-11,ACTIVE\n");
        try {
            InMemoryRentalRepository repo = new InMemoryRentalRepository();
            List<RentalRecord> sent = new ArrayList<>();
            FleetRentalCoordinator coord = FleetRentalCompositionRoot.createWithCr01(
                repo, () -> TODAY, sent::add, new ConfigFeatureFlagProvider(true), new FileInsuranceWaiverAdapter(file)
            );

            // (a) 4-day booking exceeds 3-day cap
            RentalOutcome tooLong = coord.reserveVehicle(
                "DRV-T1", CustomerTier.TEMP_PERMIT, "VEH-301", "SEDAN", TODAY, TODAY.plusDays(4));
            assertEqual("DURATION_EXCEEDED", tooLong.getCode(), "E2E-03a 4 days rejected");

            // Confirm 1 valid rental for DRV-T1, then attempt a 2nd concurrent rental
            assertTrue(coord.reserveVehicle(
                "DRV-T1", CustomerTier.TEMP_PERMIT, "VEH-301", "SEDAN", TODAY, TODAY.plusDays(2)).isConfirmed(),
                "E2E-03 setup first rental");
            RentalOutcome secondCar = coord.reserveVehicle(
                "DRV-T1", CustomerTier.TEMP_PERMIT, "VEH-302", "SEDAN", TODAY, TODAY.plusDays(2));
            assertEqual("QUOTA_EXCEEDED", secondCar.getCode(), "E2E-03b 2nd concurrent car rejected");

            // (c) Expired waiver
            RentalOutcome expired = coord.reserveVehicle(
                "DRV-EXP", CustomerTier.TEMP_PERMIT, "VEH-303", "SEDAN", TODAY, TODAY.plusDays(3));
            assertEqual("WAIVER_EXPIRED", expired.getCode(), "E2E-03c expired waiver rejected");

            assertEqual(1, repo.findAllSnapshot().size(), "E2E-03 only 1 valid booking stored");
            assertEqual(1, sent.size(), "E2E-03 only 1 notification sent");
        } finally { Files.deleteIfExists(file); }
    }

    private static void e2e04FlagOnCorruptedRegisterFailsClosedPreservingExistingState() throws IOException {
        Path file = writeTemp("e2e04-", ".csv", "BAD_LINE_NO_DELIMITERS\n");
        try {
            InMemoryRentalRepository repo = new InMemoryRentalRepository();
            List<RentalRecord> sent = new ArrayList<>();
            FleetRentalCoordinator coord = FleetRentalCompositionRoot.createWithCr01(
                repo, () -> TODAY, sent::add, new ConfigFeatureFlagProvider(true), new FileInsuranceWaiverAdapter(file)
            );

            assertTrue(coord.reserveVehicle("IND-1", CustomerTier.INDIVIDUAL, "VEH-01", TODAY, TODAY.plusDays(2))
                .isConfirmed(), "E2E-04 existing booking succeeds");

            RentalOutcome corrupted = coord.reserveVehicle(
                "DRV-T1", CustomerTier.TEMP_PERMIT, "VEH-401", "SEDAN", TODAY, TODAY.plusDays(2));
            assertTrue(!corrupted.isConfirmed(), "E2E-04 rejected safely");
            assertEqual("WAIVER_REGISTER_CORRUPTED", corrupted.getCode(), "E2E-04 fail-closed code");
            assertEqual(1, repo.findAllSnapshot().size(), "E2E-04 existing booking preserved");
        } finally { Files.deleteIfExists(file); }
    }

    private static Path writeTemp(String prefix, String suffix, String content) throws IOException {
        Path file = Files.createTempFile(prefix, suffix);
        Files.writeString(file, content, StandardCharsets.UTF_8);
        return file;
    }

    private static void assertTrue(boolean cond, String label) {
        if (!cond) throw new AssertionError("FAILED: " + label);
    }

    private static void assertEqual(Object expected, Object actual, String label) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError("FAILED: " + label + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }
}
