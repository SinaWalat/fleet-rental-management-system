package com.fleetrental.domain;

import java.util.Objects;

public final class DriverVerificationResult {
    public enum Status { VERIFIED, NOT_FOUND, CORRUPTED_DATA, SERVICE_UNAVAILABLE }

    private final Status status;
    private final CustomerTier verifiedTier;
    private final String reason;

    private DriverVerificationResult(Status status, CustomerTier verifiedTier, String reason) {
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.verifiedTier = verifiedTier;
        this.reason = Objects.requireNonNull(reason, "reason must not be null");
    }

    public static DriverVerificationResult verified(CustomerTier tier) {
        Objects.requireNonNull(tier, "tier must not be null");
        return new DriverVerificationResult(Status.VERIFIED, tier, "Driver verified as " + tier);
    }

    public static DriverVerificationResult notFound(String customerId) {
        return new DriverVerificationResult(Status.NOT_FOUND, null, "No license record for " + customerId);
    }

    public static DriverVerificationResult corrupted(String rawPayload) {
        return new DriverVerificationResult(Status.CORRUPTED_DATA, null, "Unrecognised legacy payload: " + rawPayload);
    }

    public static DriverVerificationResult unavailable(String detail) {
        return new DriverVerificationResult(Status.SERVICE_UNAVAILABLE, null, "Legacy directory unavailable: " + detail);
    }

    public Status getStatus() { return status; }
    public CustomerTier getVerifiedTier() { return verifiedTier; }
    public String getReason() { return reason; }
    public boolean isVerified() { return status == Status.VERIFIED; }
}
