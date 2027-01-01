package com.fleetrental.domain;

public interface FeatureFlagProvider {
    String TEMP_PERMIT_ENABLED = "temp.permit.enabled";

    boolean isEnabled(String flagName);
}
