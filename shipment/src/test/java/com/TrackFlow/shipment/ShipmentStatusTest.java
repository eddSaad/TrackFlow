package com.TrackFlow.shipment;

import com.TrackFlow.shipment.entities.enums.ShipmentStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ShipmentStatusTest {

    /** Every status is compared with all the others, so the changes that are not listed are refused. */
    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource(nullValues = "nothing", value = {
            "CREATED, AT_ORIGIN_WAREHOUSE",
            "RECEIVED_AT_AGENCY, AT_ORIGIN_WAREHOUSE CANCELED",
            "AT_ORIGIN_WAREHOUSE, IN_TRANSIT OUT_FOR_DELIVERY READY_TO_COLLECT CANCELED",
            "IN_TRANSIT, AT_DESTINATION_WAREHOUSE",
            "AT_DESTINATION_WAREHOUSE, OUT_FOR_DELIVERY READY_TO_COLLECT RETURNING",
            "OUT_FOR_DELIVERY, DELIVERED DELIVERY_FAILED",
            "DELIVERY_FAILED, AT_DESTINATION_WAREHOUSE RETURNING",
            "READY_TO_COLLECT, DELIVERED RETURNING",
            "RETURNING, RETURNED",
            "DELIVERED, nothing",
            "RETURNED, nothing",
            "CANCELED, nothing"
    })
    void onlyTheListedChanges_areAllowed(ShipmentStatus from, String expected) {
        List<ShipmentStatus> allowed = expected == null ? List.of()
                : Arrays.stream(expected.split(" ")).map(ShipmentStatus::valueOf).toList();

        assertThat(ShipmentStatus.values())
                .filteredOn(from::canTransitionTo)
                .containsExactlyInAnyOrderElementsOf(allowed);
    }
}
