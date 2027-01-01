package com.fleetrental.domain;

import java.time.LocalDate;
import java.util.Objects;

public final class InsuranceWaiverRecord {
    private final String driverId;
    private final String vehicleClass;
    private final LocalDate validFrom;
    private final LocalDate validTo;
    private final String status;

    public InsuranceWaiverRecord(
        String driverId, String vehicleClass, LocalDate validFrom, LocalDate validTo, String status
    ) {
        this.driverId = Objects.requireNonNull(driverId, "driverId must not be null");
        this.vehicleClass = Objects.requireNonNull(vehicleClass, "vehicleClass must not be null");
        this.validFrom = Objects.requireNonNull(validFrom, "validFrom must not be null");
        this.validTo = Objects.requireNonNull(validTo, "validTo must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
    }

    public String getDriverId() { return driverId; }
    public String getVehicleClass() { return vehicleClass; }
    public LocalDate getValidFrom() { return validFrom; }
    public LocalDate getValidTo() { return validTo; }
    public String getStatus() { return status; }

    public boolean coversPeriod(RentalPeriod period) {
        return !validFrom.isAfter(period.getStart()) && !validTo.isBefore(period.getEnd());
    }
}
