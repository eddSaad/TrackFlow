package com.TrackFlow.notification.senders.impl;

import com.TrackFlow.notification.entities.ContactChannel;
import com.TrackFlow.notification.exceptions.ChannelUnavailableException;
import com.TrackFlow.notification.senders.OtpSender;
import org.springframework.stereotype.Component;

@Component
public class PhoneOtpSender implements OtpSender {

    @Override
    public ContactChannel channel() {
        return ContactChannel.PHONE;
    }

    @Override
    public void send(String recipient, String code) {
        throw new ChannelUnavailableException();
    }
}