package com.fleetrental.domain;

public interface DriverDirectory {
    DriverVerificationResult lookupDriver(String customerId);
}
