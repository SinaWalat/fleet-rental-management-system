package com.fleetrental.ui;

import com.fleetrental.application.*;
import com.fleetrental.domain.*;
import com.fleetrental.infrastructure.*;

import java.util.EnumMap;
import java.util.Map;

public final class FleetRentalCompositionRoot {
    private FleetRentalCompositionRoot() {}

    public static FleetRentalCoordinator createDefault() {
        return createWith(new InMemoryRentalRepository(), new SystemDateProvider(), new AuditLogNotificationSender());
    }

    public static FleetRentalCoordinator createWith(
        RentalRepository repository, DateProvider dateProvider, NotificationSender notificationSender
    ) {
        return createWithCr01(
            repository,
            dateProvider,
            notificationSender,
            new ConfigFeatureFlagProvider(false),
            (driver, vClass, period) ->
                WaiverCheckResult.registerUnavailable("No insurance waiver register configured.")
        );
    }

    public static FleetRentalCoordinator createWithCr01(
        RentalRepository repository,
        DateProvider dateProvider,
        NotificationSender notificationSender,
        FeatureFlagProvider featureFlagProvider,
        InsuranceWaiverRegister waiverRegister
    ) {
        Map<CustomerTier, RentalPolicy> policies = new EnumMap<>(CustomerTier.class);
        policies.put(CustomerTier.INDIVIDUAL, new IndividualRentalPolicy());
        policies.put(CustomerTier.CORPORATE, new CorporateRentalPolicy());
        policies.put(CustomerTier.TEMP_PERMIT, new TempPermitRentalPolicy());
        return new FleetRentalCoordinator(
            repository,
            policies,
            dateProvider,
            notificationSender,
            featureFlagProvider,
            new InsuranceWaiverGate(waiverRegister)
        );
    }
}
