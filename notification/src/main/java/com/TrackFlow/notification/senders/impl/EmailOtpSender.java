package com.TrackFlow.notification.senders.impl;

import com.TrackFlow.notification.entities.ContactChannel;
import com.TrackFlow.notification.exceptions.InvalidRecipientException;
import com.TrackFlow.notification.exceptions.NotificationDeliveryException;
import com.TrackFlow.notification.senders.OtpSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class EmailOtpSender implements OtpSender {

    private final JavaMailSender mailSender;
    private final String from;

    public EmailOtpSender(JavaMailSender mailSender,
                          @Value("${notification.mail.from:no-reply@trackflow.local}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public ContactChannel channel() {
        return ContactChannel.EMAIL;
    }

    @Override
    public void send(String recipient, String code) {
        if (!recipient.matches("^[^@\\s]+@[^@\\s]+$")) {
            throw new InvalidRecipientException();
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(recipient);
        message.setSubject("TrackFlow : votre code de vérification");
        message.setText("Votre code de vérification TrackFlow : " + code
                + "\nNe le partagez avec personne.");
        try {
            mailSender.send(message);
        } catch (MailException e) {
            throw new NotificationDeliveryException(e);
        }
    }
}