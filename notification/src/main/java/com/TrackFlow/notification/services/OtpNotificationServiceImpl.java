package com.TrackFlow.notification.services;

import com.TrackFlow.notification.dtos.request.SendOtpRequest;
import com.TrackFlow.notification.entities.ContactChannel;
import com.TrackFlow.notification.senders.OtpSender;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class OtpNotificationServiceImpl implements OtpNotificationService{

    private final Map<ContactChannel, OtpSender> senders;

    public OtpNotificationServiceImpl(List<OtpSender> senders) {
        this.senders = senders.stream()
                .collect(Collectors.toMap(OtpSender::channel, Function.identity()));
    }

    @Override
    public void sendOtp(SendOtpRequest request) {
        senders.get(request.channel()).send(request.recipient(), request.code());
    }
}