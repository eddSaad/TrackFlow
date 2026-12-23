package com.TrackFlow.identity.services.sender;

import com.TrackFlow.identity.dtos.clients.noification.SendInvitationRequest;
import com.TrackFlow.identity.dtos.clients.noification.SendPasswordCodeRequest;
import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.feign.NotificationClient;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountMailSender {

    private final NotificationClient notificationClient;

    @Retryable(includes = FeignException.class, maxRetries = 2, delay = 2000)
    public void sendPasswordCode(String recipient, String code) {
        notificationClient.sendPasswordCode(new SendPasswordCodeRequest(recipient, code));
    }

    public void sendInvitation(User user) {
        notificationClient.sendInvitation(new SendInvitationRequest(user.getEmail(), user.getFirstName()));
        log.info("Invitation sent to user {}", user.getId());
    }

    /** A failure is only logged: the account stays saved and an admin can send the invitation again. */
    @Async
    public void sendInvitationInBackground(User user) {
        try {
            sendInvitation(user);
        } catch (FeignException e) {
            log.warn("Invitation not sent to user {}: status {}", user.getId(), e.status());
        }
    }
}
