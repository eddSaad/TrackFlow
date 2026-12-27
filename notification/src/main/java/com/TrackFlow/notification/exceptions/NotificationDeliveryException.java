package com.TrackFlow.notification.exceptions;

/** Without the cause, because the messages of a mail server contain email addresses. */
public class NotificationDeliveryException extends RuntimeException {
    public NotificationDeliveryException(String message) {
        super(message);
    }
}
