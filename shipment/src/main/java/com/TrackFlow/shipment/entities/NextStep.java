package com.TrackFlow.shipment.entities;

import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.entities.enums.NextStepType;
import com.TrackFlow.shipment.entities.enums.ShipmentStatus;

/** What must happen next to a parcel, and the agency where it must finally arrive. No target when there is no step. */
public record NextStep(NextStepType type, AgencySnapshot target) {

    public static final NextStep NONE = new NextStep(NextStepType.NONE, null);

    public static NextStep of(ShipmentStatus status, Location location, DeliveryMode mode, boolean goesToAgency,
                              AgencySnapshot origin, AgencySnapshot destination) {
        AgencySnapshot target = targetOf(status, origin, destination);
        NextStepType type = switch (location.type()) {
            case ON_ROAD, HOME -> NextStepType.NONE;
            case AGENCY -> atAgency(status, location.isAgency(target.agencyId()));
            case WAREHOUSE -> atWarehouse(status, mode == DeliveryMode.HOME && !goesToAgency,
                    location.cityCode().equals(target.cityCode()));
        };
        return type == NextStepType.NONE ? NONE : new NextStep(type, target);
    }

    /** The agency where the parcel must finally arrive, wherever it is now. */
    public static AgencySnapshot targetOf(ShipmentStatus status, AgencySnapshot origin, AgencySnapshot destination) {
        return goesBack(status) ? origin : destination;
    }

    private static NextStepType atAgency(ShipmentStatus status, boolean atTarget) {
        return switch (status) {
            case RECEIVED_AT_AGENCY -> NextStepType.TO_WAREHOUSE;
            case RETURNING -> atTarget ? NextStepType.NONE : NextStepType.TO_WAREHOUSE;
            case READY_TO_COLLECT -> atTarget ? NextStepType.COLLECT : NextStepType.NONE;
            case RETURNED, CANCELED -> atTarget ? NextStepType.GIVE_BACK : NextStepType.NONE;
            default -> NextStepType.NONE;
        };
    }

    private static NextStepType atWarehouse(ShipmentStatus status, boolean toHome, boolean inTargetCity) {
        if (status == ShipmentStatus.DELIVERED) {
            return NextStepType.NONE;
        }
        if (!inTargetCity) {
            return NextStepType.TRIP;
        }
        return toHome && !goesBack(status) ? NextStepType.HOME_DELIVERY : NextStepType.ROUND;
    }

    private static boolean goesBack(ShipmentStatus status) {
        return switch (status) {
            case RETURNING, RETURNED, CANCELED -> true;
            default -> false;
        };
    }
}
