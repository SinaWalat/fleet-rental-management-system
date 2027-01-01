package com.fleetrental.domain;

public interface InsuranceWaiverRegister {
    WaiverCheckResult verifyWaiver(String driverId, String vehicleClass, RentalPeriod period);
}
