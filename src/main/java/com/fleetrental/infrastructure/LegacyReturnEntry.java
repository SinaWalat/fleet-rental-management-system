package com.fleetrental.infrastructure;

import java.time.LocalDate;
import java.util.Objects;

public final class LegacyReturnEntry {
    private final String rentalId;
    private final String tierCode;
    private final LocalDate dueDate;
    private final LocalDate returnDate;

    public LegacyReturnEntry(String rentalId, String tierCode, LocalDate dueDate, LocalDate returnDate) {
        this.rentalId = Objects.requireNonNull(rentalId, "rentalId must not be null");
        this.tierCode = Objects.requireNonNull(tierCode, "tierCode must not be null");
        this.dueDate = Objects.requireNonNull(dueDate, "dueDate must not be null");
        this.returnDate = returnDate;
    }

    public String getRentalId() { return rentalId; }
    public String getTierCode() { return tierCode; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDate getReturnDate() { return returnDate; }
}
