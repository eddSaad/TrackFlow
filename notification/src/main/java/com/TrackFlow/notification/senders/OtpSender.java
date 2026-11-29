package com.TrackFlow.notification.senders;

import com.TrackFlow.notification.entities.ContactChannel;

public interface OtpSender {
    ContactChannel channel();
    void send(String recipient, String code);
}