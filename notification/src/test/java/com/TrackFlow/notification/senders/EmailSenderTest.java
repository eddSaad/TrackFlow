package com.TrackFlow.notification.senders;

import com.TrackFlow.notification.exceptions.AddressRefusedException;
import com.TrackFlow.notification.exceptions.InvalidRecipientException;
import com.TrackFlow.notification.exceptions.MailServerUnavailableException;
import com.TrackFlow.notification.exceptions.NotificationDeliveryException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.io.IOException;
import java.net.ServerSocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/** What the real mail library throws for each answer of a mail server. */
class EmailSenderTest {

    private static final String ADDRESS = "hind@example.com";

    @ParameterizedTest(name = "{0} answered with: {1}")
    @CsvSource({
            "RCPT, 550 5.1.1 <hind@example.com> unknown",
            "RCPT, 553 5.1.3 <hind@example.com> bad address"
    })
    void refusedAddress(String command, String answer) throws IOException {
        assertFailure(command, answer, AddressRefusedException.class);
    }

    @ParameterizedTest(name = "{0} answered with: {1}")
    @CsvSource({
            "RCPT, 450 4.2.1 <hind@example.com> try later",
            "RCPT, 451 4.7.1 <hind@example.com> greylisted",
            "MAIL, 421 4.3.2 closing",
            "DATA, 451 4.3.0 try later",
            // The connection is closed in the middle of the email
            "RCPT, ''",
            "DATA, ''"
    })
    void temporaryFailure(String command, String answer) throws IOException {
        assertFailure(command, answer, MailServerUnavailableException.class);
    }

    @ParameterizedTest(name = "{0} answered with: {1}")
    @CsvSource({
            "MAIL, 550 5.7.1 sender refused",
            "DATA, 554 5.7.1 content refused"
    })
    void otherFailure(String command, String answer) throws IOException {
        assertFailure(command, answer, NotificationDeliveryException.class);
    }

    @Test
    void stoppedServer_isUnavailable() throws IOException {
        int freePort;
        try (ServerSocket socket = new ServerSocket(0)) {
            freePort = socket.getLocalPort();
        }

        assertThat(sendTo(freePort, ADDRESS)).isExactlyInstanceOf(MailServerUnavailableException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"nothing", "a@b@c", "hind@example.com\nBcc: other@example.com", "<>@example.com"})
    void invalidAddress_isRefusedBeforeTheServer(String address) {
        assertThat(sendTo(1, address)).isExactlyInstanceOf(InvalidRecipientException.class);
    }

    private static void assertFailure(String command, String answer, Class<? extends Exception> expected)
            throws IOException {
        try (ScriptedMailServer server = new ScriptedMailServer(command, answer)) {
            Throwable failure = sendTo(server.port(), ADDRESS);

            assertThat(failure).isExactlyInstanceOf(expected).hasNoCause();
            assertThat(failure.getMessage()).doesNotContain("hind");
        }
    }

    private static Throwable sendTo(int port, String address) {
        JavaMailSenderImpl mailSender = new JavaMailSenderImpl();
        mailSender.setHost("localhost");
        mailSender.setPort(port);
        mailSender.getJavaMailProperties().put("mail.smtp.timeout", "3000");
        EmailSender sender = new EmailSender(mailSender, "no-reply@trackflow.local");
        return catchThrowable(() -> sender.send(address, "subject", "text", "<p>html</p>"));
    }
}
