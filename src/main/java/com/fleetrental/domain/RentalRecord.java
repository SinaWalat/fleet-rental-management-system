package com.fleetrental.domain;

import java.util.Objects;

public final class RentalRecord {
    private final String rentalId;
    private final String vehicleId;
    private final String customerId;
    private final CustomerTier customerTier;
    private final RentalPeriod period;

    public RentalRecord(
        String rentalId,
        String vehicleId,
        String customerId,
        CustomerTier customerTier,
        RentalPeriod period
    ) {
        this.rentalId = Objects.requireNonNull(rentalId, "rentalId must not be null");
        this.vehicleId = Objects.requireNonNull(vehicleId, "vehicleId must not be null");
        this.customerId = Objects.requireNonNull(customerId, "customerId must not be null");
        this.customerTier = Objects.requireNonNull(customerTier, "customerTier must not be null");
        this.period = Objects.requireNonNull(period, "period must not be null");
    }

    public boolean overlaps(String candidateVehicleId, RentalPeriod candidatePeriod) {
        return this.vehicleId.equals(candidateVehicleId) && this.period.overlaps(candidatePeriod);
    }

    public String getRentalId() {
        return rentalId;
    }

    public String getVehicleId() {
        return vehicleId;
    }

    public String getCustomerId() {
        return customerId;
    }

    public CustomerTier getCustomerTier() {
        return customerTier;
    }

    public RentalPeriod getPeriod() {
        return period;
    }
}
