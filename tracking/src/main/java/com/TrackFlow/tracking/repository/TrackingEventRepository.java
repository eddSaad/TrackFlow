package com.TrackFlow.tracking.repository;

import com.TrackFlow.tracking.entities.TrackingEvent;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TrackingEventRepository extends MongoRepository<TrackingEvent, UUID> {
    List<TrackingEvent> findByTrackingNumberOrderByOccurredAtAsc(String trackingNumber);
    List<TrackingEvent> findByTrackingNumberAndCustomerIdOrderByOccurredAtAsc(String trackingNumber, UUID customerId);
}
