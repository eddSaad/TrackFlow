package com.TrackFlow.shipment.transport;

import com.TrackFlow.shipment.entities.Shipment;
import com.TrackFlow.shipment.entities.enums.LocationType;
import com.TrackFlow.shipment.entities.enums.NextStepType;
import com.TrackFlow.shipment.repositories.ShipmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/** The parcels of a city that wait for a transport now. */
@Component
@RequiredArgsConstructor
public class WaitingParcels {

    private final ShipmentRepository shipmentRepository;

    /** The parcels in the warehouse with this next step. */
    public List<Shipment> inWarehouse(String cityCode, NextStepType step) {
        return with(step, shipmentRepository
                .findByLocationTypeAndLocationCityCodeOrderByTrackingNumber(LocationType.WAREHOUSE, cityCode));
    }

    /** The parcels that the agencies must give to a round. */
    public List<Shipment> inAgencies(String cityCode) {
        return with(NextStepType.TO_WAREHOUSE, shipmentRepository.findGivableInCity(cityCode));
    }

    private List<Shipment> with(NextStepType step, List<Shipment> parcels) {
        return parcels.stream().filter(parcel -> parcel.nextStep().type() == step).toList();
    }
}
