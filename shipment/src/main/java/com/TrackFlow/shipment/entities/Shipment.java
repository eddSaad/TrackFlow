package com.TrackFlow.shipment.entities;

import com.TrackFlow.shipment.entities.enums.AfterFailure;
import com.TrackFlow.shipment.entities.enums.AgentAction;
import com.TrackFlow.shipment.entities.enums.CashType;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.entities.enums.FailureReason;
import com.TrackFlow.shipment.entities.enums.LocationType;
import com.TrackFlow.shipment.entities.enums.MoveReason;
import com.TrackFlow.shipment.entities.enums.NextStepType;
import com.TrackFlow.shipment.entities.enums.ReturnReason;
import com.TrackFlow.shipment.entities.enums.ShipmentStatus;
import com.TrackFlow.shipment.exceptions.exceptons.InvalidStatusTransitionException;
import com.TrackFlow.shipment.exceptions.exceptons.ShipmentConflictException;
import com.TrackFlow.shipment.exceptions.exceptons.WrongAmountException;
import com.TrackFlow.shipment.security.Agent;
import com.TrackFlow.shipment.security.Dispatcher;
import com.TrackFlow.shipment.security.Employee;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_shipment_request_id", columnNames = "request_id"),
        indexes = {
                @Index(name = "ix_shipment_location_city", columnList = "location_city_code, location_type, status"),
                @Index(name = "ix_shipment_location_agency", columnList = "location_agency_id, status"),
                @Index(name = "ix_shipment_customer", columnList = "customer_id, created_at"),
                @Index(name = "ix_shipment_created", columnList = "created_at")
        })
