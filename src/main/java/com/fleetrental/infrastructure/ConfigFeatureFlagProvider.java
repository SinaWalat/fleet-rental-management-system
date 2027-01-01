package com.fleetrental.infrastructure;

import com.fleetrental.domain.FeatureFlagProvider;

import java.util.HashMap;
import java.util.Map;

public final class ConfigFeatureFlagProvider implements FeatureFlagProvider {
    private final Map<String, Boolean> flags = new HashMap<>();

    public ConfigFeatureFlagProvider() {
        flags.put(TEMP_PERMIT_ENABLED, false);
    }

    public ConfigFeatureFlagProvider(boolean tempPermitEnabled) {
        flags.put(TEMP_PERMIT_ENABLED, tempPermitEnabled);
    }

    public void setFlag(String flagName, boolean enabled) {
        flags.put(flagName, enabled);
    }

    @Override
    public boolean isEnabled(String flagName) {
        return Boolean.TRUE.equals(flags.get(flagName));
    }
}
