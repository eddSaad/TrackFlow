package com.TrackFlow.notification.exceptions;

/** Can work later. */
public class MailServerUnavailableException extends NotificationDeliveryException {
    public MailServerUnavailableException() {
        super("Mail server unavailable");
    }
}
