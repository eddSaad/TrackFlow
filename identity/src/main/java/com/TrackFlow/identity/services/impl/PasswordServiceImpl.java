package com.TrackFlow.identity.services.impl;

import com.TrackFlow.identity.dtos.request.ResetPasswordRequest;
import com.TrackFlow.identity.exceptions.exceptions.InvalidCodeException;
import com.TrackFlow.identity.services.PasswordService;
import com.TrackFlow.identity.services.sender.AccountMailSender;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.locks.LockSupport;

@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordServiceImpl implements PasswordService {

    /** Longer than any check, so that the duration of a refusal does not reveal whether the account exists. */
    private static final Duration REFUSAL_DURATION = Duration.ofMillis(500);

    private final PasswordCodeIssuer passwordCodeIssuer;
    private final PasswordResetter passwordResetter;
    private final AccountMailSender accountMailSender;

    @Override
    @Async
    public void requestCode(String email) {
        passwordCodeIssuer.issue(email).ifPresent(this::send);
    }

    private void send(PasswordCodeIssuer.IssuedCode issued) {
        try {
            accountMailSender.sendPasswordCode(issued.recipient(), issued.code());
            log.info("Password code sent to user {}", issued.userId());
        } catch (FeignException e) {
            log.warn("Password code not sent to user {}: status {}", issued.userId(), e.status());
        }
    }

    // Not transactional: no lock is held in the database during the wait
    @Override
    public void resetPassword(ResetPasswordRequest request) {
        long end = System.nanoTime() + REFUSAL_DURATION.toNanos();
        try {
            passwordResetter.reset(request);
        } catch (InvalidCodeException e) {
            waitUntil(end);
            throw e;
        }
    }

    private void waitUntil(long end) {
        long left = end - System.nanoTime();
        while (left > 0 && !Thread.currentThread().isInterrupted()) {
            LockSupport.parkNanos(left);
            left = end - System.nanoTime();
        }
    }
}
