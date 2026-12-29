package com.TrackFlow.shipment;

import com.TrackFlow.shipment.delivery.DeliveryClock;
import com.TrackFlow.shipment.dtos.clients.CustomerResponse;
import com.TrackFlow.shipment.dtos.clients.DriverResponse;
import com.TrackFlow.shipment.repositories.CollectionRequestRepository;
import org.junit.jupiter.api.Test;
import org.mockito.stubbing.Answer;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Two people act at the same moment: one succeeds, the other gets 409. */
class SimultaneousRequestsTest extends CollectionIntegrationTest {

    @MockitoSpyBean
    private DeliveryClock deliveryClock;

    @MockitoSpyBean
    private CollectionRequestRepository collectionRepository;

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

    @Test
    void sameParcelGivenToTwoDrivers() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        bothDriversAreCheckedFirst();

        assertOneAccepted(204,
                () -> giveHome(MARRAKECH, MOTORBIKE, parcel),
                () -> giveHome(MARRAKECH, OTHER_MOTORBIKE, parcel));

        assertThat(count("SELECT COUNT(*) FROM delivery_try")).isEqualTo(1);
    }

    @Test
    void sameParcelDeliveredTwice() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        goOut(MARRAKECH, parcel);
        bothReadTheParcelBeforeTheFirstSave();

        assertOneAccepted(204, () -> deliver(MOUNIR, parcel), () -> deliver(MOUNIR, parcel));

        assertThat(history(parcel)).filteredOn(line -> line.startsWith("DELIVERED")).hasSize(1);
    }

    @Test
    void driverChangedWhileTheFirstDriverTakesTheParcel() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        giveHome(MARRAKECH, MOTORBIKE, parcel).andExpect(status().isNoContent());
        beforeTheNextSave(() -> giveHome(MARRAKECH, OTHER_MOTORBIKE, parcel).andExpect(status().isNoContent()));

        take(MOUNIR, parcel).andExpect(status().isConflict());

        assertPlace(parcel, "AT_ORIGIN_WAREHOUSE", "WAREHOUSE", "MAR");
        getAs(MINA, DELIVERIES).andExpect(jsonPath("$.toTake[0].trackingNumber").value(parcel));
    }

    @Test
    void parcelTakenWhileTheDispatcherChangesTheDriver() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        giveHome(MARRAKECH, MOTORBIKE, parcel).andExpect(status().isNoContent());
        // The clock is read after the parcel and its open try
        doAnswer(call -> {
            doCallRealMethod().when(deliveryClock).instant();
            inAnotherThread(() -> take(MOUNIR, parcel).andExpect(status().isNoContent()));
            return call.callRealMethod();
        }).when(deliveryClock).instant();

        giveHome(MARRAKECH, OTHER_MOTORBIKE, parcel).andExpect(status().isConflict());

        assertPlace(parcel, "OUT_FOR_DELIVERY", "ON_ROAD", "MAR");
        getAs(MOUNIR, DELIVERIES).andExpect(jsonPath("$.toDeliver[0].trackingNumber").value(parcel));
    }

    @Test
    void parcelCanceledWhileTheDriverTakesIt() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        giveHome(MARRAKECH, MOTORBIKE, parcel).andExpect(status().isNoContent());
        beforeTheNextSave(() -> cancel(SARA, parcel, "25").andExpect(status().isOk()));

        take(MOUNIR, parcel).andExpect(status().isConflict());

        assertPlace(parcel, "CANCELED", "WAREHOUSE", "MAR");
        assertThat(count("SELECT COUNT(*) FROM delivery_try WHERE taken_at IS NOT NULL")).isZero();
    }

    @Test
    void parcelTakenWhileTheAgentCancelsIt() throws Exception {
        String parcel = homeParcelInTheWarehouse();
        giveHome(MARRAKECH, MOTORBIKE, parcel).andExpect(status().isNoContent());
        beforeTheNextSave(() -> take(MOUNIR, parcel).andExpect(status().isNoContent()));

        cancel(SARA, parcel, "25").andExpect(status().isConflict());

        assertPlace(parcel, "OUT_FOR_DELIVERY", "ON_ROAD", "MAR");
    }

    @Test
    void parcelReachesTheWarehouseWhileTheAgentCancelsIt() throws Exception {
        String parcel = parcel(MAARIF);
        beforeTheNextSave(() -> {
            collectAt(MARRAKECH, SARA, "12:00", parcel);
            return readAs(SARA, parcel).andExpect(jsonPath("$.cancelRefund").value(15));
        });

        cancel(SARA, parcel, "35").andExpect(status().isConflict());

        assertPlace(parcel, "AT_ORIGIN_WAREHOUSE", "WAREHOUSE", "MAR");
        assertThat(shipment(parcel)).containsEntry("refund_amount", null);
    }

    @Test
    void sameParcelGivenBackByTwoAgents() throws Exception {
        String parcel = parcel(MAARIF);
        cancel(SARA, parcel, "35").andExpect(status().isOk());
        CyclicBarrier bothRead = new CyclicBarrier(2);
        doAnswer(call -> {
            bothRead.await(10, TimeUnit.SECONDS);
            return call.callRealMethod();
        }).when(shipmentOutbox).addCash(any(), any(), any(), any());

        assertOneAccepted(200,
                () -> giveBack(SARA, parcel, "35"),
                () -> giveBack(agent("Colleague", GUELIZ), parcel, "35"));

        assertThat(cashEvents(parcel)).containsExactlyInAnyOrder("SHIPMENT_PAID 35.00", "REFUND 35.00");
    }

    @Test
    void collectionCanceledWhileTheDriverCollects() throws Exception {
        String id = givenCollection(MOTORBIKE);
        // The driver has read the request, but nothing is saved
        doAnswer(call -> {
            inAnotherThread(() -> cancelCollection(SARA, id).andExpect(status().isOk()));
            return call.callRealMethod();
        }).when(shipmentOutbox).addCreated(any());

        collect(MOUNIR, id, "3", "55").andExpect(status().isConflict());

        assertCollection(id, "CLOSED", "CANCELED_BY_SENDER");
        assertThat(shipmentRepository.count()).isZero();
        assertThat(outboxEventRepository.count()).isZero();
    }

    @Test
    void parcelCollectedWhileTheAgentCancels() throws Exception {
        String id = givenCollection(MOTORBIKE);
        // The clock is read after the request
        doAnswer(call -> {
            doCallRealMethod().when(deliveryClock).instant();
            inAnotherThread(() -> collect(MOUNIR, id, "3", "55").andExpect(status().isOk()));
            return call.callRealMethod();
        }).when(deliveryClock).instant();

        cancelCollection(SARA, id).andExpect(status().isConflict());

        assertCollection(id, "COLLECTED", null);
        assertThat(shipmentRepository.count()).isEqualTo(1);
    }

    @Test
    void driverChangedWhileTheFirstOneCollects() throws Exception {
        String id = givenCollection(MOTORBIKE);
        doAnswer(call -> {
            inAnotherThread(() -> giveCollections(MARRAKECH, VAN, id).andExpect(status().isNoContent()));
            return call.callRealMethod();
        }).when(shipmentOutbox).addCreated(any());

        collect(MOUNIR, id, "3", "55").andExpect(status().isConflict());

        assertCollection(id, "PLANNED", null);
        assertThat(shipmentRepository.count()).isZero();
    }

    @Test
    void sameCollectionGivenByTwoDispatchers() throws Exception {
        String id = recordedCollection();
        CyclicBarrier bothRead = new CyclicBarrier(2);
        Answer<?> realAnswer = mockingDetails(collectionRepository).getMockCreationSettings().getDefaultAnswer();
        doAnswer(call -> {
            Object requests = realAnswer.answer(call);
            bothRead.await(10, TimeUnit.SECONDS);
            return requests;
        }).when(collectionRepository).findByIdInOrderById(any());

        assertOneAccepted(204,
                () -> giveCollections(MARRAKECH, MOTORBIKE, id),
                () -> giveCollections(dispatcher("Colleague", "MAR"), VAN, id));
    }

    @Test
    void sameCollectedParcelConfirmedTwice() throws Exception {
        String parcel = collectedParcel(givenCollection(MOTORBIKE));
        bothReadTheParcelBeforeTheFirstSave();

        assertOneAccepted(204,
                () -> receiveCollections(MARRAKECH, MOTORBIKE, "55", parcel),
                () -> receiveCollections(dispatcher("Colleague", "MAR"), MOTORBIKE, "55", parcel));

        assertThat(statusEvents(parcel)).isEqualTo(1);
    }

    @Test
    void driverWhoTapsTwiceAtOnce_getsTheSameShipmentTwice() throws Exception {
        String id = givenCollection(MOTORBIKE);
        CyclicBarrier bothRead = new CyclicBarrier(2);
        doAnswer(call -> {
            bothRead.await(10, TimeUnit.SECONDS);
            return call.callRealMethod();
        }).when(shipmentOutbox).addCreated(any());

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> trackingNumber(collect(MOUNIR, id, "3", "55").andExpect(status().isOk())));
            var second = executor.submit(() -> trackingNumber(collect(MOUNIR, id, "3", "55").andExpect(status().isOk())));
            assertThat(first.get()).isEqualTo(second.get());
            assertThat(cashEvents(first.get())).containsExactly("COLLECTED_AT_HOME 55.00");
        }
        assertThat(shipmentRepository.count()).isEqualTo(1);
        assertThat(outboxEventRepository.count()).isEqualTo(2);
    }

    @Test
    void sameCollectionRecordedTwiceAtOnce_isSavedOnce() throws Exception {
        String body = collectionBody(UUID.randomUUID());
        CustomerResponse customer = identityClient.findOrCreateCustomer(null);
        CyclicBarrier bothChecked = new CyclicBarrier(2);
        when(identityClient.findOrCreateCustomer(any())).thenAnswer(call -> {
            bothChecked.await(10, TimeUnit.SECONDS);
            return customer;
        });

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            var first = executor.submit(() -> recordCollection(SARA, body));
            var second = executor.submit(() -> recordCollection(SARA, body));
            assertThat(List.of(first.get(), second.get()))
                    .extracting(result -> result.andReturn().getResponse().getStatus())
                    .containsExactlyInAnyOrder(201, 200);
        }
        assertThat(count("SELECT COUNT(*) FROM collection_request")).isEqualTo(1);
    }

    /** The next request has read the parcel but not saved it when the other one is done. */
    private void beforeTheNextSave(Callable<ResultActions> other) {
        doAnswer(call -> {
            doCallRealMethod().when(shipmentOutbox).addStatusChanged(any());
            inAnotherThread(other);
            return call.callRealMethod();
        }).when(shipmentOutbox).addStatusChanged(any());
    }

    private static void inAnotherThread(Callable<ResultActions> request) throws Exception {
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            executor.submit(request).get(10, TimeUnit.SECONDS);
        }
    }

    private void bothReadTheParcelBeforeTheFirstSave() {
        CyclicBarrier bothRead = new CyclicBarrier(2);
        doAnswer(call -> {
            bothRead.await(10, TimeUnit.SECONDS);
            return call.callRealMethod();
        }).when(shipmentOutbox).addStatusChanged(any());
    }

    private void bothDriversAreCheckedFirst() {
        List<DriverResponse> drivers = identityClient.getDrivers();
        CyclicBarrier bothChecked = new CyclicBarrier(2);
        when(identityClient.getDrivers()).thenAnswer(call -> {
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
