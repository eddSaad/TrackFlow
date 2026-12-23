package com.TrackFlow.identity.services.impl;

import com.TrackFlow.identity.dtos.request.ResetPasswordRequest;
import com.TrackFlow.identity.entities.PasswordCode;
import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.exceptions.exceptions.InvalidCodeException;
import com.TrackFlow.identity.repositories.PasswordCodeRepository;
import com.TrackFlow.identity.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

/** Checks a password code and sets the password, in one transaction. */
@Slf4j
@Component
@RequiredArgsConstructor
public class PasswordResetter {

    private final UserRepository userRepository;
    private final PasswordCodeRepository passwordCodeRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    // The wrong tries must stay counted although the request ends with an exception
    @Transactional(noRollbackFor = InvalidCodeException.class)
    public void reset(ResetPasswordRequest request) {
        User user = userRepository.findWithLockByEmail(request.email())
                .filter(User::isEnabled)
                .orElseThrow(InvalidCodeException::new);
        PasswordCode code = passwordCodeRepository.findFirstByUserIdOrderByCreatedAtDesc(user.getId())
                .filter(last -> last.isUsable(clock.instant()))
                .orElseThrow(InvalidCodeException::new);
        if (!passwordEncoder.matches(request.code(), code.getCodeHash())) {
            code.addWrongTry();
            throw new InvalidCodeException();
        }

        code.markUsed();
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.setActivated(true);
        log.info("Password changed by user {}", user.getId());
    }
}
