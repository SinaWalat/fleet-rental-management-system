package com.fleetrental.domain;

import java.util.Objects;

public final class RentalOutcome {
    private final boolean confirmed;
    private final boolean notificationSent;
    private final String code;
    private final String message;
    private final RentalRecord rentalRecord;

    private RentalOutcome(boolean confirmed, boolean notificationSent, String code, String message, RentalRecord rentalRecord) {
        this.confirmed = confirmed;
        this.notificationSent = notificationSent;
        this.code = Objects.requireNonNull(code);
        this.message = Objects.requireNonNull(message);
        this.rentalRecord = rentalRecord;
    }

    public static RentalOutcome confirmed(RentalRecord record) {
        Objects.requireNonNull(record, "Confirmed outcome requires a RentalRecord.");
        return new RentalOutcome(true, true, "CONFIRMED",
            "Reservation " + record.getRentalId() + " confirmed for " + record.getVehicleId() + " during " + record.getPeriod(),
            record);
    }

    public static RentalOutcome confirmedWithNotificationWarning(RentalRecord record, String failureDetail) {
        Objects.requireNonNull(record, "Confirmed outcome requires a RentalRecord.");
        return new RentalOutcome(true, false, "CONFIRMED_NOTIFICATION_FAILED",
            "Reservation " + record.getRentalId() + " saved, but notification failed: " + failureDetail,
            record);
    }

    public static RentalOutcome rejected(String code, String message) {
        return new RentalOutcome(false, false, code, message, null);
    }

    public boolean isConfirmed() { return confirmed; }
    public boolean isNotificationSent() { return notificationSent; }
    public String getCode() { return code; }
    public String getMessage() { return message; }
    public RentalRecord getRentalRecord() { return rentalRecord; }
}
