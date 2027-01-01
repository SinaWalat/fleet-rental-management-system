package com.fleetrental.domain;

import java.util.Objects;

public final class AvailabilityResult {
    private final String status;
    private final String vehicleId;
    private final String conflictingRentalId;
    private final String detail;

    private AvailabilityResult(String status, String vehicleId, String conflictingRentalId, String detail) {
        this.status = Objects.requireNonNull(status);
        this.vehicleId = vehicleId;
        this.conflictingRentalId = conflictingRentalId;
        this.detail = Objects.requireNonNull(detail);
    }

    public static AvailabilityResult available(String vehicleId, RentalPeriod period) {
        return new AvailabilityResult(
            "AVAILABLE",
            vehicleId,
            null,
            vehicleId + " is available for " + period
        );
    }

    public static AvailabilityResult unavailable(String vehicleId, String conflictingRentalId, String detail) {
        return new AvailabilityResult("UNAVAILABLE", vehicleId, conflictingRentalId, detail);
    }

    public static AvailabilityResult invalidPeriod(String vehicleId, String detail) {
        return new AvailabilityResult("INVALID_PERIOD", vehicleId, null, detail);
    }

    public String getStatus() {
        return status;
    }

    public String getVehicleId() {
        return vehicleId;
    }

    public String getConflictingRentalId() {
        return conflictingRentalId;
    }

    public String getDetail() {
        return detail;
    }
}
