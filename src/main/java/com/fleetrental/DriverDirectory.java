package com.fleetrental;

public interface DriverDirectory {
    DriverVerificationResult lookupDriver(String customerId);
}
