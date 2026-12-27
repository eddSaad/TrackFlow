package com.TrackFlow.notification.senders;

import com.TrackFlow.notification.exceptions.InvalidRecipientException;
import com.TrackFlow.notification.exceptions.NotificationDeliveryException;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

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
        checkAddress(recipient);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText(text);

        deliver(() -> mailSender.send(message));
    }

    /** One message with the two versions: the program of the reader chooses. */
    public void send(String recipient, String subject, String text, String html) {
        checkAddress(recipient);

        MimeMessage message = mimeMessage(recipient, subject, text, html);
        deliver(() -> mailSender.send(message));
    }

    private MimeMessage mimeMessage(String recipient, String subject, String text, String html) {
        try {
            MimeMessageHelper message = new MimeMessageHelper(
                    mailSender.createMimeMessage(), true, StandardCharsets.UTF_8.name());
            message.setFrom(from);
            message.setTo(recipient);
            message.setSubject(subject);
            message.setText(text, html);
            return message.getMimeMessage();
        } catch (AddressException e) {
            throw new InvalidRecipientException();
        } catch (MessagingException e) {
            throw new NotificationDeliveryException("Email not written: " + e.getClass().getSimpleName());
        }
    }

    private static void checkAddress(String recipient) {
        if (!recipient.matches("^[^@\\s]+@[^@\\s]+$")) {
            throw new InvalidRecipientException();
        }
    }

    private static void deliver(Runnable sending) {
        try {
            sending.run();
        } catch (MailException e) {
            throw MailFailures.translate(e);
        }
    }
}
