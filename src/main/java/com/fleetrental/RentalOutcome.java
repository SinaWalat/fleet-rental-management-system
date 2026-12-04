package com.fleetrental;

import java.util.Objects;

public final class RentalOutcome {
    private final boolean confirmed;
    private final String code;
    private final String message;
    private final RentalRecord rentalRecord;

    private RentalOutcome(boolean confirmed, String code, String message, RentalRecord rentalRecord) {
        this.confirmed = confirmed;
        this.code = Objects.requireNonNull(code);
        this.message = Objects.requireNonNull(message);
        this.rentalRecord = rentalRecord;
    }

    public static RentalOutcome confirmed(RentalRecord record) {
        Objects.requireNonNull(record, "Confirmed outcome requires a RentalRecord.");
        return new RentalOutcome(
            true,
            "CONFIRMED",
            "Reservation " + record.getRentalId() + " confirmed for " + record.getVehicleId() + " during " + record.getPeriod(),
            record
        );
    }

    public static RentalOutcome rejected(String code, String message) {
        return new RentalOutcome(false, code, message, null);
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public RentalRecord getRentalRecord() {
        return rentalRecord;
    }
}
