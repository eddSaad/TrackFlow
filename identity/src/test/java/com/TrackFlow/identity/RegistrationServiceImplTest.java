package com.TrackFlow.identity;

import com.TrackFlow.identity.dtos.request.CompleteRegistrationRequest;
import com.TrackFlow.identity.dtos.request.ResendCodeRequest;
import com.TrackFlow.identity.dtos.request.StartRegistrationRequest;
import com.TrackFlow.identity.dtos.request.VerifyCodeRequest;
import com.TrackFlow.identity.dtos.request.VerifyContactRequest;
import com.TrackFlow.identity.dtos.response.ContactOption;
import com.TrackFlow.identity.dtos.response.RegisterResponse;
import com.TrackFlow.identity.dtos.response.StartRegistrationResponse;
import com.TrackFlow.identity.entities.Customer;
import com.TrackFlow.identity.entities.RegistrationSession;
import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.entities.enums.ContactChannel;
import com.TrackFlow.identity.entities.enums.IdType;
import com.TrackFlow.identity.entities.enums.RegistrationStatus;
import com.TrackFlow.identity.entities.enums.Role;
import com.TrackFlow.identity.exceptions.exceptions.ContactVerificationFailedException;
import com.TrackFlow.identity.exceptions.exceptions.EmailAlreadyExistsException;
import com.TrackFlow.identity.exceptions.exceptions.EmailRequiredException;
import com.TrackFlow.identity.exceptions.exceptions.InvalidCodeException;
import com.TrackFlow.identity.exceptions.exceptions.InvalidRegistrationSessionException;
import com.TrackFlow.identity.repositories.CustomerRepository;
import com.TrackFlow.identity.repositories.RegistrationSessionRepository;
import com.TrackFlow.identity.repositories.UserRepository;
import com.TrackFlow.identity.clients.NotificationClient;
import com.TrackFlow.identity.services.impl.RegistrationServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.client.ResourceAccessException;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceImplTest {

    @Mock private CustomerRepository customerRepository;
    @Mock private RegistrationSessionRepository registrationSessionRepository;
    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private NotificationClient notificationClient;

    @InjectMocks private RegistrationServiceImpl service;

    private final UUID sessionId = UUID.randomUUID();

    // ----------------------------------------------------------------- helpers

    private Customer customer(String email, String phone) {
        Customer c = new Customer();
        c.setId(UUID.randomUUID());
        c.setIdType(IdType.CIN);
        c.setIdNumber("AB123456");
        c.setFirstName("Saad");
        c.setLastName("Ait");
        c.setEmail(email);
        c.setPhone(phone);
        return c;
    }

    private RegistrationSession session(Customer customer, RegistrationStatus status) {
        RegistrationSession s = new RegistrationSession();
        s.setId(sessionId);
        s.setCustomer(customer);
        s.setStatus(status);
        s.setExpiresAt(Instant.now().plusSeconds(600));
        return s;
    }

    private void givenSession(RegistrationSession s) {
        when(registrationSessionRepository.findById(sessionId)).thenReturn(Optional.of(s));
    }

    private CompleteRegistrationRequest completeRequest(String email) {
        return new CompleteRegistrationRequest(
                sessionId, "password123", LocalDate.of(2000, 1, 1), "Marrakech", email);
    }

    // ------------------------------------------------------------------- start

    @Test
    @DisplayName("start: creates a session and returns masked contact options")
    void start_customerFound() {
        Customer c = customer("saad@example.com", "0612345678");
        when(customerRepository.findByIdTypeAndIdNumber(IdType.CIN, "AB123456")).thenReturn(Optional.of(c));
        when(registrationSessionRepository.save(any(RegistrationSession.class))).thenAnswer(inv -> {
            RegistrationSession s = inv.getArgument(0);
            s.setId(sessionId);
            return s;
        });
        Instant before = Instant.now();

        StartRegistrationResponse response =
                service.startRegistration(new StartRegistrationRequest(IdType.CIN, "AB123456"));

        ArgumentCaptor<RegistrationSession> captor = ArgumentCaptor.forClass(RegistrationSession.class);
        verify(registrationSessionRepository).save(captor.capture());
        RegistrationSession saved = captor.getValue();

        assertThat(saved.getCustomer()).isSameAs(c);
        assertThat(saved.getStatus()).isEqualTo(RegistrationStatus.ID_MATCHED);
        assertThat(saved.getExpiresAt())
                .isBetween(before.plus(Duration.ofMinutes(15)), Instant.now().plus(Duration.ofMinutes(15)));

        assertThat(response.customerFound()).isTrue();
        assertThat(response.registrationId()).isEqualTo(sessionId);
        assertThat(response.contactOptions()).containsExactly(
                new ContactOption(ContactChannel.EMAIL, "s***@example.com"),
                new ContactOption(ContactChannel.PHONE, "********78"));
    }

    @Test
    @DisplayName("start: customer without email only offers the phone channel")
    void start_withoutEmail() {
        Customer c = customer(null, "0612345678");
        when(customerRepository.findByIdTypeAndIdNumber(IdType.CIN, "AB123456")).thenReturn(Optional.of(c));
        when(registrationSessionRepository.save(any(RegistrationSession.class))).thenAnswer(inv -> inv.getArgument(0));

        StartRegistrationResponse response =
                service.startRegistration(new StartRegistrationRequest(IdType.CIN, "AB123456"));

        assertThat(response.contactOptions()).containsExactly(
                new ContactOption(ContactChannel.PHONE, "********78"));
    }

    @Test
    @DisplayName("start: unknown customer returns the negative answer and creates no session")
    void start_unknownCustomer() {
        when(customerRepository.findByIdTypeAndIdNumber(IdType.CIN, "AB123456")).thenReturn(Optional.empty());

        StartRegistrationResponse response =
                service.startRegistration(new StartRegistrationRequest(IdType.CIN, "AB123456"));

        assertThat(response.customerFound()).isFalse();
        assertThat(response.registrationId()).isNull();
        assertThat(response.contactOptions()).isEmpty();
        verify(registrationSessionRepository, never()).save(any());
    }

    @Test
    @DisplayName("start: customer that already has an account gets the same negative answer")
    void start_customerAlreadyHasUser() {
        Customer c = customer("saad@example.com", "0612345678");
        c.setUser(new User());
        when(customerRepository.findByIdTypeAndIdNumber(IdType.CIN, "AB123456")).thenReturn(Optional.of(c));

        StartRegistrationResponse response =
                service.startRegistration(new StartRegistrationRequest(IdType.CIN, "AB123456"));

        assertThat(response.customerFound()).isFalse();
        verify(registrationSessionRepository, never()).save(any());
    }

    // ----------------------------------------------------------- verifyContact

    @Test
    @DisplayName("verifyContact: matching email moves to CONTACT_VERIFIED and sends a hashed 6-digit code")
    void verifyContact_email() {
        Customer c = customer("saad@example.com", "0612345678");
        RegistrationSession s = session(c, RegistrationStatus.ID_MATCHED);
        givenSession(s);
        when(passwordEncoder.encode(anyString())).thenReturn("HASH");
        Instant before = Instant.now();

        service.verifyContact(new VerifyContactRequest(sessionId, ContactChannel.EMAIL, "  SAAD@Example.com "));

        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(notificationClient).sendOtp(eq(ContactChannel.EMAIL), eq("saad@example.com"), code.capture());
        assertThat(code.getValue()).matches("\\d{6}");
        verify(passwordEncoder).encode(code.getValue());

        assertThat(s.getStatus()).isEqualTo(RegistrationStatus.CONTACT_VERIFIED);
        assertThat(s.getChannel()).isEqualTo(ContactChannel.EMAIL);
        assertThat(s.getCodeHash()).isEqualTo("HASH");
        assertThat(s.getCodeExpiresAt())
                .isBetween(before.plus(Duration.ofMinutes(5)), Instant.now().plus(Duration.ofMinutes(5)));
    }

    @Test
    @DisplayName("verifyContact: phone is compared without spaces and the stored number receives the code")
    void verifyContact_phone() {
        Customer c = customer("saad@example.com", "06 12 34 56 78");
        RegistrationSession s = session(c, RegistrationStatus.ID_MATCHED);
        givenSession(s);
        when(passwordEncoder.encode(anyString())).thenReturn("HASH");

        service.verifyContact(new VerifyContactRequest(sessionId, ContactChannel.PHONE, "0612345678"));

        verify(notificationClient).sendOtp(eq(ContactChannel.PHONE), eq("06 12 34 56 78"), anyString());
        assertThat(s.getStatus()).isEqualTo(RegistrationStatus.CONTACT_VERIFIED);
        assertThat(s.getChannel()).isEqualTo(ContactChannel.PHONE);
    }

    @Test
    @DisplayName("verifyContact: wrong value fails, sends nothing and keeps the status")
    void verifyContact_wrongValue() {
        Customer c = customer("saad@example.com", "0612345678");
        RegistrationSession s = session(c, RegistrationStatus.ID_MATCHED);
        givenSession(s);

        assertThatThrownBy(() ->
                service.verifyContact(new VerifyContactRequest(sessionId, ContactChannel.EMAIL, "other@example.com")))
                .isInstanceOf(ContactVerificationFailedException.class);

        verifyNoInteractions(notificationClient);
        assertThat(s.getStatus()).isEqualTo(RegistrationStatus.ID_MATCHED);
        assertThat(s.getCodeHash()).isNull();
    }

    @Test
    @DisplayName("verifyContact: email channel fails when the customer has no email")
    void verifyContact_customerWithoutEmail() {
        Customer c = customer(null, "0612345678");
        givenSession(session(c, RegistrationStatus.ID_MATCHED));

        assertThatThrownBy(() ->
                service.verifyContact(new VerifyContactRequest(sessionId, ContactChannel.EMAIL, "saad@example.com")))
                .isInstanceOf(ContactVerificationFailedException.class);

        verifyNoInteractions(notificationClient);
    }

    @Test
    @DisplayName("verifyContact: unknown session")
    void verifyContact_unknownSession() {
        when(registrationSessionRepository.findById(sessionId)).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                service.verifyContact(new VerifyContactRequest(sessionId, ContactChannel.EMAIL, "saad@example.com")))
                .isInstanceOf(InvalidRegistrationSessionException.class);
    }

    @Test
    @DisplayName("verifyContact: expired session")
    void verifyContact_expiredSession() {
        RegistrationSession s = session(customer("saad@example.com", "0612345678"), RegistrationStatus.ID_MATCHED);
        s.setExpiresAt(Instant.now().minusSeconds(1));
        givenSession(s);

        assertThatThrownBy(() ->
                service.verifyContact(new VerifyContactRequest(sessionId, ContactChannel.EMAIL, "saad@example.com")))
                .isInstanceOf(InvalidRegistrationSessionException.class);

        verifyNoInteractions(notificationClient);
    }

    @Test
    @DisplayName("verifyContact: session in the wrong status")
    void verifyContact_wrongStatus() {
        givenSession(session(customer("saad@example.com", "0612345678"), RegistrationStatus.CONTACT_VERIFIED));

        assertThatThrownBy(() ->
                service.verifyContact(new VerifyContactRequest(sessionId, ContactChannel.EMAIL, "saad@example.com")))
                .isInstanceOf(InvalidRegistrationSessionException.class);

        verifyNoInteractions(notificationClient);
    }

    @Test
    @DisplayName("verifyContact: a notification failure propagates so the transaction rolls back")
    void verifyContact_notificationFailure() {
        givenSession(session(customer("saad@example.com", "0612345678"), RegistrationStatus.ID_MATCHED));
        when(passwordEncoder.encode(anyString())).thenReturn("HASH");
        doThrow(new ResourceAccessException("timeout"))
                .when(notificationClient).sendOtp(any(), any(), any());

        assertThatThrownBy(() ->
                service.verifyContact(new VerifyContactRequest(sessionId, ContactChannel.EMAIL, "saad@example.com")))
                .isInstanceOf(ResourceAccessException.class);
    }

    // --------------------------------------------------------------- verifyCode

    private RegistrationSession sessionWithCode(RegistrationStatus status) {
        RegistrationSession s = session(customer("saad@example.com", "0612345678"), status);
        s.setChannel(ContactChannel.EMAIL);
        s.setCodeHash("HASH");
        s.setCodeExpiresAt(Instant.now().plus(Duration.ofMinutes(5)));
        return s;
    }

    @Test
    @DisplayName("verifyCode: correct code moves to CODE_VERIFIED and clears the code")
    void verifyCode_correct() {
        RegistrationSession s = sessionWithCode(RegistrationStatus.CONTACT_VERIFIED);
        givenSession(s);
        when(passwordEncoder.matches("123456", "HASH")).thenReturn(true);

        service.verifyCode(new VerifyCodeRequest(sessionId, "123456"));

        assertThat(s.getStatus()).isEqualTo(RegistrationStatus.CODE_VERIFIED);
        assertThat(s.getCodeHash()).isNull();
        assertThat(s.getCodeExpiresAt()).isNull();
    }

    @Test
    @DisplayName("verifyCode: wrong code fails and keeps the session unchanged")
    void verifyCode_wrongCode() {
        RegistrationSession s = sessionWithCode(RegistrationStatus.CONTACT_VERIFIED);
        givenSession(s);
        when(passwordEncoder.matches("000000", "HASH")).thenReturn(false);

        assertThatThrownBy(() -> service.verifyCode(new VerifyCodeRequest(sessionId, "000000")))
                .isInstanceOf(InvalidCodeException.class);

        assertThat(s.getStatus()).isEqualTo(RegistrationStatus.CONTACT_VERIFIED);
        assertThat(s.getCodeHash()).isEqualTo("HASH");
    }

    @Test
    @DisplayName("verifyCode: expired code fails without comparing")
    void verifyCode_expiredCode() {
        RegistrationSession s = sessionWithCode(RegistrationStatus.CONTACT_VERIFIED);
        s.setCodeExpiresAt(Instant.now().minusSeconds(1));
        givenSession(s);

        assertThatThrownBy(() -> service.verifyCode(new VerifyCodeRequest(sessionId, "123456")))
                .isInstanceOf(InvalidCodeException.class);

        verify(passwordEncoder, never()).matches(any(), any());
        assertThat(s.getStatus()).isEqualTo(RegistrationStatus.CONTACT_VERIFIED);
    }

    @Test
    @DisplayName("verifyCode: no code issued fails")
    void verifyCode_noCode() {
        RegistrationSession s = sessionWithCode(RegistrationStatus.CONTACT_VERIFIED);
        s.setCodeHash(null);
        s.setCodeExpiresAt(null);
        givenSession(s);

        assertThatThrownBy(() -> service.verifyCode(new VerifyCodeRequest(sessionId, "123456")))
                .isInstanceOf(InvalidCodeException.class);

        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    @DisplayName("verifyCode: session in the wrong status")
    void verifyCode_wrongStatus() {
        givenSession(sessionWithCode(RegistrationStatus.ID_MATCHED));

        assertThatThrownBy(() -> service.verifyCode(new VerifyCodeRequest(sessionId, "123456")))
                .isInstanceOf(InvalidRegistrationSessionException.class);
    }

    @Test
    @DisplayName("verifyCode: a validated code cannot be replayed")
    void verifyCode_replayRejected() {
        givenSession(sessionWithCode(RegistrationStatus.CODE_VERIFIED));

        assertThatThrownBy(() -> service.verifyCode(new VerifyCodeRequest(sessionId, "123456")))
                .isInstanceOf(InvalidRegistrationSessionException.class);
    }

    // --------------------------------------------------------------- resendCode

    @Test
    @DisplayName("resendCode: replaces the code and sends it to the chosen channel")
    void resendCode_success() {
        RegistrationSession s = sessionWithCode(RegistrationStatus.CONTACT_VERIFIED);
        givenSession(s);
        when(passwordEncoder.encode(anyString())).thenReturn("NEW");
        Instant before = Instant.now();

        service.resendCode(new ResendCodeRequest(sessionId));

        ArgumentCaptor<String> code = ArgumentCaptor.forClass(String.class);
        verify(notificationClient).sendOtp(eq(ContactChannel.EMAIL), eq("saad@example.com"), code.capture());
        assertThat(code.getValue()).matches("\\d{6}");
        assertThat(s.getCodeHash()).isEqualTo("NEW");
        assertThat(s.getCodeExpiresAt())
                .isBetween(before.plus(Duration.ofMinutes(5)), Instant.now().plus(Duration.ofMinutes(5)));
    }

    @Test
    @DisplayName("resendCode: refused before the contact step")
    void resendCode_wrongStatus() {
        givenSession(sessionWithCode(RegistrationStatus.ID_MATCHED));

        assertThatThrownBy(() -> service.resendCode(new ResendCodeRequest(sessionId)))
                .isInstanceOf(InvalidRegistrationSessionException.class);

        verifyNoInteractions(notificationClient);
    }

    @Test
    @DisplayName("resendCode: a notification failure propagates")
    void resendCode_notificationFailure() {
        givenSession(sessionWithCode(RegistrationStatus.CONTACT_VERIFIED));
        when(passwordEncoder.encode(anyString())).thenReturn("NEW");
        doThrow(new ResourceAccessException("timeout"))
                .when(notificationClient).sendOtp(any(), any(), any());

        assertThatThrownBy(() -> service.resendCode(new ResendCodeRequest(sessionId)))
                .isInstanceOf(ResourceAccessException.class);
    }

    // ------------------------------------------------------ completeRegistration

    @Test
    @DisplayName("complete: uses the customer's data and ignores the email sent by the front")
    void complete_customerHasEmail() {
        Customer c = customer("saad@example.com", "0612345678");
        RegistrationSession s = session(c, RegistrationStatus.CODE_VERIFIED);
        givenSession(s);
        UUID userId = UUID.randomUUID();
        when(userRepository.existsByEmail("saad@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("ENCODED");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(userId);
            return u;
        });

        RegisterResponse response = service.completeRegistration(completeRequest("other@example.com"));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getEmail()).isEqualTo("saad@example.com");
        assertThat(saved.getFirstName()).isEqualTo("Saad");
        assertThat(saved.getLastName()).isEqualTo("Ait");
        assertThat(saved.getIdType()).isEqualTo(IdType.CIN);
        assertThat(saved.getIdNumber()).isEqualTo("AB123456");
        assertThat(saved.getPhoneNumber()).isEqualTo("0612345678");
        assertThat(saved.getPassword()).isEqualTo("ENCODED");
        assertThat(saved.getBirthday()).isEqualTo(LocalDate.of(2000, 1, 1));
        assertThat(saved.getAddress()).isEqualTo("Marrakech");
        assertThat(saved.getRole()).isEqualTo(Role.CUSTOMER);

        verify(userRepository, never()).existsByEmail("other@example.com");
        assertThat(c.getUser()).isSameAs(saved);
        assertThat(saved.getCustomer()).isSameAs(c);
        verify(registrationSessionRepository).delete(s);

        assertThat(response.id()).isEqualTo(userId);
        assertThat(response.email()).isEqualTo("saad@example.com");
        assertThat(response.firstName()).isEqualTo("Saad");
        assertThat(response.lastName()).isEqualTo("Ait");
        assertThat(response.role()).isEqualTo(Role.CUSTOMER);
    }

    @Test
    @DisplayName("complete: customer without email takes the email from the request")
    void complete_customerWithoutEmail() {
        Customer c = customer(null, "0612345678");
        givenSession(session(c, RegistrationStatus.CODE_VERIFIED));
        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("ENCODED");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        RegisterResponse response = service.completeRegistration(completeRequest("new@example.com"));

        assertThat(response.email()).isEqualTo("new@example.com");
    }

    @Test
    @DisplayName("complete: customer without email and no email in the request")
    void complete_emailRequired() {
        givenSession(session(customer(null, "0612345678"), RegistrationStatus.CODE_VERIFIED));

        assertThatThrownBy(() -> service.completeRegistration(completeRequest(null)))
                .isInstanceOf(EmailRequiredException.class);

        verify(userRepository, never()).save(any());
        verify(registrationSessionRepository, never()).delete(any());
    }

    @Test
    @DisplayName("complete: blank email is treated as missing")
    void complete_blankEmail() {
        givenSession(session(customer(null, "0612345678"), RegistrationStatus.CODE_VERIFIED));

        assertThatThrownBy(() -> service.completeRegistration(completeRequest("   ")))
                .isInstanceOf(EmailRequiredException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("complete: email already used by another account")
    void complete_emailExists() {
        givenSession(session(customer("saad@example.com", "0612345678"), RegistrationStatus.CODE_VERIFIED));
        when(userRepository.existsByEmail("saad@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.completeRegistration(completeRequest(null)))
                .isInstanceOf(EmailAlreadyExistsException.class);

        verify(userRepository, never()).save(any());
        verify(registrationSessionRepository, never()).delete(any());
    }

    @Test
    @DisplayName("complete: customer that got an account in the meantime")
    void complete_customerAlreadyHasUser() {
        Customer c = customer("saad@example.com", "0612345678");
        c.setUser(new User());
        givenSession(session(c, RegistrationStatus.CODE_VERIFIED));

        assertThatThrownBy(() -> service.completeRegistration(completeRequest(null)))
                .isInstanceOf(InvalidRegistrationSessionException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("complete: refused before the code is verified")
    void complete_wrongStatus() {
        givenSession(session(customer("saad@example.com", "0612345678"), RegistrationStatus.CONTACT_VERIFIED));

        assertThatThrownBy(() -> service.completeRegistration(completeRequest(null)))
                .isInstanceOf(InvalidRegistrationSessionException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("complete: expired session")
    void complete_expiredSession() {
        RegistrationSession s = session(customer("saad@example.com", "0612345678"), RegistrationStatus.CODE_VERIFIED);
        s.setExpiresAt(Instant.now().minusSeconds(1));
        givenSession(s);

        assertThatThrownBy(() -> service.completeRegistration(completeRequest(null)))
                .isInstanceOf(InvalidRegistrationSessionException.class);

        verify(userRepository, never()).save(any());
    }
}