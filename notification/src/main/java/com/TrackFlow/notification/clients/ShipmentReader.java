package com.TrackFlow.notification.clients;

import com.TrackFlow.notification.dtos.clients.ShipmentEmailData;
import com.TrackFlow.notification.exceptions.ShipmentNotFoundException;
import com.TrackFlow.notification.exceptions.ShipmentServiceUnavailableException;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Reads a shipment, and tells an error that can end alone from the others. */
@Component
@RequiredArgsConstructor
public class ShipmentReader {

    private final ShipmentClient shipmentClient;

    public ShipmentEmailData read(String trackingNumber) {
        try {
            return shipmentClient.getEmailData(trackingNumber);
        } catch (FeignException.NotFound e) {
            throw new ShipmentNotFoundException(trackingNumber);
        } catch (FeignException e) {
            if (isUnavailable(e.status())) {
                throw new ShipmentServiceUnavailableException();
            }
            throw e;
        }
    }

    // Feign reports a negative status when no HTTP response was received.
    // Shipment answers 503 when the network service is unavailable.
    private static boolean isUnavailable(int status) {
        return status < 0
                || status == HttpStatus.SERVICE_UNAVAILABLE.value()
                || status == HttpStatus.GATEWAY_TIMEOUT.value();
    }
}
