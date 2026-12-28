package com.TrackFlow.shipment;

import com.TrackFlow.shipment.dtos.clients.CustomerResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The list of the shipments of a customer, and the details of one of them. */
class CustomerShipmentsTest extends HomeDeliveryIntegrationTest {

    private static final String API = "/v1/api/shipment/client";
    private static final JwtRequestPostProcessor OMAR = customer(CUSTOMER_ID);

    // --- groups and counts ---

    @Test
    void eachGroup_hasItsShipments_latestFirst() throws Exception {
        String delivered = homeParcelInTheWarehouse();
        goOut(MARRAKECH, delivered);
        deliver(MOUNIR, delivered).andExpect(status().isNoContent());
        String returning = homeParcelInTheWarehouse("10:00", "3");
        failedTry(MARRAKECH, returning, "REFUSED", "SENDER");
        String canceled = parcel(MAARIF);
        cancel(SARA, canceled, "35").andExpect(status().isOk());
        String received = parcel(MAARIF);
        String ready = parcel(DAOUDIATE);
        collectAt(MARRAKECH, SARA, "11:00", ready);
        bringTo(MARRAKECH, AGENT_OF_DAOUDIATE, "12:00", ready);

        assertGroup("ALL", ready, received, canceled, returning, delivered);
        assertGroup("ON_THE_WAY", ready, received);
        assertGroup("DELIVERED", delivered);
        assertGroup("RETURNED_OR_CANCELED", canceled, returning);
        find(OMAR, "").andExpect(jsonPath("$.shipments", hasSize(5)));
    }

    private void assertGroup(String group, String... trackingNumbers) throws Exception {
        find(OMAR, "?group=" + group).andExpect(status().isOk())
                .andExpect(jsonPath("$.shipments[*].trackingNumber", contains(trackingNumbers)))
                .andExpect(jsonPath("$.totalElements").value(trackingNumbers.length))
                .andExpect(content().json("""
                        {"counts":{"all":5,"onTheWay":2,"delivered":1,"returnedOrCanceled":2}}"""));
    }

    @Test
    void everyFieldOfTheList() throws Exception {
        String parcel = parcel(MAARIF);
        cancel(SARA, parcel, "35").andExpect(status().isOk());

        find(OMAR, "").andExpect(content().json("""
                {"shipments":[{"trackingNumber":"%1$s","status":"CANCELED","failureReason":null,"recipientName":"Hind Recipient",
                               "destination":{"agencyName":"Agence Maârif","cityCode":"CAS"},
                               "expectedDeliveryDate":"2026-12-25","statusChangedAt":"2026-12-23T14:00:00Z",
                               "givenBack":false}],
                 "page":0,"size":20,"totalElements":1,"totalPages":1,
                 "counts":{"all":1,"onTheWay":0,"delivered":0,"returnedOrCanceled":1},
                 "toTakeBack":[{"trackingNumber":"%1$s","agency":{"agencyName":"Agence Guéliz","cityCode":"MAR"},
                                "settlement":{"type":"REFUND","amount":35.00}}]}""".formatted(parcel),
                JsonCompareMode.STRICT));
    }

    @ParameterizedTest
    @ValueSource(strings = {"REFUSED", "ABSENT"})
    void failureReason_isGivenOnlyWhileTheDeliveryIsFailed(String reason) throws Exception {
        String parcel = homeParcelInTheWarehouse();
        assertFailure("AT_ORIGIN_WAREHOUSE", null);

        goOut(MARRAKECH, parcel);
        fail(MOUNIR, parcel, reason).andExpect(status().isOk());
        assertFailure("DELIVERY_FAILED", reason);

        confirmHome(MARRAKECH, MOTORBIKE, parcel).andExpect(status().isNoContent());
        assertFailure(reason.equals("REFUSED") ? "RETURNING" : "AT_DESTINATION_WAREHOUSE", null);
    }

    private void assertFailure(String status, String reason) throws Exception {
        find(OMAR, "").andExpect(jsonPath("$.shipments[0].status").value(status))
                .andExpect(jsonPath("$.shipments[0].failureReason").value(reason));
    }

    // --- pages ---

