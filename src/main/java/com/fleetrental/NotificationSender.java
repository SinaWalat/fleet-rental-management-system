package com.fleetrental;

public interface NotificationSender {
    void sendConfirmation(RentalRecord record) throws NotificationDeliveryException;
}
