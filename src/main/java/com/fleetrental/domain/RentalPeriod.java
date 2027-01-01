package com.fleetrental.domain;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

public final class RentalPeriod {
    private final LocalDate start;
    private final LocalDate end;

    private RentalPeriod(LocalDate start, LocalDate end) {
        this.start = start;
        this.end = end;
    }

    public static RentalPeriod of(LocalDate start, LocalDate end) {
        if (start == null || end == null) {
            throw new IllegalArgumentException("Start and end dates must not be null.");
        }
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException(
                "Invalid rental period [" + start + ", " + end + "): start must be strictly before end."
            );
        }
        return new RentalPeriod(start, end);
    }

    public long durationDays() {
        return ChronoUnit.DAYS.between(start, end);
    }

    public boolean overlaps(RentalPeriod other) {
        Objects.requireNonNull(other, "Comparison period must not be null.");
        return this.start.isBefore(other.end) && other.start.isBefore(this.end);
    }

    public LocalDate getStart() {
        return start;
    }

    public LocalDate getEnd() {
        return end;
    }

    @Override
    public String toString() {
        return "[" + start + ", " + end + ")";
    }
}
