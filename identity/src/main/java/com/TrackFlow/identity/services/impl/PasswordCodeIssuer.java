package com.TrackFlow.identity.services.impl;

import com.TrackFlow.identity.entities.PasswordCode;
import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.repositories.PasswordCodeRepository;
import com.TrackFlow.identity.repositories.UserRepository;
import com.TrackFlow.identity.utils.CodeGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Creates a password code in its own transaction: the email leaves only after the commit. */
@Slf4j
@Component
@RequiredArgsConstructor
public class PasswordCodeIssuer {

    private static final Duration CODE_TTL = Duration.ofMinutes(5);
    private static final Duration DELAY_BETWEEN_CODES = Duration.ofSeconds(60);
    private static final int MAX_CODES_PER_HOUR = 5;

    private final UserRepository userRepository;
    private final PasswordCodeRepository passwordCodeRepository;
    private final PasswordEncoder passwordEncoder;
    private final CodeGenerator codeGenerator;
    private final Clock clock;

    /** Empty when nothing must be sent: unknown or disabled account, or too many codes. */
    @Transactional
    public Optional<IssuedCode> issue(String email) {
        Optional<User> user = userRepository.findWithLockByEmail(email).filter(User::isEnabled);
        if (user.isEmpty()) {
            log.warn("Password code refused: unknown or disabled account");
            return Optional.empty();
        }
        return user.filter(this::isAllowed).map(this::createCode);
    }

    private boolean isAllowed(User user) {
        Instant now = clock.instant();
        boolean tooSoon = passwordCodeRepository.findFirstByUserIdOrderByCreatedAtDesc(user.getId())
                .filter(last -> last.getCreatedAt().plus(DELAY_BETWEEN_CODES).isAfter(now))
                .isPresent();
        boolean tooMany = passwordCodeRepository.countByUserIdAndCreatedAtAfter(
                user.getId(), now.minus(Duration.ofHours(1))) >= MAX_CODES_PER_HOUR;
        if (tooSoon || tooMany) {
            log.warn("Password code refused: too many requests for user {}", user.getId());
            return false;
        }
        return true;
    }

    private IssuedCode createCode(User user) {
        Instant now = clock.instant();
        String code = codeGenerator.generate();
        passwordCodeRepository.save(
                new PasswordCode(user, passwordEncoder.encode(code), now, now.plus(CODE_TTL)));
        return new IssuedCode(user.getId(), user.getEmail(), code);
    }

    public record IssuedCode(UUID userId, String recipient, String code) {

        @Override
        public String toString() {
            return "IssuedCode[userId=" + userId + "]";
        }
    }
}
