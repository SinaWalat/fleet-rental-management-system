package com.fleetrental.domain;

import java.util.Objects;

public final class InsuranceWaiverGate {
    private final InsuranceWaiverRegister register;

    public InsuranceWaiverGate(InsuranceWaiverRegister register) {
        this.register = Objects.requireNonNull(register, "register must not be null");
    }

    public WaiverCheckResult verify(String driverId, String vehicleClass, RentalPeriod period) {
        if (driverId == null || driverId.isBlank() || vehicleClass == null || vehicleClass.isBlank()) {
            return WaiverCheckResult.notFound(String.valueOf(driverId), String.valueOf(vehicleClass));
        }
        Objects.requireNonNull(period, "period must not be null");
        return register.verifyWaiver(driverId.trim(), vehicleClass.trim(), period);
    }
}
