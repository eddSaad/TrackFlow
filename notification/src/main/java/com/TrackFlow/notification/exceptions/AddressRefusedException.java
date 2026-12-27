package com.TrackFlow.notification.exceptions;

public class AddressRefusedException extends NotificationDeliveryException {
    public AddressRefusedException() {
        super("Address refused by the mail server");
    }
}
