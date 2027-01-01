package com.fleetrental.domain;

public interface NotificationSender {
    void sendConfirmation(RentalRecord record) throws NotificationDeliveryException;
}
