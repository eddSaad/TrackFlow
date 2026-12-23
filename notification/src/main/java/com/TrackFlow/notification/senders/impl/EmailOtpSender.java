package com.TrackFlow.notification.senders.impl;

import com.TrackFlow.notification.entities.ContactChannel;
import com.TrackFlow.notification.senders.EmailSender;
import com.TrackFlow.notification.senders.OtpSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EmailOtpSender implements OtpSender {

    private final EmailSender emailSender;

    @Override
    public ContactChannel channel() {
        return ContactChannel.EMAIL;
    }

    @Override
    public void send(String recipient, String code) {
        emailSender.send(recipient, "TrackFlow : votre code de vérification",
                "Votre code de vérification TrackFlow : " + code
                        + "\nNe le partagez avec personne.");
    }
}
