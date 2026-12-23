package com.TrackFlow.identity.configuration;

import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.entities.enums.IdType;
import com.TrackFlow.identity.entities.enums.Role;
import com.TrackFlow.identity.repositories.UserRepository;
import com.TrackFlow.identity.utils.Emails;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Only an admin can create staff accounts, so an empty database needs a first one.
 */
@Slf4j
@Component
@ConditionalOnProperty("admin.email")
public class AdminInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public AdminInitializer(UserRepository userRepository,
                            PasswordEncoder passwordEncoder,
                            @Value("${admin.email}") String email,
                            @Value("${admin.password}") String password) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }
        userRepository.save(buildAdmin());
        log.info("First admin account created");
    }

    private User buildAdmin() {
        User admin = new User();
        admin.setFirstName("Platform");
        admin.setLastName("Admin");
        admin.setIdType(IdType.CIN);
        admin.setIdNumber("ADMIN-0001");
        admin.setEmail(Emails.normalize(email));
        admin.setPassword(passwordEncoder.encode(password));
        admin.setPhoneNumber("+212600000000");
        admin.setRole(Role.ADMIN);
        return admin;
    }
}