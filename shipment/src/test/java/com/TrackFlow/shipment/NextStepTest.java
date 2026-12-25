package com.TrackFlow.shipment;

import com.TrackFlow.shipment.entities.AgencySnapshot;
import com.TrackFlow.shipment.entities.Location;
import com.TrackFlow.shipment.entities.NextStep;
import com.TrackFlow.shipment.entities.enums.DeliveryMode;
import com.TrackFlow.shipment.entities.enums.NextStepType;
import com.TrackFlow.shipment.entities.enums.ShipmentStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class NextStepTest {

    private static final AgencySnapshot GUELIZ = new AgencySnapshot(UUID.randomUUID(), "Guéliz", "MAR");
    private static final AgencySnapshot DAOUDIATE = new AgencySnapshot(UUID.randomUUID(), "Daoudiate", "MAR");
    private static final AgencySnapshot MAARIF = new AgencySnapshot(UUID.randomUUID(), "Maârif", "CAS");

    /** Every parcel leaves from Guéliz. The last column is the agency where it must finally arrive. */
    @ParameterizedTest(name = "{0} at {1}, {2} to {3}: {4} to {5}")
    @CsvSource(nullValues = "-", value = {
            // At an agency, between two cities
            "RECEIVED_AT_AGENCY, GUELIZ, AGENCY, MAARIF, TO_WAREHOUSE, MAARIF",
            "RECEIVED_AT_AGENCY, GUELIZ, HOME, MAARIF, TO_WAREHOUSE, MAARIF",
            "READY_TO_COLLECT, MAARIF, AGENCY, MAARIF, COLLECT, MAARIF",
            "RETURNING, MAARIF, AGENCY, MAARIF, TO_WAREHOUSE, GUELIZ",
            "RETURNED, GUELIZ, AGENCY, MAARIF, GIVE_BACK, GUELIZ",
            "CANCELED, GUELIZ, AGENCY, MAARIF, GIVE_BACK, GUELIZ",
            "DELIVERED, MAARIF, AGENCY, MAARIF, NONE, -",
            // At an agency, in the same city
            "RECEIVED_AT_AGENCY, GUELIZ, AGENCY, DAOUDIATE, TO_WAREHOUSE, DAOUDIATE",
            "READY_TO_COLLECT, DAOUDIATE, AGENCY, DAOUDIATE, COLLECT, DAOUDIATE",
            "RETURNING, DAOUDIATE, AGENCY, DAOUDIATE, TO_WAREHOUSE, GUELIZ",
            "RETURNED, GUELIZ, AGENCY, DAOUDIATE, GIVE_BACK, GUELIZ",
            // At a warehouse, between two cities
            "AT_ORIGIN_WAREHOUSE, MAR, AGENCY, MAARIF, TRIP, MAARIF",
            "AT_ORIGIN_WAREHOUSE, MAR, HOME, MAARIF, TRIP, MAARIF",
            "AT_DESTINATION_WAREHOUSE, CAS, AGENCY, MAARIF, ROUND, MAARIF",
            "AT_DESTINATION_WAREHOUSE, CAS, HOME, MAARIF, HOME_DELIVERY, MAARIF",
            "RETURNING, CAS, AGENCY, MAARIF, TRIP, GUELIZ",
            "RETURNING, MAR, AGENCY, MAARIF, ROUND, GUELIZ",
            "RETURNING, MAR, HOME, MAARIF, ROUND, GUELIZ",
            "CANCELED, MAR, AGENCY, MAARIF, ROUND, GUELIZ",
            "CANCELED, MAR, HOME, MAARIF, ROUND, GUELIZ",
            // At a warehouse, in the same city
            "AT_ORIGIN_WAREHOUSE, MAR, AGENCY, DAOUDIATE, ROUND, DAOUDIATE",
            "AT_ORIGIN_WAREHOUSE, MAR, HOME, DAOUDIATE, HOME_DELIVERY, DAOUDIATE",
            "RETURNING, MAR, AGENCY, DAOUDIATE, ROUND, GUELIZ"
    })
    void nextStep_dependsOnTheStatusAndThePlace(ShipmentStatus status, String place, DeliveryMode mode,
                                                String destination, NextStepType expected, String target) {
        Location location = place.length() == 3 ? Location.atWarehouse(place) : Location.atAgency(agency(place));

        NextStep step = NextStep.of(status, location, mode, false, GUELIZ, agency(destination));

        assertThat(step).isEqualTo(new NextStep(expected, target == null ? null : agency(target)));
    }

    /** Only the home delivery is replaced by a round to the destination agency. */
    @ParameterizedTest(name = "{0} at {1} to {2}: {3} to {4}")
    @CsvSource({
            "AT_ORIGIN_WAREHOUSE, MAR, MAARIF, TRIP, MAARIF",
            "AT_DESTINATION_WAREHOUSE, CAS, MAARIF, ROUND, MAARIF",
            "AT_DESTINATION_WAREHOUSE, MAR, DAOUDIATE, ROUND, DAOUDIATE",
            "RETURNING, CAS, MAARIF, TRIP, GUELIZ"
    })
    void homeParcelThatGoesToTheAgency(ShipmentStatus status, String city, String destination,
                                       NextStepType expected, String target) {
        NextStep step = NextStep.of(
                status, Location.atWarehouse(city), DeliveryMode.HOME, true, GUELIZ, agency(destination));

        assertThat(step).isEqualTo(new NextStep(expected, agency(target)));
    }

    @Test
    void nothingToDo_atTheAddressOfTheRecipient() {
        assertThat(NextStep.of(ShipmentStatus.DELIVERED, Location.atHome("CAS"), DeliveryMode.HOME, false,
                GUELIZ, MAARIF)).isEqualTo(NextStep.NONE);
    }

    @ParameterizedTest
    @EnumSource(ShipmentStatus.class)
    void nothingToDo_onTheRoad(ShipmentStatus status) {
        assertThat(NextStep.of(status, Location.onRoad("CAS"), DeliveryMode.AGENCY, false, GUELIZ, MAARIF))
                .isEqualTo(NextStep.NONE);
    }

    @ParameterizedTest
    @EnumSource(ShipmentStatus.class)
    void target_isTheOriginAgencyOnlyForAParcelThatGoesBack(ShipmentStatus status) {
        boolean goesBack = Set.of(ShipmentStatus.RETURNING, ShipmentStatus.RETURNED, ShipmentStatus.CANCELED)
                .contains(status);

        assertThat(NextStep.targetOf(status, GUELIZ, MAARIF)).isEqualTo(goesBack ? GUELIZ : MAARIF);
    }

    private static AgencySnapshot agency(String name) {
        return switch (name) {
            case "GUELIZ" -> GUELIZ;
            case "DAOUDIATE" -> DAOUDIATE;
            default -> MAARIF;
        };
    }
}
