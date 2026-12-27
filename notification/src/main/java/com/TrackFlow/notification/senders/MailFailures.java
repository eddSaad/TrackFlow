package com.TrackFlow.notification.senders;

import com.TrackFlow.notification.exceptions.AddressRefusedException;
import com.TrackFlow.notification.exceptions.MailServerUnavailableException;
import com.TrackFlow.notification.exceptions.NotificationDeliveryException;
import jakarta.mail.MessagingException;
import org.eclipse.angus.mail.smtp.SMTPAddressFailedException;
import org.eclipse.angus.mail.smtp.SMTPSendFailedException;
import org.eclipse.angus.mail.smtp.SMTPSenderFailedException;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;

import java.io.IOException;
import java.util.List;
import java.util.stream.Stream;

/** Tells why an email was not sent. The answers of the mail server stay here: they contain the address. */
final class MailFailures {

    private MailFailures() {
    }

    static NotificationDeliveryException translate(MailException ex) {
        // Spring gives a cause only when the connection failed, before any email
        if (ex instanceof MailSendException && ex.getCause() != null) {
            return new MailServerUnavailableException();
        }
        List<Throwable> causes = ex instanceof MailSendException sendException
                ? Stream.of(sendException.getMessageExceptions()).flatMap(MailFailures::chainOf).toList()
                : List.of();
        if (causes.stream().anyMatch(MailFailures::isTemporary)) {
            return new MailServerUnavailableException();
        }
        if (causes.stream().anyMatch(SMTPAddressFailedException.class::isInstance)) {
            return new AddressRefusedException();
        }
        return new NotificationDeliveryException("Email not sent: " + ex.getClass().getSimpleName());
    }

    /** The connection was lost, or the server answers 4xx: it asks to try again later. */
    private static boolean isTemporary(Throwable cause) {
        int code = codeOf(cause);
        return cause instanceof IOException || code >= 400 && code < 500;
    }

    /** 0 when the server gave no code. */
    private static int codeOf(Throwable cause) {
        return switch (cause) {
            case SMTPAddressFailedException refused -> refused.getReturnCode();
            case SMTPSenderFailedException refused -> refused.getReturnCode();
            case SMTPSendFailedException refused -> refused.getReturnCode();
            default -> 0;
        };
    }

    /** The mail library links its exceptions with getNextException. */
    private static Stream<Throwable> chainOf(Throwable first) {
        return Stream.iterate(first, cause -> cause != null,
                cause -> cause instanceof MessagingException mail && mail.getNextException() != null
                        ? mail.getNextException() : cause.getCause());
    }
}
