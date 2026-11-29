package com.TrackFlow.tracking;

import com.TrackFlow.tracking.exceptions.GlobalExceptionHandler;
import com.TrackFlow.tracking.exceptions.customeExcepions.TrackingNotFoundException;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new ThrowingController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void trackingNotFound_returns404() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("tracking missing")));
    }

    @Test
    void accessDenied_returns403() throws Exception {
        mockMvc.perform(get("/test/access-denied"))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("Missing customerId claim")));
    }

    @Test
    void constraintViolation_returns400() throws Exception {
        mockMvc.perform(get("/test/constraint"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void mongoDown_returns503_withoutLeakingDetails() throws Exception {
        mockMvc.perform(get("/test/mongo-down"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().string(not(containsString("mongodb://"))))
                .andExpect(content().string(containsString("Service temporarily unavailable")));
    }

    @Test
    void unknownException_returns500_withGenericMessage() throws Exception {
        mockMvc.perform(get("/test/unknown"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(containsString("Unknown error")))
                .andExpect(content().string(not(containsString("secret internal detail"))));
    }

    @RestController
    static class ThrowingController {

        @GetMapping("/test/not-found")
        void notFound() {
            throw new TrackingNotFoundException("tracking missing");
        }

        @GetMapping("/test/access-denied")
        void accessDenied() {
            throw new AccessDeniedException("Missing customerId claim");
        }

        @GetMapping("/test/constraint")
        void constraint() {
            throw new ConstraintViolationException("trackingNumber must not be blank", Set.of());
        }

        @GetMapping("/test/mongo-down")
        void mongoDown() {
            throw new DataAccessResourceFailureException("cannot connect to mongodb://root:root@localhost:27017");
        }

        @GetMapping("/test/unknown")
        void unknown() {
            throw new IllegalStateException("secret internal detail");
        }
    }
}