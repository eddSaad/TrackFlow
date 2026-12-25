package com.TrackFlow.shipment;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The number of queries of a list does not depend on the number of parcels. */
class HomeDeliveryQueriesTest extends HomeDeliveryIntegrationTest {

    @Test
    void lists_needAsManyQueriesForOneParcelAsForFour() throws Exception {
        prepareWork("08:00", 1);
        String round = startedRound(MARRAKECH, "17:00");
        List<Long> forOneParcel = countQueries();
        confirm(MARRAKECH, round).andExpect(status().isNoContent());

        prepareWork("09:00", 3);
        startedRound(MARRAKECH, "18:00");

        assertThat(countQueries()).isEqualTo(forOneParcel);
        assertThat(forOneParcel).allMatch(queries -> queries <= 3);
    }

    /** Parcels to give, given, out and to bring back; others to leave and to pick up during a round. */
    private void prepareWork(String roundTime, int size) throws Exception {
        String[] homes = new String[4 * size];
        for (int i = 0; i < homes.length; i++) {
            homes[i] = homeParcel(DAOUDIATE, "3");
        }
        collectAt(MARRAKECH, SARA, roundTime, homes);
        giveHome(MARRAKECH, VAN, Arrays.copyOfRange(homes, size, 2 * size)).andExpect(status().isNoContent());
        String[] taken = Arrays.copyOfRange(homes, 2 * size, 4 * size);
        giveHome(MARRAKECH, VAN, taken).andExpect(status().isNoContent());
        take(VERA, taken).andExpect(status().isNoContent());
        for (int i = 0; i < size; i++) {
            fail(VERA, taken[i], "ABSENT").andExpect(status().isOk());
            collectAt(MARRAKECH, SARA, roundTime.replace(":00", ":1" + i), parcel(DAOUDIATE));
            parcel(MAARIF);
        }
    }

    private List<Long> countQueries() throws Exception {
        return List.of(
                countQueries(MARRAKECH, HOMES),
                countQueries(MARRAKECH, HOMES + "/returns"),
                countQueries(VERA, DELIVERIES),
                countQueries(VERA, DRIVER_API + "/transport"));
    }
}
