package com.TrackFlow.shipment;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The page without login. */
class PublicShipmentTest extends HomeDeliveryIntegrationTest {

    private static final String API = "/v1/api/shipment/public/";

    @Test
    void knownNumber_givesExactlyFiveFields() throws Exception {
        String parcel = parcel(MAARIF);

        String body = find(parcel).andExpect(status().isOk()).andExpect(content().json("""
                {"trackingNumber":"%s","status":"RECEIVED_AT_AGENCY","originCityCode":"MAR",
                 "destinationCityCode":"CAS","expectedDeliveryDate":"2026-12-25"}""".formatted(parcel),
                JsonCompareMode.STRICT)).andReturn().getResponse().getContentAsString();

        assertThat(JsonPath.<Map<String, Object>>read(body, "$")).hasSize(5);
    }

    @Test
    void smallLettersAndSpaces_areAccepted() throws Exception {
        String parcel = parcel(MAARIF);

        find(" " + parcel.toLowerCase() + "  ").andExpect(status().isOk())
                .andExpect(jsonPath("$.trackingNumber").value(parcel));
    }

    @ParameterizedTest
    @ValueSource(strings = {"TF-20261223-00000000", "TF-20261223-0000000", "TF-20261223-0000000Z", "hello", " ", "1' OR '1'='1"})
    void unknownNumberAndWrongFormat_giveTheSame404(String number) throws Exception {
        parcel(MAARIF);

        find(number).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Shipment not found"));
    }

    @Test
    void expectedDate_isNullWhenTheParcelIsDelivered() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        goOut(MARRAKECH, parcel);
        assertDate(parcel, "OUT_FOR_DELIVERY", "2026-12-25");
        deliver(MOUNIR, parcel).andExpect(status().isNoContent());

        assertDate(parcel, "DELIVERED", null);
    }

    @Test
    void expectedDate_isNullWhenTheParcelGoesBack() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        failedTry(MARRAKECH, parcel, "REFUSED", "SENDER");
        assertDate(parcel, "RETURNING", null);
        bringTo(MARRAKECH, SARA, "17:00", parcel);
        assertDate(parcel, "RETURNED", null);
    }

    @Test
    void expectedDate_isNullWhenTheShipmentIsCanceled() throws Exception {
        String parcel = parcel(MAARIF);
        cancel(SARA, parcel, "35").andExpect(status().isOk());

        assertDate(parcel, "CANCELED", null);
    }

    @Test
    void onlyGet_isPublic() throws Exception {
        mockMvc.perform(post(API + parcel(MAARIF))).andExpect(status().isUnauthorized());
    }

    private void assertDate(String parcel, String expectedStatus, String date) throws Exception {
        find(parcel).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(expectedStatus))
                .andExpect(jsonPath("$.expectedDeliveryDate").value(date == null ? nullValue() : is(date)));
    }

    private ResultActions find(String number) throws Exception {
        return mockMvc.perform(get(API + "{number}", number));
    }
}
