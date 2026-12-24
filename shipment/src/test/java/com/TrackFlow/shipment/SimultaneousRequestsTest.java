package com.TrackFlow.shipment;

import com.TrackFlow.shipment.dtos.clients.DriverResponse;
import com.TrackFlow.shipment.entities.enums.DriverType;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

/** Two people act at the same moment: one succeeds, the other gets 409. */
class SimultaneousRequestsTest extends TransportIntegrationTest {

    @Test
    void sameParcelHandedOverTwice() throws Exception {
        String parcel = parcel(MAARIF);
        moveToMaarif(parcel);
        bothReadTheParcelBeforeTheFirstSave();

        assertOneAccepted(200,
                () -> act(AGENT_OF_MAARIF, parcel, "hand-over"),
                () -> act(AGENT_OF_MAARIF, parcel, "hand-over"));

        assertThat(history(parcel)).filteredOn(line -> line.startsWith("DELIVERED")).hasSize(1);
        assertThat(statusEvents(parcel)).isEqualTo(5);
    }

    @Test
    void sameParcelInTwoTrips() throws Exception {
        String parcel = parcel(MAARIF);
        collectAt(MARRAKECH, SARA, "12:00", parcel);
        bothReadTheParcelBeforeTheFirstSave();

        assertOneAccepted(201,
                () -> startTrip(MARRAKECH, "CAS", TRUCK, parcel),
                () -> startTrip(MARRAKECH, "CAS", OTHER_TRUCK, parcel));

        assertThat(count("SELECT COUNT(*) FROM transport WHERE type = 'TRIP'")).isEqualTo(1);
        assertThat(count("SELECT COUNT(*) FROM transport_line WHERE confirmed_at IS NULL")).isEqualTo(1);
    }

    @Test
    void sameRoundStartedTwice() throws Exception {
        bothDriversAreCheckedFirst();

        assertOneAccepted(201,
                () -> startRound(MARRAKECH, "12:00", VAN),
                () -> startRound(MARRAKECH, "12:00", OTHER_VAN));

        assertThat(count("SELECT COUNT(*) FROM transport")).isEqualTo(1);
    }

    @Test
    void sameDriverInTwoRounds() throws Exception {
        bothDriversAreCheckedFirst();

        assertOneAccepted(201,
                () -> startRound(MARRAKECH, "12:00", VAN),
                () -> startRound(MARRAKECH, "17:00", VAN));

        assertThat(count("SELECT COUNT(*) FROM transport")).isEqualTo(1);
    }

    private void bothReadTheParcelBeforeTheFirstSave() {
        CyclicBarrier bothRead = new CyclicBarrier(2);
        doAnswer(call -> {
            bothRead.await(10, TimeUnit.SECONDS);
            return call.callRealMethod();
        }).when(shipmentOutbox).addStatusChanged(any());
    }

    private void bothDriversAreCheckedFirst() {
        List<DriverResponse> drivers = identityClient.getDrivers(DriverType.VAN);
        CyclicBarrier bothChecked = new CyclicBarrier(2);
        when(identityClient.getDrivers(DriverType.VAN)).thenAnswer(call -> {
            bothChecked.await(10, TimeUnit.SECONDS);
            return drivers;
        });
    }

    private void assertOneAccepted(int acceptedStatus, Callable<ResultActions> first, Callable<ResultActions> second)
            throws Exception {
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            var firstResult = executor.submit(first);
            var secondResult = executor.submit(second);
            assertThat(List.of(firstResult.get(), secondResult.get()))
                    .extracting(result -> result.andReturn().getResponse().getStatus())
                    .containsExactlyInAnyOrder(acceptedStatus, 409);
        }
    }

    private int count(String query) {
        return jdbcTemplate.queryForObject(query, Integer.class);
    }
}
