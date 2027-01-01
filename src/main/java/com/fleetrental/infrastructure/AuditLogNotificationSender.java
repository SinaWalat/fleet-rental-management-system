package com.fleetrental.infrastructure;

import com.fleetrental.domain.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class AuditLogNotificationSender implements NotificationSender {
    private final List<String> sentMessages = new ArrayList<>();

    @Override
    public void sendConfirmation(RentalRecord record) {
        Objects.requireNonNull(record, "record must not be null");
        sentMessages.add("CONFIRMED:" + record.getRentalId() + ":" + record.getVehicleId() + ":" + record.getPeriod());
    }

    public List<String> getSentMessagesSnapshot() {
        return Collections.unmodifiableList(new ArrayList<>(sentMessages));
    }
}
