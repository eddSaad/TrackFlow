package com.TrackFlow.notification;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class NotificationApiTest {

    private static final String API = "/v1/api/notification";
    private static final String INVITATION = """
            {"recipient":"sara@example.com","firstName":"Sara"}""";

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private JavaMailSender mailSender;

    @Test
    void invitation_isInFrenchAndEnglish_withTheLink() throws Exception {
        send("SERVICE", "/invitation", INVITATION).andExpect(status().isNoContent());

        SimpleMailMessage mail = sentMail();
        assertThat(mail.getTo()).containsExactly("sara@example.com");
        assertThat(mail.getText()).contains("Bonjour Sara", "Hello Sara", "http://front.test/set-password");
    }

    @Test
    void passwordCode_isInFrenchAndEnglish() throws Exception {
        send("SERVICE", "/password-code", """
                {"recipient":"sara@example.com","code":"123456"}""").andExpect(status().isNoContent());

        assertThat(sentMail().getText()).contains("Votre code", "Your code", "123456");
    }

    @Test
    void otp_stillWorks() throws Exception {
        send("SERVICE", "/otp", """
                {"channel":"EMAIL","recipient":"sara@example.com","code":"123456"}""")
                .andExpect(status().isNoContent());

        assertThat(sentMail().getText()).contains("123456");
    }

    @Test
    void mailServerDown_returns503() throws Exception {
        doThrow(new MailSendException("down")).when(mailSender).send(any(SimpleMailMessage.class));

        send("SERVICE", "/invitation", INVITATION).andExpect(status().isServiceUnavailable());
    }

    @Test
    void onlyServices_canSendEmails() throws Exception {
        send("ADMIN", "/invitation", INVITATION).andExpect(status().isForbidden());

        verifyNoInteractions(mailSender);
    }

    private ResultActions send(String role, String path, String body) throws Exception {
        return mockMvc.perform(post(API + path)
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private SimpleMailMessage sentMail() {
        ArgumentCaptor<SimpleMailMessage> mail = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(mail.capture());
        return mail.getValue();
    }
}
