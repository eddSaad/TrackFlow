package com.TrackFlow.notification.exceptions;

public class NotificationDeliveryException extends RuntimeException {
    public NotificationDeliveryException(Throwable cause) { super("Notification delivery failed", cause); }
}