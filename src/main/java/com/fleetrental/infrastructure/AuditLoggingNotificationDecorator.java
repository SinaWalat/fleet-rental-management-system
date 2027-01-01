package com.fleetrental.infrastructure;

import com.fleetrental.domain.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class AuditLoggingNotificationDecorator implements NotificationSender {
    private final NotificationSender delegate;
    private final List<String> auditEntries = new ArrayList<>();

    public AuditLoggingNotificationDecorator(NotificationSender delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate must not be null");
    }

    @Override
    public void sendConfirmation(RentalRecord record) throws NotificationDeliveryException {
        try {
            delegate.sendConfirmation(record);
            auditEntries.add("AUDIT:DELIVERED:" + record.getRentalId() + ":" + record.getVehicleId());
        } catch (NotificationDeliveryException ex) {
            auditEntries.add("AUDIT:FAILED:" + record.getRentalId() + ":" + ex.getMessage());
            throw ex;
        }
    }

    public List<String> getAuditEntriesSnapshot() {
        return Collections.unmodifiableList(new ArrayList<>(auditEntries));
    }
}
