package com.TrackFlow.shipment;

import com.TrackFlow.shipment.dtos.response.DriverCollectionsResponse;
import com.TrackFlow.shipment.dtos.response.DriverCollectionsResponse.PlannedVisit;
import com.TrackFlow.shipment.entities.CollectionRequest;
import com.TrackFlow.shipment.entities.Sender;
import com.TrackFlow.shipment.entities.enums.IdType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PersonalDataToStringTest {

    private static final Sender SENDER = new Sender(
            UUID.randomUUID(), "Omar Client", "+212600000002", "client@example.com", IdType.CIN, "CL200001");

    @Test
    void idNumber_isInNoToString() {
        CollectionRequest.CollectionRequestBuilder builder = CollectionRequest.builder().sender(SENDER);
        PlannedVisit visit = new PlannedVisit(UUID.randomUUID(), null, null, false, null, IdType.CIN, "CL200001",
                "5 rue du Client", "MAR", null, null, false);

        assertThat(List.of(SENDER, builder, builder.build(), visit,
                new DriverCollectionsResponse(List.of(visit), List.of(), BigDecimal.ZERO)))
                .extracting(Object::toString)
                .noneMatch(text -> text.contains("CL200001") || text.contains("Omar") || text.contains("rue du Client"));
    }
}
