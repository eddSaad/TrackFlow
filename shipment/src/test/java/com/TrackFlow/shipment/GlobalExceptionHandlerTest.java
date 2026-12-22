package com.TrackFlow.shipment;

import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.exceptions.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new ConflictController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void shouldReturnConflictWhenShipmentWasModifiedByAnotherUser() throws Exception {
        mockMvc.perform(get("/conflict"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.date").exists())
                .andExpect(jsonPath("$.message").value("Shipment was modified by another user"));
    }

    @RestController
    static class ConflictController {

        @GetMapping("/conflict")
        void conflict() {
            throw new ObjectOptimisticLockingFailureException(Shipment.class, "TF-TEST000001");
        }
    }
}
