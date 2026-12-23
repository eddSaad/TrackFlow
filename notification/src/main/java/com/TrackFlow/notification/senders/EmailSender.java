package com.TrackFlow.notification.senders;

import com.TrackFlow.notification.exceptions.InvalidRecipientException;
import com.TrackFlow.notification.exceptions.NotificationDeliveryException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class EmailSender {

    private final JavaMailSender mailSender;
    private final String from;

    public EmailSender(JavaMailSender mailSender,
                       @Value("${notification.mail.from:no-reply@trackflow.local}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    public void send(String recipient, String subject, String text) {
        if (!recipient.matches("^[^@\\s]+@[^@\\s]+$")) {
            throw new InvalidRecipientException();
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(text);

        try {
            mailSender.send(message);
        } catch (MailException e) {
            throw new NotificationDeliveryException(e);
        }
    }
}
