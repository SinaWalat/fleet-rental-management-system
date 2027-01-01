package com.fleetrental;

import com.fleetrental.domain.*;
import com.fleetrental.infrastructure.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

public final class BoundaryContractChecks {
    private static final RentalPeriod WINDOW =
        RentalPeriod.of(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 13));

    public static void main(String[] args) throws IOException {
        bc01ValidCsvRecord();
        bc02ValidTsvRecord();
        bc03ExpiredCsvWaiver();
        bc04RevokedCsvWaiver();
        bc05WrongVehicleClassOrMissingDriver();
        bc06MissingRegisterFile();
        bc07CorruptedRegisterLine();
        bc08DirectoryAdapterTempTierAnd503Outage();
        System.out.println("ALL 8 BOUNDARY CONTRACT CHECKS (BC-01..BC-08) PASSED.");
    }

    private static void bc01ValidCsvRecord() throws IOException {
        Path file = writeTemp("waivers-bc01-", ".csv",
            "driverId,vehicleClass,validFrom,validTo,status\n"
          + "DRV-T1,SEDAN,2026-12-01,2026-12-31,ACTIVE\n");
        try {
            WaiverCheckResult res = new FileInsuranceWaiverAdapter(file).verifyWaiver("DRV-T1", "SEDAN", WINDOW);
            assertEqual(WaiverCheckResult.Status.APPROVED, res.getStatus(), "BC-01 approved");
            assertTrue(res.getRecord() != null && "DRV-T1".equals(res.getRecord().getDriverId()), "BC-01 record");
        } finally { Files.deleteIfExists(file); }
    }

    private static void bc02ValidTsvRecord() throws IOException {
        Path file = writeTemp("waivers-bc02-", ".tsv",
            "driverId\tvehicleClass\tvalidFrom\tvalidTo\tstatus\n"
          + "DRV-T2\tSUV\t2026-12-01\t2026-12-31\tACTIVE\n");
        try {
            WaiverCheckResult res = new FileInsuranceWaiverAdapter(file).verifyWaiver("DRV-T2", "SUV", WINDOW);
            assertEqual(WaiverCheckResult.Status.APPROVED, res.getStatus(), "BC-02 TSV approved");
        } finally { Files.deleteIfExists(file); }
    }

    private static void bc03ExpiredCsvWaiver() throws IOException {
        Path file = writeTemp("waivers-bc03-", ".csv",
            "driverId,vehicleClass,validFrom,validTo,status\n"
          + "DRV-T1,SEDAN,2026-12-01,2026-12-11,ACTIVE\n");
        try {
            WaiverCheckResult res = new FileInsuranceWaiverAdapter(file).verifyWaiver("DRV-T1", "SEDAN", WINDOW);
            assertEqual(WaiverCheckResult.Status.EXPIRED, res.getStatus(), "BC-03 expired");
        } finally { Files.deleteIfExists(file); }
    }

    private static void bc04RevokedCsvWaiver() throws IOException {
        Path file = writeTemp("waivers-bc04-", ".csv",
            "driverId,vehicleClass,validFrom,validTo,status\n"
          + "DRV-T1,SEDAN,2026-12-01,2026-12-31,REVOKED\n");
        try {
            WaiverCheckResult res = new FileInsuranceWaiverAdapter(file).verifyWaiver("DRV-T1", "SEDAN", WINDOW);
            assertEqual(WaiverCheckResult.Status.REVOKED, res.getStatus(), "BC-04 revoked");
        } finally { Files.deleteIfExists(file); }
    }

    private static void bc05WrongVehicleClassOrMissingDriver() throws IOException {
        Path file = writeTemp("waivers-bc05-", ".csv",
            "driverId,vehicleClass,validFrom,validTo,status\n"
          + "DRV-T1,SEDAN,2026-12-01,2026-12-31,ACTIVE\n");
        try {
            FileInsuranceWaiverAdapter adapter = new FileInsuranceWaiverAdapter(file);
            assertEqual(WaiverCheckResult.Status.NOT_FOUND,
                adapter.verifyWaiver("DRV-T1", "SUV", WINDOW).getStatus(), "BC-05 wrong class");
            assertEqual(WaiverCheckResult.Status.NOT_FOUND,
                adapter.verifyWaiver("UNKNOWN-99", "SEDAN", WINDOW).getStatus(), "BC-05 absent driver");
        } finally { Files.deleteIfExists(file); }
    }

    private static void bc06MissingRegisterFile() {
        Path missing = Path.of("/tmp/does-not-exist-fleet-waivers-99999.csv");
        WaiverCheckResult res = new FileInsuranceWaiverAdapter(missing).verifyWaiver("DRV-T1", "SEDAN", WINDOW);
        assertEqual(WaiverCheckResult.Status.REGISTER_UNAVAILABLE, res.getStatus(), "BC-06 missing file");
    }

    private static void bc07CorruptedRegisterLine() throws IOException {
        Path file = writeTemp("waivers-bc07-", ".csv",
            "driverId,vehicleClass,validFrom,validTo,status\n"
          + "DRV-T1,SEDAN,NOT_A_DATE,2026-12-31,ACTIVE\n");
        try {
            WaiverCheckResult res = new FileInsuranceWaiverAdapter(file).verifyWaiver("DRV-T1", "SEDAN", WINDOW);
            assertEqual(WaiverCheckResult.Status.REGISTER_CORRUPTED, res.getStatus(), "BC-07 corrupted line");
        } finally { Files.deleteIfExists(file); }
    }

    private static void bc08DirectoryAdapterTempTierAnd503Outage() {
        DriverDirectory okAdapter = new LegacyDriverDirectoryAdapter(id -> "ACTIVE|TEMP");
        DriverVerificationResult verified = okAdapter.lookupDriver("DRV-T1");
        assertTrue(verified.isVerified() && verified.getVerifiedTier() == CustomerTier.TEMP_PERMIT,
            "BC-08 TEMP mapping");

        DriverDirectory outageAdapter = new LegacyDriverDirectoryAdapter(id -> {
            throw new LegacyServiceException("HTTP 503 Service Unavailable — timeout");
        });
        DriverVerificationResult outage = outageAdapter.lookupDriver("DRV-T1");
        assertEqual(DriverVerificationResult.Status.SERVICE_UNAVAILABLE, outage.getStatus(), "BC-08 503 outage");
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