    @Test
    void pages() throws Exception {
        String first = parcel(MAARIF);
        String second = parcel(MAARIF);
        String third = parcel(MAARIF);

        find(OMAR, "?size=2").andExpect(jsonPath("$.shipments[*].trackingNumber", contains(third, second)))
                .andExpect(jsonPath("$.totalPages").value(2));
        find(OMAR, "?size=2&page=1").andExpect(jsonPath("$.shipments[*].trackingNumber", contains(first)))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalElements").value(3));
        find(OMAR, "?size=2&page=2").andExpect(status().isOk()).andExpect(jsonPath("$.shipments", empty()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"?size=51", "?size=0", "?page=-1", "?page=2147483647", "?group=OTHER"})
    void invalidParameters_return400(String parameters) throws Exception {
        find(OMAR, parameters).andExpect(status().isBadRequest());
    }

    @Test
    void biggestPage_isAccepted() throws Exception {
        find(OMAR, "?size=50&page=1000000").andExpect(status().isOk());
    }

    // --- parcels to take back ---

    @Test
    void toTakeBack_hasTheParcelsAtTheOriginAgencyOnly() throws Exception {
        String atWarehouse = parcel(MAARIF);
        collectAt(MARRAKECH, SARA, "09:00", atWarehouse);
        cancel(SARA, atWarehouse, "15").andExpect(status().isOk());
        String returned = homeParcelInTheWarehouse("10:00", "3");
        failedTry(MARRAKECH, returned, "REFUSED", "SENDER");
        find(OMAR, "").andExpect(jsonPath("$.toTakeBack", empty()));

        bringTo(MARRAKECH, SARA, "17:00", returned);

        // On every page and in every group
        find(OMAR, "?group=DELIVERED&page=3").andExpect(jsonPath("$.toTakeBack", hasSize(1)))
                .andExpect(jsonPath("$.toTakeBack[0].trackingNumber").value(returned))
                .andExpect(jsonPath("$.toTakeBack[0].settlement.type").value("RETURN_FEE"))
                .andExpect(jsonPath("$.toTakeBack[0].settlement.amount").value(25));

        giveBack(SARA, returned, "25").andExpect(status().isOk());
        find(OMAR, "").andExpect(jsonPath("$.toTakeBack", empty()))
                .andExpect(jsonPath("$.shipments[0].givenBack").value(true));
    }

    // --- whose shipments ---

    @Test
    void anotherCustomer_neverSeesThem() throws Exception {
        String canceled = parcel(MAARIF);
        cancel(SARA, canceled, "35").andExpect(status().isOk());
        UUID other = UUID.randomUUID();
        when(identityClient.findOrCreateCustomer(any()))
                .thenReturn(new CustomerResponse(other, "Nora", "Other", "+212600000009", null));
        String hisParcel = parcel(MAARIF);

        find(customer(other), "").andExpect(jsonPath("$.shipments[*].trackingNumber", contains(hisParcel)))
                .andExpect(jsonPath("$.counts.all").value(1))
                .andExpect(jsonPath("$.toTakeBack", empty()));
        find(customer(other), "?customerId=" + CUSTOMER_ID)
                .andExpect(jsonPath("$.shipments[*].trackingNumber", contains(hisParcel)));
    }

    @Test
    void customerWithoutShipment_getsAnEmptyList() throws Exception {
        parcel(MAARIF);

        find(customer(UUID.randomUUID()), "").andExpect(status().isOk()).andExpect(content().json("""
                {"shipments":[],"page":0,"size":20,"totalElements":0,"totalPages":0,
                 "counts":{"all":0,"onTheWay":0,"delivered":0,"returnedOrCanceled":0},"toTakeBack":[]}""",
                JsonCompareMode.STRICT));
    }

    @Test
    void otherRoles_andRequestsWithoutToken_areRefused() throws Exception {
        find(SARA, "").andExpect(status().isForbidden());
        mockMvc.perform(MockMvcRequestBuilders.get(API)).andExpect(status().isUnauthorized());
    }

    // --- queries ---

    @Test
    void list_needsAsManyQueriesForOneShipmentAsForSix() throws Exception {
        cancel(SARA, parcel(MAARIF), "35").andExpect(status().isOk());
        long forOne = countQueries(OMAR, API);

        for (int i = 0; i < 5; i++) {
            cancel(SARA, parcel(MAARIF), "35").andExpect(status().isOk());
        }

        assertThat(countQueries(OMAR, API)).isEqualTo(forOne).isEqualTo(4);
    }

    // --- one shipment ---

    @Test
    void details_ofAParcelThatGoesToTheAgency_thenBack() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        details(parcel).andExpect(jsonPath("$.goesToAgency").value(false))
                .andExpect(jsonPath("$.lastDayToCollect").value(nullValue()))
                .andExpect(jsonPath("$.settlement").value(nullValue()))
                .andExpect(jsonPath("$.givenBackAt").value(nullValue()));

        failedTry(MARRAKECH, parcel, "PREFERS_AGENCY", "AGENCY");
        bringTo(MARRAKECH, AGENT_OF_DAOUDIATE, "17:00", parcel);

        details(parcel).andExpect(jsonPath("$.goesToAgency").value(true))
                .andExpect(jsonPath("$.lastDayToCollect").value("2027-01-07"));
    }

    @Test
    void details_ofAParcelGivenBack_haveNoEmployee() throws Exception {
        String parcel = parcel(MAARIF);
        cancel(SARA, parcel, "35").andExpect(status().isOk());
        giveBack(SARA, parcel, "35").andExpect(status().isOk());

        details(parcel).andExpect(jsonPath("$.settlement.type").value("REFUND"))
                .andExpect(jsonPath("$.settlement.amount").value(35))
                .andExpect(jsonPath("$.givenBackAt").value(notNullValue()))
                .andExpect(content().string(not(containsString("Sara"))))
                .andExpect(content().string(not(containsString("byName"))));
    }

    private ResultActions details(String parcel) throws Exception {
        return getAs(OMAR, API + "/" + parcel).andExpect(status().isOk());
    }

    private ResultActions find(JwtRequestPostProcessor user, String parameters) throws Exception {
        return getAs(user, API + parameters);
    }
}
