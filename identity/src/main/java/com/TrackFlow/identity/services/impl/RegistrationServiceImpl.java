package com.TrackFlow.identity.services.impl;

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

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RegistrationServiceImpl implements RegistrationService {

    private static final Duration SESSION_TTL = Duration.ofMinutes(15);
    private static final Duration CODE_TTL = Duration.ofMinutes(5);

    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final RegistrationSessionRepository registrationSessionRepository;
    private final SecureRandom secureRandom = new SecureRandom();
    private final PasswordEncoder passwordEncoder;
    private final OtpSender otpSender;


    @Override
    @Transactional
    public StartRegistrationResponse startRegistration(StartRegistrationRequest request) {

        Optional<Customer> customer = customerRepository
                .findByIdTypeAndIdNumber(request.idType(), request.idNumber())
                .filter(c -> c.getUser() == null);

        if (customer.isEmpty()) {
            return StartRegistrationResponse.notFound();
        }

        RegistrationSession session = new RegistrationSession();
        session.setCustomer(customer.get());
        session.setStatus(RegistrationStatus.ID_MATCHED);
        session.setExpiresAt(Instant.now().plus(SESSION_TTL));
        RegistrationSession saved = registrationSessionRepository.save(session);

        log.info("Registration session started: {}", saved.getId());

        List<ContactOption> options = new ArrayList<>();
        String maskedEmail = maskEmail(customer.get().getEmail());
        if (maskedEmail != null) {
            options.add(new ContactOption(ContactChannel.EMAIL, maskedEmail));
        }
        String maskedPhone = maskPhone(customer.get().getPhone());
        if (maskedPhone != null) {
            options.add(new ContactOption(ContactChannel.PHONE, maskedPhone));
        }

        return new StartRegistrationResponse(true, saved.getId(), options);
    }

    @Override
    @Transactional
    public void verifyContact(VerifyContactRequest request) {
        RegistrationSession session = getActiveSession(request.registrationId(), RegistrationStatus.ID_MATCHED);
        Customer customer = session.getCustomer();

        boolean matches = switch (request.channel()) {
            case EMAIL -> customer.getEmail() != null
                    && customer.getEmail().trim().equalsIgnoreCase(request.value().trim());
            case PHONE -> customer.getPhone() != null
                    && normalizePhone(customer.getPhone()).equals(normalizePhone(request.value()));
        };

        if (!matches) {
            throw new ContactVerificationFailedException();
        }
        log.info("call issue Code method");
        session.setChannel(request.channel());
        session.setStatus(RegistrationStatus.CONTACT_VERIFIED);
        issueCode(session);
    }

    @Override
    @Transactional
    public void verifyCode(VerifyCodeRequest request) {
        RegistrationSession session = getActiveSession(request.registrationId(), RegistrationStatus.CONTACT_VERIFIED);

        if (session.getCodeHash() == null
                || session.getCodeExpiresAt().isBefore(Instant.now())
                || !passwordEncoder.matches(request.code(), session.getCodeHash())) {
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

        String email = customer.getEmail();
        if (email == null || email.isBlank()) {
            throw new EmailRequiredException();
        }
        if (request.email() == null || !email.trim().equalsIgnoreCase(request.email().trim())) {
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
        user.setPhoneNumber(customer.getPhone());
        user.setBirthday(request.birthday());
        user.setAddress(request.address());
        user.setRole(Role.CUSTOMER);
        User savedUser = userRepository.save(user);

        customer.setUser(savedUser);
        savedUser.setCustomer(customer);

        registrationSessionRepository.delete(session);

        return new RegisterResponse(
                savedUser.getId(),
                savedUser.getFirstName(),
                savedUser.getLastName(),
                savedUser.getEmail(),
                savedUser.getRole()
        );
    }

    private RegistrationSession getActiveSession(UUID registrationId, RegistrationStatus expected) {
        RegistrationSession session = registrationSessionRepository.findById(registrationId)
                .orElseThrow(InvalidRegistrationSessionException::new);

        if (session.getExpiresAt().isBefore(Instant.now()) || session.getStatus() != expected) {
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

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 4) {
            return null;
        }
        return "*".repeat(phone.length() - 2) + phone.substring(phone.length() - 2);
    }

    private String generateCode() {
        return String.format("%06d", secureRandom.nextInt(1_000_000));
    }

    private void issueCode(RegistrationSession session) {
        log.info("send request to notification service to send code");
        String code = generateCode();
        session.setCodeHash(passwordEncoder.encode(code));
        session.setCodeExpiresAt(Instant.now().plus(CODE_TTL));

        Customer customer = session.getCustomer();
        String recipient = session.getChannel() == ContactChannel.EMAIL
                ? customer.getEmail()
                : customer.getPhone();

        otpSender.send(new SendOtpRequest(session.getChannel(), recipient, code));
    }
}