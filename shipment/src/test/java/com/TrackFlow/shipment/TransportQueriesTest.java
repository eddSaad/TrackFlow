package com.TrackFlow.shipment;

import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The number of queries of a list does not depend on the number of parcels. */
class TransportQueriesTest extends TransportIntegrationTest {

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Test
    void lists_needAsManyQueriesForOneParcelAsForFour() throws Exception {
        prepareWork("09:00", "10:00", 1);
        List<Long> forOneParcel = countQueries();

        prepareWork("11:00", "12:00", 3);

        assertThat(countQueries()).isEqualTo(forOneParcel);
        assertThat(forOneParcel).allMatch(queries -> queries <= 4);
    }

    /** Parcels to send, in the warehouse, on the road to Daoudiate and ready there. */
    private void prepareWork(String firstRound, String secondRound, int size) throws Exception {
        String[] ready = parcels(size);
        collectAt(MARRAKECH, SARA, firstRound, ready);
        bringTo(MARRAKECH, AGENT_OF_DAOUDIATE, secondRound, ready);
        String[] arriving = parcels(size);
        collectAt(MARRAKECH, SARA, firstRound.replace(":00", ":30"), arriving);
        for (int i = 0; i < size; i++) {
            parcel(MAARIF);
        }
        confirm(MARRAKECH, startedRound(MARRAKECH, secondRound.replace(":00", ":30"))).andExpect(status().isNoContent());
    }

    private String[] parcels(int size) throws Exception {
        List<String> parcels = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            parcels.add(parcel(DAOUDIATE));
        }
        return parcels.toArray(String[]::new);
    }

    private List<Long> countQueries() throws Exception {
        return List.of(
                countQueries(MARRAKECH, DISPATCH_API + "/rounds"),
                countQueries(MARRAKECH, DISPATCH_API + "/trips"),
                countQueries(MARRAKECH, DISPATCH_API + "/arrivals"),
                countQueries(SARA, DESK_API),
                countQueries(AGENT_OF_DAOUDIATE, DESK_API));
    }

    private long countQueries(JwtRequestPostProcessor user, String url) throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();
        getAs(user, url).andExpect(status().isOk());
        long queries = statistics.getPrepareStatementCount();
        statistics.setStatisticsEnabled(false);
        return queries;
    }
}
