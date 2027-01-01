package com.fleetrental.infrastructure;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class LateReturnFineCalculator {
    private static final int INDIVIDUAL_GRACE_DAYS = 1;
    private static final int INDIVIDUAL_DAILY_FINE = 40;
    private static final int CORPORATE_GRACE_DAYS = 2;
    private static final int CORPORATE_DAILY_FINE = 25;

    public long computeDaysLate(LegacyReturnEntry entry, LocalDate referenceDate) {
        LocalDate effectiveReturn = entry.getReturnDate() != null ? entry.getReturnDate() : referenceDate;
        long diff = ChronoUnit.DAYS.between(entry.getDueDate(), effectiveReturn);
        return Math.max(0L, diff);
    }

    public long computeBillableDays(String tierCode, long daysLate) {
        // Preserves legacy fallback else-branch (SD-01) during structural refactoring
        int grace = "CORPORATE".equals(tierCode) ? CORPORATE_GRACE_DAYS : INDIVIDUAL_GRACE_DAYS;
        return Math.max(0L, daysLate - grace);
    }

    public long computeFineDollars(String tierCode, long billableDays) {
        // Preserves legacy fallback else-branch (SD-01) during structural refactoring
        int dailyRate = "CORPORATE".equals(tierCode) ? CORPORATE_DAILY_FINE : INDIVIDUAL_DAILY_FINE;
        return billableDays * dailyRate;
    }
}
