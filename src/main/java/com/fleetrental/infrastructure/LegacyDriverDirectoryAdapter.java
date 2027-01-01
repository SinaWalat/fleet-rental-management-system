package com.fleetrental.infrastructure;

import com.fleetrental.domain.*;

import java.util.Objects;

public final class LegacyDriverDirectoryAdapter implements DriverDirectory {
    private final LegacyLicenseService legacyService;

    public LegacyDriverDirectoryAdapter(LegacyLicenseService legacyService) {
        this.legacyService = Objects.requireNonNull(legacyService, "legacyService must not be null");
    }

    @Override
    public DriverVerificationResult lookupDriver(String customerId) {
        if (customerId == null || customerId.isBlank()) {
            return DriverVerificationResult.notFound(String.valueOf(customerId));
        }
        String raw;
        try {
            raw = legacyService.fetchRawDriverRecord(customerId);
        } catch (LegacyServiceException ex) {
            return DriverVerificationResult.unavailable(ex.getMessage());
        }
        if (raw == null || raw.isBlank() || "NOT_FOUND".equalsIgnoreCase(raw.trim())) {
            return DriverVerificationResult.notFound(customerId);
        }
        String[] parts = raw.split("\\|", -1);
        if (parts.length != 2 || !"ACTIVE".equals(parts[0].trim())) {
            return DriverVerificationResult.corrupted(raw);
        }
        String code = parts[1].trim();
        if ("IND".equals(code)) {
            return DriverVerificationResult.verified(CustomerTier.INDIVIDUAL);
        }
        if ("CORP".equals(code)) {
            return DriverVerificationResult.verified(CustomerTier.CORPORATE);
        }
        if ("TEMP".equals(code)) {
            return DriverVerificationResult.verified(CustomerTier.TEMP_PERMIT);
        }
        return DriverVerificationResult.corrupted(raw);
    }
}
