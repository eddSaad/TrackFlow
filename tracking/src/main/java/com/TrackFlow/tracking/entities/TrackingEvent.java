package com.TrackFlow.tracking.entities;


import com.TrackFlow.tracking.entities.enums.FailureReason;
import com.TrackFlow.tracking.entities.enums.PlaceType;
import com.TrackFlow.tracking.entities.enums.ShipmentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.Instant;
import java.util.UUID;

@Document(collection = "TrackingEvent")
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TrackingEvent {

    @Id
    private UUID eventId;
    @Indexed
    private String trackingNumber;
    private UUID customerId;
    @Field(write = Field.Write.NON_NULL)
    private ShipmentStatus previousStatus;
    private ShipmentStatus newStatus;
    private PlaceType placeType;
    /** Name of the agency, only for the AGENCY type. */
    private String place;
    private String cityCode;
    private String changedByName;
    private Instant occurredAt;
    /** Only for DELIVERY_FAILED. */
    @Field(write = Field.Write.NON_NULL)
    private FailureReason failureReason;
}
