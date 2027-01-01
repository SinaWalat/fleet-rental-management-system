package com.fleetrental.ui;

import com.fleetrental.application.FleetRentalCoordinator;
import com.fleetrental.domain.AvailabilityResult;
import com.fleetrental.domain.CustomerTier;
import com.fleetrental.domain.RentalOutcome;

import java.time.LocalDate;
import java.util.Objects;

public final class FleetRentalConsoleView {
    private final FleetRentalCoordinator coordinator;

    public FleetRentalConsoleView(FleetRentalCoordinator coordinator) {
        this.coordinator = Objects.requireNonNull(coordinator, "coordinator must not be null");
    }

    public String renderAvailability(String vehicleId, LocalDate start, LocalDate end) {
        AvailabilityResult result = coordinator.checkAvailability(vehicleId, start, end);
        return "[AVAILABILITY] " + vehicleId + " -> " + result;
    }

    public String renderReservation(String customerId, CustomerTier tier, String vehicleId, LocalDate start, LocalDate end) {
        RentalOutcome outcome = coordinator.reserveVehicle(customerId, tier, vehicleId, start, end);
        return "[BOOKING] " + outcome.getCode() + " | confirmed=" + outcome.isConfirmed()
                + " | notified=" + outcome.isNotificationSent() + " | " + outcome.getMessage();
    }
}
