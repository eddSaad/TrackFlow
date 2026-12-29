package com.TrackFlow.shipment;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class QuoteApiTest extends ShipmentIntegrationTest {

    @Test
    void quote_returnsPriceAndDate_andSavesNothing() throws Exception {
        postAs(SARA, "/quote", quoteBody(MAARIF, "HOME", "12"))
                .andExpect(status().isOk())
                .andExpect(content().json("""
                        {"distanceKm":285,
                         "price":{"base":25,"distance":10,"extraWeight":21,"homeDelivery":20,"total":76},
                         "expectedDeliveryDate":"2026-12-26"}"""));

        assertThat(shipmentRepository.count()).isZero();
        assertThat(outboxEventRepository.count()).isZero();
        verifyNoInteractions(identityClient);
    }

    @Test
    void parcelCollectedAtHome_costs20More() throws Exception {
        String body = quoteBody(MAARIF, "HOME", "12");

        postAs(SARA, "/quote", body.replace("}", ",\"collectedAtHome\":true}")).andExpect(status().isOk())
                .andExpect(jsonPath("$.price.homeCollection").value(20))
                .andExpect(jsonPath("$.price.total").value(96));
        for (String notAtHome : new String[]{body, body.replace("}", ",\"collectedAtHome\":false}"),
                body.replace("}", ",\"collectedAtHome\":null}")}) {
            postAs(SARA, "/quote", notAtHome).andExpect(status().isOk())
                    .andExpect(jsonPath("$.price.homeCollection").value(0))
                    .andExpect(jsonPath("$.price.total").value(76));
        }
    }

    @Test
    void quote_followsTheSameRulesAsTheCreation() throws Exception {
        postAs(SARA, "/quote", quoteBody(CLOSED_AGENCY, "HOME", "12")).andExpect(status().isBadRequest());
        postAs(SARA, "/quote", quoteBody(GUELIZ, "AGENCY", "12")).andExpect(status().isBadRequest());
        postAs(SARA, "/quote", quoteBody(MAARIF, "HOME", "0")).andExpect(status().isBadRequest());
        postAs(agent("No Agency", null), "/quote", quoteBody(MAARIF, "HOME", "12"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("No agency is assigned to your account"));
    }

    private static String quoteBody(UUID destinationAgencyId, String deliveryMode, String weightKg) {
        return """
                {"destinationAgencyId":"%s","deliveryMode":"%s","weightKg":%s}"""
                .formatted(destinationAgencyId, deliveryMode, weightKg);
    }
}
