package com.TrackFlow.identity;

import com.TrackFlow.identity.dtos.request.LoginRequest;
import com.TrackFlow.identity.dtos.request.RegisterRequest;
import com.TrackFlow.identity.dtos.response.LoginResponse;
import com.TrackFlow.identity.dtos.response.RegisterResponse;
import com.TrackFlow.identity.entities.Customer;
import com.TrackFlow.identity.entities.CustomUserDetails;
import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.entities.enums.IdType;
import com.TrackFlow.identity.entities.enums.Role;
import com.TrackFlow.identity.exceptions.exceptions.CinAlreadyExistsException;
import com.TrackFlow.identity.exceptions.exceptions.EmailAlreadyExistsException;
import com.TrackFlow.identity.repositories.CustomerRepository;
import com.TrackFlow.identity.repositories.UserRepository;
import com.TrackFlow.identity.services.JwtService;
import com.TrackFlow.identity.services.impl.AuthServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock private UserRepository userRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthenticationManager authenticationManager;
    @Mock private JwtService jwtService;

    @InjectMocks private AuthServiceImpl authService;

    private RegisterRequest registerRequest() {
        return new RegisterRequest(
                "Saad", "Ait", IdType.CIN, "AB123456", "saad@example.com", "password123",
                "+212600000000", LocalDate.of(2000, 1, 1), "Marrakech"
        );
    }

    // ---------------------------------------------------------------- register

    @Test
    @DisplayName("register: persists user with encoded password and CUSTOMER role")
    void register_success() {
        RegisterRequest request = registerRequest();
        UUID id = UUID.randomUUID();

        when(userRepository.existsByEmail(request.email())).thenReturn(false);
        when(userRepository.existsByIdTypeAndIdNumber(request.idType(), request.idNumber())).thenReturn(false);
        when(passwordEncoder.encode(request.password())).thenReturn("ENCODED");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(id);
            return u;
        });
        when(customerRepository.findByIdTypeAndIdNumber(request.idType(), request.idNumber()))
                .thenReturn(Optional.empty());

        RegisterResponse response = authService.register(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getPassword()).isEqualTo("ENCODED").isNotEqualTo(request.password());
        assertThat(saved.getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(saved.getFirstName()).isEqualTo(request.firstName());
        assertThat(saved.getLastName()).isEqualTo(request.lastName());
        assertThat(saved.getIdType()).isEqualTo(request.idType());
        assertThat(saved.getIdNumber()).isEqualTo(request.idNumber());
        assertThat(saved.getEmail()).isEqualTo(request.email());
        assertThat(saved.getPhoneNumber()).isEqualTo(request.phoneNumber());
        assertThat(saved.getBirthday()).isEqualTo(request.birthday());
        assertThat(saved.getAddress()).isEqualTo(request.address());

        assertThat(response.id()).isEqualTo(id);
        assertThat(response.email()).isEqualTo(request.email());
        assertThat(response.firstName()).isEqualTo(request.firstName());
        assertThat(response.lastName()).isEqualTo(request.lastName());
        assertThat(response.role()).isEqualTo(Role.CUSTOMER);
    }

    @Test
    @DisplayName("register: creates and links a new Customer when none exists for the ID")
    void register_createsCustomer() {
        RegisterRequest request = registerRequest();

        when(userRepository.existsByEmail(request.email())).thenReturn(false);
        when(userRepository.existsByIdTypeAndIdNumber(request.idType(), request.idNumber())).thenReturn(false);
        when(passwordEncoder.encode(request.password())).thenReturn("ENCODED");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(customerRepository.findByIdTypeAndIdNumber(request.idType(), request.idNumber()))
                .thenReturn(Optional.empty());

        authService.register(request);

        ArgumentCaptor<Customer> userCaptor = ArgumentCaptor.forClass(Customer.class);
        verify(customerRepository).save(userCaptor.capture());
        Customer customer = userCaptor.getValue();

        assertThat(customer.getIdType()).isEqualTo(request.idType());
        assertThat(customer.getIdNumber()).isEqualTo(request.idNumber());
        assertThat(customer.getFirstName()).isEqualTo(request.firstName());
        assertThat(customer.getLastName()).isEqualTo(request.lastName());
        assertThat(customer.getPhone()).isEqualTo(request.phoneNumber());
        assertThat(customer.getEmail()).isEqualTo(request.email());
        assertThat(customer.getUser()).isNotNull();
        assertThat(customer.getUser().getEmail()).isEqualTo(request.email());
        assertThat(customer.getUser().getCustomer()).isSameAs(customer);
    }

    @Test
    @DisplayName("register: links the existing Customer created by an agent instead of creating a new one")
    void register_linksExistingCustomer() {
        RegisterRequest request = registerRequest();
        UUID existingCustomerId = UUID.randomUUID();
        Customer existing = new Customer();
        existing.setId(existingCustomerId);
        existing.setIdType(request.idType());
        existing.setIdNumber(request.idNumber());
        existing.setFirstName("Created");
        existing.setLastName("ByAgent");
        existing.setPhone("0611111111");

        when(userRepository.existsByEmail(request.email())).thenReturn(false);
        when(userRepository.existsByIdTypeAndIdNumber(request.idType(), request.idNumber())).thenReturn(false);
        when(passwordEncoder.encode(request.password())).thenReturn("ENCODED");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(customerRepository.findByIdTypeAndIdNumber(request.idType(), request.idNumber()))
                .thenReturn(Optional.of(existing));

        authService.register(request);

        ArgumentCaptor<Customer> captor = ArgumentCaptor.forClass(Customer.class);
        verify(customerRepository).save(captor.capture());
        Customer saved = captor.getValue();

        assertThat(saved).isSameAs(existing);
        assertThat(saved.getId()).isEqualTo(existingCustomerId);
        assertThat(saved.getFirstName()).isEqualTo("Created");
        assertThat(saved.getUser()).isNotNull();
        assertThat(saved.getUser().getEmail()).isEqualTo(request.email());
    }

    @Test
    @DisplayName("register: throws when email already exists and never saves")
    void register_emailExists() {
        RegisterRequest request = registerRequest();
        when(userRepository.existsByEmail(request.email())).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(EmailAlreadyExistsException.class)
                .hasMessage("Email already exists");

        verify(userRepository, never()).existsByIdTypeAndIdNumber(any(), any());
        verify(userRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
        verifyNoInteractions(customerRepository);
    }

    @Test
    @DisplayName("register: throws when ID already exists and never saves")
    void register_idExists() {
        RegisterRequest request = registerRequest();
        when(userRepository.existsByEmail(request.email())).thenReturn(false);
        when(userRepository.existsByIdTypeAndIdNumber(request.idType(), request.idNumber())).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(CinAlreadyExistsException.class)
                .hasMessage("CIN already exists");

        verify(userRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
        verifyNoInteractions(customerRepository);
    }

    // ------------------------------------------------------------------- login

    @Test
    @DisplayName("login: customer gets a token generated with its customerId")
    void login_customer() {
        LoginRequest request = new LoginRequest("saad@example.com", "password123");
        UUID customerId = UUID.randomUUID();
        Customer customer = new Customer();
        customer.setId(customerId);
        User user = new User();
        user.setCustomer(customer);

        CustomUserDetails userDetails = mock(CustomUserDetails.class);
        Authentication authentication = mock(Authentication.class);
        Instant expiration = Instant.now().plusSeconds(3600);

        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(userDetails);
        when(userDetails.getUser()).thenReturn(user);
        when(jwtService.generateToken(userDetails, customerId)).thenReturn("jwt-token");
        when(jwtService.getExpirationInSeconds()).thenReturn(3600L);
        when(jwtService.extractExpirationInstant("jwt-token")).thenReturn(expiration);

        LoginResponse response = authService.login(request);

        ArgumentCaptor<Authentication> captor = ArgumentCaptor.forClass(Authentication.class);
        verify(authenticationManager).authenticate(captor.capture());
        assertThat(captor.getValue()).isInstanceOf(UsernamePasswordAuthenticationToken.class);
        assertThat(captor.getValue().getPrincipal()).isEqualTo(request.email());
        assertThat(captor.getValue().getCredentials()).isEqualTo(request.password());
        assertThat(captor.getValue().isAuthenticated()).isFalse();

        verify(jwtService).generateToken(userDetails, customerId);
        assertThat(response.accessToken()).isEqualTo("jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600L);
        assertThat(response.expirationInstant()).isEqualTo(expiration);
    }

    @Test
    @DisplayName("login: user without Customer (agent) gets a token with a null customerId")
    void login_withoutCustomer() {
        LoginRequest request = new LoginRequest("agent@example.com", "password123");
        User user = new User();

        CustomUserDetails userDetails = mock(CustomUserDetails.class);
        Authentication authentication = mock(Authentication.class);
        Instant expiration = Instant.now().plusSeconds(3600);

        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(userDetails);
        when(userDetails.getUser()).thenReturn(user);
        when(jwtService.generateToken(userDetails, null)).thenReturn("agent-token");
        when(jwtService.getExpirationInSeconds()).thenReturn(3600L);
        when(jwtService.extractExpirationInstant("agent-token")).thenReturn(expiration);

        LoginResponse response = authService.login(request);

        verify(jwtService).generateToken(userDetails, null);
        assertThat(response.accessToken()).isEqualTo("agent-token");
    }

    @Test
    @DisplayName("login: propagates BadCredentialsException and does not generate a token")
    void login_badCredentials() {
        LoginRequest request = new LoginRequest("saad@example.com", "wrong");
        when(authenticationManager.authenticate(any(Authentication.class)))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BadCredentialsException.class);

        verifyNoInteractions(jwtService);
    }
}