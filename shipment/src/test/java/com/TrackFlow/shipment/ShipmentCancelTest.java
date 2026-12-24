package com.TrackFlow.shipment;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ShipmentCancelTest extends ShipmentIntegrationTest {

    @Test
    void agentOfTheOriginAgency_cancels() throws Exception {
        String trackingNumber = createdTrackingNumber();

        cancel(agent("Colleague", GUELIZ), trackingNumber).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELED"))
                .andExpect(jsonPath("$.allowedActions", contains("GIVE_BACK")));

        assertThat(jdbcTemplate.queryForMap("SELECT * FROM shipment_status_history WHERE to_status = 'CANCELED'"))
                .containsEntry("from_status", "RECEIVED_AT_AGENCY")
                .containsEntry("place", "Agence Guéliz")
                .containsEntry("changed_by_name", "Colleague");
        assertThat(outboxEventRepository.findAll())
                .filteredOn(event -> event.getEventType().equals("SHIPMENT_STATUS_CHANGED"))
                .singleElement()
                .satisfies(event -> assertThat(event.getPayload())
                        .contains("\"previousStatus\":\"RECEIVED_AT_AGENCY\"", "\"newStatus\":\"CANCELED\"", "Colleague"));
    }

    @Test
    void agentOfAnotherAgency_isRefused() throws Exception {
        String trackingNumber = createdTrackingNumber();

        cancel(AGENT_OF_MAARIF, trackingNumber).andExpect(status().isForbidden());

        assertStatus(trackingNumber, "RECEIVED_AT_AGENCY");
    }

    @Test
    void agentWithoutAgency_isRefused() throws Exception {
        cancel(agent("No Agency", null), createdTrackingNumber()).andExpect(status().isForbidden());
    }

    @Test
    void shipmentInTransit_isNotCanceled() throws Exception {
        String trackingNumber = createdTrackingNumber();
        setStatus(trackingNumber, "IN_TRANSIT");

        cancel(SARA, trackingNumber).andExpect(status().isConflict());

        assertStatus(trackingNumber, "IN_TRANSIT");
        assertThat(outboxEventRepository.count()).isEqualTo(1);
    }

    @Test
    void canceledShipment_isNotCanceledAgain() throws Exception {
        String trackingNumber = createdTrackingNumber();
        cancel(SARA, trackingNumber).andExpect(status().isOk());

        cancel(SARA, trackingNumber).andExpect(status().isConflict());
    }

    @Test
    void unknownShipment_returns404() throws Exception {
        cancel(SARA, "TF-UNKNOWN").andExpect(status().isNotFound());
    }

    @ParameterizedTest(name = "{0}: cancel allowed = {1}")
    @CsvSource({"RECEIVED_AT_AGENCY,true", "AT_ORIGIN_WAREHOUSE,true", "IN_TRANSIT,false", "CREATED,false", "DELIVERED,false"})
    void allowedActions_dependOnTheStatusAndTheAgency(String status, boolean cancelAllowed) throws Exception {
        String trackingNumber = createdTrackingNumber();
        setStatus(trackingNumber, status);

        readAs(SARA, trackingNumber).andExpect(status().isOk())
                .andExpect(jsonPath("$.allowedActions", hasSize(cancelAllowed ? 1 : 0)));
        readAs(AGENT_OF_MAARIF, trackingNumber).andExpect(status().isOk())
                .andExpect(jsonPath("$.allowedActions", empty()));
    }

    private ResultActions cancel(JwtRequestPostProcessor user, String trackingNumber) throws Exception {
        return mockMvc.perform(post(AGENT_API + "/" + trackingNumber + "/cancel").with(user));
    }

    private void setStatus(String trackingNumber, String status) {
        jdbcTemplate.update("UPDATE shipment SET status = ? WHERE tracking_number = ?", status, trackingNumber);
    }

    private void assertStatus(String trackingNumber, String status) {
        assertThat(jdbcTemplate.queryForObject(
                "SELECT status FROM shipment WHERE tracking_number = ?", String.class, trackingNumber)).isEqualTo(status);
    }
}
