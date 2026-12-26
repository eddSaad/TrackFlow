package com.TrackFlow.payment;

import com.TrackFlow.payment.events.consumers.CashEventConsumer;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

/**
 * Shared set-up: real security rules and real transactions on H2, on Friday 25 December 2026 at 14:00.
 * The events are given to the consumer without Kafka.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PaymentIntegrationTest.ClockConfiguration.class)
abstract class PaymentIntegrationTest {

    protected static final String DAY = "/v1/api/payment/agent/day";
    protected static final UUID GUELIZ = UUID.randomUUID();
    protected static final UUID MAARIF = UUID.randomUUID();
    protected static final UUID SARA_ID = UUID.randomUUID();
    protected static final UUID OMAR_ID = UUID.randomUUID();
    protected static final JwtRequestPostProcessor SARA = agent(SARA_ID, GUELIZ);

    @TestConfiguration
    static class ClockConfiguration {
        @Bean
        @Primary
        MutableClock mutableClock() {
            return new MutableClock();
        }
    }

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected MutableClock clock;
    @Autowired
    protected JdbcTemplate jdbcTemplate;
    @Autowired
    protected CashEventConsumer consumer;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void prepareClockAndDatabase() {
        clock.set("2026-12-25T14:00:00Z");
        jdbcTemplate.update("DELETE FROM cash_movement");
    }

    protected static JwtRequestPostProcessor agent(UUID userId, UUID agencyId) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_AGENT")).jwt(token -> {
            token.claim("userId", userId.toString());
            if (agencyId != null) {
                token.claim("agencyId", agencyId.toString());
            }
        });
    }
}
