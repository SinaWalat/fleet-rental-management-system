package com.fleetrental.infrastructure;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public final class LegacyLateReturnFineReport {
    private final LateReturnFineCalculator calculator;

    public LegacyLateReturnFineReport() {
        this(new LateReturnFineCalculator());
    }

    LegacyLateReturnFineReport(LateReturnFineCalculator calculator) {
        this.calculator = Objects.requireNonNull(calculator, "calculator must not be null");
    }

    /** Preserved legacy public signature — delegates to package-private clock seam. */
    public String generateReport(List<LegacyReturnEntry> entries) {
        return generateReport(entries, LocalDate.now());
    }

    /** Package-private seam enabling deterministic characterisation testing without changing public API. */
    String generateReport(List<LegacyReturnEntry> entries, LocalDate referenceDate) {
        Objects.requireNonNull(entries, "entries must not be null");
        Objects.requireNonNull(referenceDate, "referenceDate must not be null");

        StringBuilder sb = new StringBuilder();
        sb.append(formatHeader(referenceDate)).append('\n');

        long totalFine = 0L;
        if (entries.isEmpty()) {
            sb.append("NO_RECORDS").append('\n');
        } else {
            for (LegacyReturnEntry entry : entries) {
                long daysLate = calculator.computeDaysLate(entry, referenceDate);
                long billableDays = calculator.computeBillableDays(entry.getTierCode(), daysLate);
                long fine = calculator.computeFineDollars(entry.getTierCode(), billableDays);
                totalFine += fine;
                sb.append(formatRow(entry, daysLate, billableDays, fine)).append('\n');
            }
        }

        sb.append(formatFooter(totalFine));
        return sb.toString();
    }

    private String formatHeader(LocalDate referenceDate) {
        return "LATE_RETURN_FINE_REPORT (AS_OF=" + referenceDate + ")";
    }

    private String formatRow(LegacyReturnEntry entry, long daysLate, long billableDays, long fine) {
        return entry.getRentalId() + " | " + entry.getTierCode()
                + " | late=" + daysLate + "d | billable=" + billableDays + "d | fine=$" + fine;
    }

    private String formatFooter(long totalFine) {
        return "TOTAL_FINE=$" + totalFine;
    }
}
