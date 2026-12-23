package com.TrackFlow.identity.services.impl;

import com.TrackFlow.identity.utils.CodeGenerator;
import com.TrackFlow.identity.utils.Emails;
import com.TrackFlow.identity.dtos.clients.noification.ContactChannel;
import com.TrackFlow.identity.dtos.clients.noification.SendOtpRequest;
import com.TrackFlow.identity.dtos.request.*;
import com.TrackFlow.identity.dtos.response.ContactOption;
import com.TrackFlow.identity.dtos.response.RegisterResponse;
import com.TrackFlow.identity.dtos.response.StartRegistrationResponse;
import com.TrackFlow.identity.entities.Customer;
import com.TrackFlow.identity.entities.RegistrationSession;
import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.entities.enums.RegistrationStatus;
import com.TrackFlow.identity.entities.enums.Role;
import com.TrackFlow.identity.exceptions.exceptions.*;
import com.TrackFlow.identity.repositories.CustomerRepository;
import com.TrackFlow.identity.repositories.RegistrationSessionRepository;
import com.TrackFlow.identity.repositories.UserRepository;
import com.TrackFlow.identity.services.RegistrationService;
import com.TrackFlow.identity.services.sender.OtpSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RegistrationServiceImpl implements RegistrationService {

    private static final Duration SESSION_TTL = Duration.ofMinutes(15);
    private static final Duration CODE_TTL = Duration.ofMinutes(5);
    private static final Duration DELAY_BETWEEN_CODES = Duration.ofSeconds(60);
    private static final int MAX_CODES_PER_SESSION = 3;
    private static final int MAX_WRONG_VALUES = 5;
    private static final int MAX_SESSIONS_PER_HOUR = 5;

    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final RegistrationSessionRepository registrationSessionRepository;
    private final CodeGenerator codeGenerator;
    private final PasswordEncoder passwordEncoder;
    private final OtpSender otpSender;
    private final Clock clock;


    @Override
    @Transactional
    public StartRegistrationResponse startRegistration(StartRegistrationRequest request) {

        Optional<Customer> found = customerRepository
                .findWithLockByIdTypeAndIdNumber(request.idType(), request.idNumber())
                .filter(c -> c.getUser() == null);
        if (found.isEmpty()) {
            return StartRegistrationResponse.notFound();
        }

        Customer customer = found.get();
        String maskedEmail = maskEmail(customer.getEmail());
        if (maskedEmail == null) {
            return StartRegistrationResponse.withoutEmail();
        }

        Instant now = clock.instant();
        if (registrationSessionRepository.countByCustomerIdAndCreatedAtAfter(
                customer.getId(), now.minus(Duration.ofHours(1))) >= MAX_SESSIONS_PER_HOUR) {
            throw new TooManyRequestsException("Too many registration sessions, try again later");
        }

        RegistrationSession session = new RegistrationSession();
        session.setCustomer(customer);
        session.setStatus(RegistrationStatus.ID_MATCHED);
        session.setCreatedAt(now);
        session.setExpiresAt(now.plus(SESSION_TTL));
        RegistrationSession saved = registrationSessionRepository.save(session);
        log.info("Registration session started: {}", saved.getId());

        return new StartRegistrationResponse(true, saved.getId(),
                List.of(new ContactOption(ContactChannel.EMAIL, maskedEmail)));
    }

    @Override
    @Transactional(noRollbackFor = ContactVerificationFailedException.class)
    public void verifyContact(VerifyContactRequest request) {
        RegistrationSession session = getActiveSession(request.registrationId(), RegistrationStatus.ID_MATCHED);
        Customer customer = session.getCustomer();

        boolean matches = request.channel() == ContactChannel.EMAIL
                && Objects.equals(Emails.normalize(customer.getEmail()), Emails.normalize(request.value()));
        if (!matches) {
            session.setWrongContacts(session.getWrongContacts() + 1);
            throw new ContactVerificationFailedException();
        }

        session.setChannel(request.channel());
        session.setStatus(RegistrationStatus.CONTACT_VERIFIED);
        issueCode(session);
    }

    @Override
    @Transactional(noRollbackFor = InvalidCodeException.class)
    public void verifyCode(VerifyCodeRequest request) {
        RegistrationSession session = getActiveSession(request.registrationId(), RegistrationStatus.CONTACT_VERIFIED);

        if (session.getCodeHash() == null
                || session.getCodeExpiresAt().isBefore(clock.instant())
                || !passwordEncoder.matches(request.code(), session.getCodeHash())) {
            session.setWrongCodes(session.getWrongCodes() + 1);
            throw new InvalidCodeException();
        }

        session.setCodeHash(null);
        session.setCodeExpiresAt(null);
        session.setStatus(RegistrationStatus.CODE_VERIFIED);
    }

    @Override
    @Transactional
    public void resendCode(ResendCodeRequest request) {
        RegistrationSession session = getActiveSession(request.registrationId(), RegistrationStatus.CONTACT_VERIFIED);
        if (session.getCodesSent() >= MAX_CODES_PER_SESSION
                || session.getLastCodeSentAt().plus(DELAY_BETWEEN_CODES).isAfter(clock.instant())) {
            throw new TooManyRequestsException("Too many codes requested, try again later");
        }
        issueCode(session);
    }


    @Override
    @Transactional
    public RegisterResponse completeRegistration(CompleteRegistrationRequest request) {
        RegistrationSession session = getActiveSession(request.registrationId(), RegistrationStatus.CODE_VERIFIED);
        Customer customer = session.getCustomer();

        if (customer.getUser() != null) {
            throw new InvalidRegistrationSessionException();
        }

        String email = Emails.normalize(customer.getEmail());
        if (email == null) {
            throw new EmailRequiredException();
        }
        if (!email.equals(request.email())) {
            throw new EmailMismatchException();
        }
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException("Email already exists");
        }

        User user = new User();
        user.setFirstName(customer.getFirstName());
        user.setLastName(customer.getLastName());
        user.setIdType(customer.getIdType());
        user.setIdNumber(customer.getIdNumber());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setPhoneNumber(normalizePhone(customer.getPhone()));
        user.setBirthday(request.birthday());
        user.setAddress(request.address());
        user.setRole(Role.CUSTOMER);
        User savedUser = userRepository.save(user);

        customer.setUser(savedUser);
        savedUser.setCustomer(customer);

        registrationSessionRepository.delete(session);
        log.info("Customer account created: {}", savedUser.getId());

        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getFirstName(),
                savedUser.getLastName(),
                savedUser.getEmail(),
                savedUser.getRole()
        );
    }

    private RegistrationSession getActiveSession(UUID registrationId, RegistrationStatus expected) {
        RegistrationSession session = registrationSessionRepository.findWithLockById(registrationId)
                .orElseThrow(InvalidRegistrationSessionException::new);

        if (session.getExpiresAt().isBefore(clock.instant())
                || session.getStatus() != expected
                || session.getWrongContacts() >= MAX_WRONG_VALUES
                || session.getWrongCodes() >= MAX_WRONG_VALUES) {
            throw new InvalidRegistrationSessionException();
        }
        return session;
    }

    private String normalizePhone(String phone) {
        return phone.replaceAll("[\\s\\-.]", "");
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return null;
        }
        int at = email.indexOf('@');
        return email.charAt(0) + "***" + email.substring(at);
    }

    private void issueCode(RegistrationSession session) {
        Instant now = clock.instant();
        String code = codeGenerator.generate();
        session.setCodeHash(passwordEncoder.encode(code));
        session.setCodeExpiresAt(now.plus(CODE_TTL));
        session.setLastCodeSentAt(now);
        session.setCodesSent(session.getCodesSent() + 1);

        otpSender.send(new SendOtpRequest(ContactChannel.EMAIL, session.getCustomer().getEmail(), code));
        log.info("Registration code sent for session {}", session.getId());
    }
}
