package com.TrackFlow.notification.services;

import com.TrackFlow.notification.dtos.request.SendInvitationRequest;
import com.TrackFlow.notification.dtos.request.SendPasswordCodeRequest;
import com.TrackFlow.notification.senders.EmailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AccountNotificationServiceImpl implements AccountNotificationService {

    private static final String INVITATION_SUBJECT = "TrackFlow : activez votre compte / activate your account";
    private static final String INVITATION_TEXT = """
            Bonjour %1$s,

            Un compte TrackFlow a été créé pour vous.
            Ouvrez ce lien pour choisir votre mot de passe : %2$s
            Un code vous sera envoyé à cette adresse email.

            ----------

            Hello %1$s,

            A TrackFlow account was created for you.
            Open this link to choose your password: %2$s
            A code will be sent to this email address.
            """;

    private static final String PASSWORD_CODE_SUBJECT = "TrackFlow : votre code de mot de passe / your password code";
    private static final String PASSWORD_CODE_TEXT = """
            Bonjour,

            Votre code pour choisir un mot de passe TrackFlow : %1$s
            Il est valable 5 minutes. Ne le partagez avec personne.
            Si vous n'avez rien demandé, ignorez cet email.

            ----------

            Hello,

            Your code to choose a TrackFlow password: %1$s
            It is valid for 5 minutes. Do not share it with anyone.
            If you did not ask for it, ignore this email.
            """;

    private final EmailSender emailSender;
    private final String setPasswordUrl;

    public AccountNotificationServiceImpl(EmailSender emailSender, @Value("${front.url}") String frontUrl) {
        this.emailSender = emailSender;
        this.setPasswordUrl = frontUrl + "/set-password";
    }

    @Override
    public void sendInvitation(SendInvitationRequest request) {
        emailSender.send(request.recipient(), INVITATION_SUBJECT,
                INVITATION_TEXT.formatted(request.firstName(), setPasswordUrl));
    }

    @Override
    public void sendPasswordCode(SendPasswordCodeRequest request) {
        emailSender.send(request.recipient(), PASSWORD_CODE_SUBJECT, PASSWORD_CODE_TEXT.formatted(request.code()));
    }
}
