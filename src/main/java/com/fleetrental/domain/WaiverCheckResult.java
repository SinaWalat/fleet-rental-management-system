package com.fleetrental.domain;

import java.util.Objects;

public final class WaiverCheckResult {
    public enum Status {
        APPROVED,
        NOT_FOUND,
        EXPIRED,
        REVOKED,
        REGISTER_UNAVAILABLE,
        REGISTER_CORRUPTED
    }

    private final Status status;
    private final InsuranceWaiverRecord record;
    private final String message;

    private WaiverCheckResult(Status status, InsuranceWaiverRecord record, String message) {
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.record = record;
        this.message = Objects.requireNonNull(message, "message must not be null");
    }

    public static WaiverCheckResult approved(InsuranceWaiverRecord record) {
        Objects.requireNonNull(record, "record must not be null");
        return new WaiverCheckResult(Status.APPROVED, record, "Active insurance waiver verified.");
    }

    public static WaiverCheckResult notFound(String driverId, String vehicleClass) {
        return new WaiverCheckResult(Status.NOT_FOUND, null,
            "No matching insurance waiver for driver " + driverId + " and class " + vehicleClass + ".");
    }

    public static WaiverCheckResult expired(InsuranceWaiverRecord record) {
        return new WaiverCheckResult(Status.EXPIRED, record,
            "Insurance waiver does not cover the requested rental period.");
    }

    public static WaiverCheckResult revoked(InsuranceWaiverRecord record) {
        return new WaiverCheckResult(Status.REVOKED, record, "Insurance waiver has been revoked.");
    }

    public static WaiverCheckResult registerUnavailable(String detail) {
        return new WaiverCheckResult(Status.REGISTER_UNAVAILABLE, null,
            "Insurance waiver register unavailable: " + detail);
    }

    public static WaiverCheckResult registerCorrupted(String detail) {
        return new WaiverCheckResult(Status.REGISTER_CORRUPTED, null,
            "Insurance waiver register corrupted: " + detail);
    }

    public Status getStatus() { return status; }
    public InsuranceWaiverRecord getRecord() { return record; }
    public String getMessage() { return message; }
    public boolean isApproved() { return status == Status.APPROVED; }

    public String getRejectionCode() {
        return switch (status) {
            case APPROVED -> "APPROVED";
            case NOT_FOUND -> "WAIVER_NOT_FOUND";
            case EXPIRED -> "WAIVER_EXPIRED";
            case REVOKED -> "WAIVER_REVOKED";
            case REGISTER_UNAVAILABLE -> "WAIVER_REGISTER_UNAVAILABLE";
            case REGISTER_CORRUPTED -> "WAIVER_REGISTER_CORRUPTED";
        };
    }
}
