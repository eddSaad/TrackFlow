package com.TrackFlow.shipment.security;

import java.util.UUID;

/** Who moves a parcel or changes its status. */
public interface Employee {

    UUID id();

    String name();
}
