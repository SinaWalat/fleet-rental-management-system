package com.fleetrental.infrastructure;

import java.time.LocalDate;
import java.util.List;

public final class LegacyReportCharacterisationChecks {
    private static final LocalDate AS_OF = LocalDate.of(2026, 12, 14);
    private static final LocalDate DUE = LocalDate.of(2026, 12, 10);

    public static void main(String[] args) {
        LegacyLateReturnFineReport report = new LegacyLateReturnFineReport();
        ct01EmptyInput(report);
        ct02IndividualExactGraceBoundary(report);
        ct03IndividualOverGrace(report);
        ct04CorporateExactGraceBoundary(report);
        ct05CorporateUnreturnedUsesClockSeam(report);
        ct06SuspectedDefectSd01UnknownTierFallback(report);
        System.out.println("ALL 6 LEGACY CHARACTERISATION CHECKS (CT-01..CT-06) PASSED.");
    }

    private static void ct01EmptyInput(LegacyLateReturnFineReport report) {
        String out = report.generateReport(List.of(), AS_OF);
        assertContains(out, "LATE_RETURN_FINE_REPORT (AS_OF=2026-12-14)", "CT-01 header");
        assertContains(out, "NO_RECORDS", "CT-01 empty marker");
        assertContains(out, "TOTAL_FINE=$0", "CT-01 zero total");
    }

    private static void ct02IndividualExactGraceBoundary(LegacyLateReturnFineReport report) {
        LegacyReturnEntry entry = new LegacyReturnEntry("RNT-101", "INDIVIDUAL", DUE, LocalDate.of(2026, 12, 11));
        String out = report.generateReport(List.of(entry), AS_OF);
        assertContains(out, "RNT-101 | INDIVIDUAL | late=1d | billable=0d | fine=$0", "CT-02 grace row");
        assertContains(out, "TOTAL_FINE=$0", "CT-02 total");
    }

    private static void ct03IndividualOverGrace(LegacyLateReturnFineReport report) {
        LegacyReturnEntry entry = new LegacyReturnEntry("RNT-102", "INDIVIDUAL", DUE, LocalDate.of(2026, 12, 12));
        String out = report.generateReport(List.of(entry), AS_OF);
        assertContains(out, "RNT-102 | INDIVIDUAL | late=2d | billable=1d | fine=$40", "CT-03 over grace");
        assertContains(out, "TOTAL_FINE=$40", "CT-03 total");
    }

    private static void ct04CorporateExactGraceBoundary(LegacyLateReturnFineReport report) {
        LegacyReturnEntry entry = new LegacyReturnEntry("RNT-103", "CORPORATE", DUE, LocalDate.of(2026, 12, 12));
        String out = report.generateReport(List.of(entry), AS_OF);
        assertContains(out, "RNT-103 | CORPORATE | late=2d | billable=0d | fine=$0", "CT-04 corp grace");
        assertContains(out, "TOTAL_FINE=$0", "CT-04 total");
    }

    private static void ct05CorporateUnreturnedUsesClockSeam(LegacyLateReturnFineReport report) {
        LegacyReturnEntry entry = new LegacyReturnEntry("RNT-104", "CORPORATE", DUE, null);
        String out = report.generateReport(List.of(entry), AS_OF);
        assertContains(out, "RNT-104 | CORPORATE | late=4d | billable=2d | fine=$50", "CT-05 clock seam");
        assertContains(out, "TOTAL_FINE=$50", "CT-05 total");
    }

    private static void ct06SuspectedDefectSd01UnknownTierFallback(LegacyLateReturnFineReport report) {
        // Pinned current behaviour (SD-01): TEMP_PERMIT hits fallback else branch ($40/day, 1-day grace)
        LegacyReturnEntry entry = new LegacyReturnEntry("RNT-105", "TEMP_PERMIT", DUE, LocalDate.of(2026, 12, 13));
        String out = report.generateReport(List.of(entry), AS_OF);
        assertContains(out, "RNT-105 | TEMP_PERMIT | late=3d | billable=2d | fine=$80", "CT-06 SD-01 pinned");
        assertContains(out, "TOTAL_FINE=$80", "CT-06 total");
    }

    private static void assertContains(String actual, String expectedSubstring, String label) {
        if (!actual.contains(expectedSubstring)) {
            throw new AssertionError("FAILED " + label + ": expected [" + expectedSubstring + "] in:\n" + actual);
        }
    }
}