@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Shipment {

    @Id
    @Column(name = "tracking_number", length = 20, updatable = false)
    private String trackingNumber;

    /** Chosen by the client: the same request sent twice gives one shipment. */
    @Column(nullable = false, updatable = false)
    private UUID requestId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ShipmentStatus status;

    @Version
    private Long version;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @Column(nullable = false)
    private UUID customerId;

    @Column(nullable = false, length = 201)
    private String senderName;

    @Column(nullable = false, length = 20)
    private String senderPhone;

    /** Null for a customer without email, and for the shipments created before this column. */
    private String senderEmail;

    @Embedded
    private Recipient recipient;

    @Embedded
    @AttributeOverride(name = "agencyId", column = @Column(name = "origin_agency_id", nullable = false))
    @AttributeOverride(name = "agencyName", column = @Column(name = "origin_agency_name", nullable = false, length = 100))
    @AttributeOverride(name = "cityCode", column = @Column(name = "origin_city_code", nullable = false, length = 10))
    private AgencySnapshot origin;

    @Embedded
    @AttributeOverride(name = "agencyId", column = @Column(name = "destination_agency_id", nullable = false))
    @AttributeOverride(name = "agencyName", column = @Column(name = "destination_agency_name", nullable = false, length = 100))
    @AttributeOverride(name = "cityCode", column = @Column(name = "destination_city_code", nullable = false, length = 10))
    private AgencySnapshot destination;

    @Embedded
    private Location location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private DeliveryMode deliveryMode;

    /** Only for a HOME delivery. */
    private String streetAddress;

    /** After a wrong address, until the dispatcher corrects it. */
    @Column(nullable = false)
    private boolean addressToCorrect;

    /** Null when the address was never corrected. */
    @Embedded
    private AddressCorrection addressCorrection;

    /** Failed home deliveries that count. */
    @Column(nullable = false)
    private int failedTries;

    /** A HOME parcel that the recipient will collect at the agency. */
    @Column(nullable = false)
    private boolean goesToAgency;

    /** Null when no home delivery failed. */
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private FailureReason lastFailureReason;

    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal weightKg;

    @Column(nullable = false)
    private int distanceKm;

    @Column(nullable = false)
    private LocalDate expectedDeliveryDate;

    @Embedded
    private Price price;

    /** Set when the shipment is canceled, so that new rates never change it. */
    @Column(precision = 10, scale = 2)
    private BigDecimal refundAmount;

    @Column(nullable = false, updatable = false)
    private UUID createdById;

    /** Set when the parcel becomes READY_TO_COLLECT. */
    private LocalDate lastDayToCollect;

    /** Null until the parcel is given back to the sender. */
    @Embedded
    private GivenBack givenBack;

    @Builder.Default
    @OneToMany(mappedBy = "shipment", cascade = CascadeType.ALL)
    private List<ShipmentStatusHistory> statusHistory = new ArrayList<>();

    private boolean isFromAgencyOf(Agent agent) {
        return origin.agencyId().equals(agent.agencyId());
    }

    public NextStep nextStep() {
        return givenBack == null
                ? nextStepAt(status, location)
                : NextStep.NONE;
    }

    /** The agency where the parcel must finally arrive, also while it is on the road. */
    public AgencySnapshot target() {
        return NextStep.targetOf(status, origin, destination);
    }

    /** The next step if the parcel on the road arrived at the warehouse of this city. */
    public NextStep nextStepAfterArrival(String cityCode) {
        return nextStepAt(statusAtWarehouse(), Location.atWarehouse(cityCode));
    }

    /** Only for a parcel with a failed home delivery. */
    public AfterFailure afterFailure() {
        if (lastFailureReason == FailureReason.REFUSED) {
            return AfterFailure.SENDER;
        }
        return goesToAgency ? AfterFailure.AGENCY : AfterFailure.TRY_AGAIN;
    }

    /** The agency where the parcel is, for the AGENCY location only. */
    public AgencySnapshot currentAgency() {
        return isAtOriginAgency() ? origin : destination;
    }

    public MoveReason moveReason() {
        return switch (status) {
            case RETURNING, RETURNED -> MoveReason.RETURN;
            case CANCELED -> MoveReason.CANCELED;
            default -> MoveReason.DELIVERY;
        };
    }

    public List<AgentAction> allowedActions(Agent agent, LocalDate today) {
        List<AgentAction> actions = new ArrayList<>();
        if (isCancelableBy(agent)) {
            actions.add(AgentAction.CANCEL);
        }
        if (isReadyAtAgencyOf(agent)) {
            actions.add(AgentAction.HAND_OVER);
            if (today.isAfter(lastDayToCollect)) {
                actions.add(AgentAction.SEND_BACK);
            }
            actions.add(AgentAction.ADD_CALL);
        }
        if (isFromAgencyOf(agent) && nextStep().type() == NextStepType.GIVE_BACK) {
            actions.add(AgentAction.GIVE_BACK);
        }
        return actions;
    }

    /** What the sender paid when he gave the parcel. */
    public CashAmount payment(CashType type) {
        return new CashAmount(type, price.total());
    }

    /** What the sender would get back now, empty when this agent cannot cancel. */
    public Optional<BigDecimal> cancelRefund(Agent agent, BigDecimal warehouseCancelFee) {
        return isCancelableBy(agent) ? Optional.of(refundNow(warehouseCancelFee)) : Optional.empty();
    }

    /** What is paid when the parcel is given back to the sender, empty when the parcel does not go back. */
    public Optional<CashAmount> settlement() {
        return switch (status) {
            case CANCELED -> Optional.of(new CashAmount(CashType.REFUND, refundAmount));
            case RETURNING, RETURNED -> Optional.of(new CashAmount(CashType.RETURN_FEE, price.returnFee()));
            default -> Optional.empty();
        };
    }

    /** Empty when the parcel does not go back, or when its sender canceled it. */
    public Optional<ReturnReason> returnReason() {
        return switch (status) {
            case RETURNING, RETURNED -> Optional.of(
                    lastFailureReason == FailureReason.REFUSED ? ReturnReason.REFUSED : ReturnReason.NOT_COLLECTED);
            default -> Optional.empty();
        };
    }

    public boolean isAtOriginAgency() {
        return location.isAgency(origin.agencyId());
    }

    /** Sets the first status. The parcel is at its origin agency. */
    public ShipmentStatusHistory start(Agent agent, Instant now) {
        location = Location.atAgency(origin);
        return record(null, ShipmentStatus.RECEIVED_AT_AGENCY, StatusChange.atAgency(origin, agent, now));
    }

    /** Sets the first status of a parcel collected at the home of its sender. The driver brings it to the warehouse. */
    public ShipmentStatusHistory startAtHome(Employee driver, Instant now) {
        location = Location.onRoad(origin.cityCode());
        return record(null, ShipmentStatus.CREATED, StatusChange.atHome(origin.cityCode(), driver, now, null));
    }

    /** @param refund what the agent saw: refused when the real refund changed meanwhile */
    public ShipmentStatusHistory cancel(BigDecimal refund, BigDecimal warehouseCancelFee, Agent agent, Instant now) {
        checkOriginAgency(agent);
        if (location.type() == LocationType.ON_ROAD) {
            throw new InvalidStatusTransitionException("The parcel is on the road");
        }
        checkTransitionTo(ShipmentStatus.CANCELED);
        BigDecimal realRefund = refundNow(warehouseCancelFee);
        WrongAmountException.throwIfDifferent(refund, realRefund);
        refundAmount = realRefund;
        return moveTo(ShipmentStatus.CANCELED, StatusChange.atAgency(origin, agent, now));
    }

    public void leaveOnRound() {
        location = Location.onRoad(location.cityCode());
    }

    /** The history line is empty when only the location changes. */
    public Optional<ShipmentStatusHistory> leaveOnTrip(String destinationCityCode, Employee employee, Instant now) {
        location = Location.onRoad(destinationCityCode);
        return changeStatus(status.onTrip(), StatusChange.onRoad(destinationCityCode, employee, now));
    }

    /** The history line is empty when only the location changes. */
    public Optional<ShipmentStatusHistory> arriveAtWarehouse(String cityCode, Employee employee, Instant now) {
        location = Location.atWarehouse(cityCode);
        return changeStatus(statusAtWarehouse(), StatusChange.atWarehouse(cityCode, employee, now));
    }

    /** The history line is empty when only the location changes. */
    public Optional<ShipmentStatusHistory> arriveAtAgency(AgencySnapshot agency, LocalDate lastDay,
                                                          Employee employee, Instant now) {
        location = Location.atAgency(agency);
        Optional<ShipmentStatusHistory> line =
                changeStatus(status.atTargetAgency(), StatusChange.atAgency(agency, employee, now));
        if (status == ShipmentStatus.READY_TO_COLLECT) {
            lastDayToCollect = lastDay;
        }
        return line;
    }

    public ShipmentStatusHistory leaveForDelivery(Employee driver, Instant now) {
        location = Location.onRoad(location.cityCode());
        return moveTo(ShipmentStatus.OUT_FOR_DELIVERY, StatusChange.onRoad(location.cityCode(), driver, now));
    }

    public ShipmentStatusHistory deliverAtHome(Employee driver, Instant now) {
        location = Location.atHome(location.cityCode());
        return moveTo(ShipmentStatus.DELIVERED, StatusChange.atHome(location.cityCode(), driver, now, null));
    }

    /** The driver keeps the parcel until the dispatcher confirms it at the warehouse. */
    public ShipmentStatusHistory failDelivery(FailureReason reason, int maxTries, LocalDate nextWorkingDay,
                                              Employee driver, Instant now) {
        ShipmentStatusHistory line = moveTo(ShipmentStatus.DELIVERY_FAILED,
                StatusChange.atHome(location.cityCode(), driver, now, reason));
        lastFailureReason = reason;
        if (reason.isCountedAsTry()) {
            failedTries++;
        }
        goesToAgency = reason == FailureReason.PREFERS_AGENCY || failedTries >= maxTries;
        addressToCorrect = reason == FailureReason.WRONG_ADDRESS && !goesToAgency;
        if (reason != FailureReason.REFUSED) {
            expectedDeliveryDate = nextWorkingDay;
        }
        return line;
    }

    public void correctAddress(String newStreetAddress, Dispatcher dispatcher, Instant now) {
        if (!destination.cityCode().equals(dispatcher.cityCode())) {
            throw new AccessDeniedException("The recipient is in another city");
        }
        if (!addressToCorrect) {
            throw new ShipmentConflictException("The address of this parcel is not to correct");
        }
        streetAddress = newStreetAddress;
        addressToCorrect = false;
        addressCorrection = new AddressCorrection(now, dispatcher.id(), dispatcher.name());
    }

    public ShipmentStatusHistory handOver(Agent agent, Instant now) {
        checkReadyAtAgencyOf(agent);
        return moveTo(ShipmentStatus.DELIVERED, StatusChange.atAgency(destination, agent, now));
    }

    public ShipmentStatusHistory sendBack(Agent agent, LocalDate today, Instant now) {
        checkReadyAtAgencyOf(agent);
        if (!today.isAfter(lastDayToCollect)) {
            throw new InvalidStatusTransitionException("The recipient can collect the parcel until " + lastDayToCollect);
        }
        return moveTo(ShipmentStatus.RETURNING, StatusChange.atAgency(destination, agent, now));
    }

    /**
     * The status does not change.
     *
     * @param amount what the agent saw
     * @return what is really paid
     */
    public CashAmount giveBack(BigDecimal amount, Agent agent, Instant now) {
        checkOriginAgency(agent);
        if (nextStep().type() != NextStepType.GIVE_BACK) {
            throw new InvalidStatusTransitionException("The parcel cannot be given back to the sender now");
        }
        CashAmount settlement = settlement().orElseThrow();
        WrongAmountException.throwIfDifferent(amount, settlement.amount());
        givenBack = new GivenBack(now, agent.id(), agent.name());
        return settlement;
    }

    public void checkReadyAtAgencyOf(Agent agent) {
        if (status != ShipmentStatus.READY_TO_COLLECT) {
            throw new InvalidStatusTransitionException("The parcel is not ready to collect");
        }
        if (!isReadyAtAgencyOf(agent)) {
            throw new AccessDeniedException("The parcel is in another agency");
        }
    }

    private void checkOriginAgency(Agent agent) {
        if (!isFromAgencyOf(agent)) {
            throw new AccessDeniedException("Reserved for the agents of the origin agency");
        }
    }

    private boolean isCancelableBy(Agent agent) {
        return isFromAgencyOf(agent)
                && location.type() != LocationType.ON_ROAD
                && status.canTransitionTo(ShipmentStatus.CANCELED);
    }

    private BigDecimal refundNow(BigDecimal warehouseCancelFee) {
        return location.type() == LocationType.WAREHOUSE
                ? price.refundAtWarehouse(warehouseCancelFee)
                : price.total();
    }

    private boolean isReadyAtAgencyOf(Agent agent) {
        return status == ShipmentStatus.READY_TO_COLLECT && location.isAgency(agent.agencyId());
    }

    private NextStep nextStepAt(ShipmentStatus atStatus, Location atLocation) {
        return NextStep.of(atStatus, atLocation, deliveryMode, goesToAgency, origin, destination);
    }

    /** A refused parcel goes back to its sender. */
    private ShipmentStatus statusAtWarehouse() {
        boolean refused = status == ShipmentStatus.DELIVERY_FAILED && lastFailureReason == FailureReason.REFUSED;
        return refused ? ShipmentStatus.RETURNING : status.atWarehouse();
    }

    private Optional<ShipmentStatusHistory> changeStatus(ShipmentStatus next, StatusChange change) {
        return next == status ? Optional.empty() : Optional.of(moveTo(next, change));
    }

    private ShipmentStatusHistory moveTo(ShipmentStatus next, StatusChange change) {
        checkTransitionTo(next);
        return record(status, next, change);
    }

    private void checkTransitionTo(ShipmentStatus next) {
        if (!status.canTransitionTo(next)) {
            throw new InvalidStatusTransitionException("Invalid status transition: " + status + " -> " + next);
        }
    }

    private ShipmentStatusHistory record(ShipmentStatus previous, ShipmentStatus next, StatusChange change) {
        status = next;
        ShipmentStatusHistory line = new ShipmentStatusHistory(this, previous, next, change);
        statusHistory.add(line);
        return line;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
