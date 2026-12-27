package com.TrackFlow.notification.events;

import com.TrackFlow.notification.exceptions.InvalidEventException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** Reads the JSON here and not in a Kafka deserializer: a refused event goes unchanged to the dead-letter topic. */
@Component
@RequiredArgsConstructor
public class ShipmentEventReader {

    private final JsonMapper jsonMapper;
    private final Validator validator;

    public ShipmentStatusChangedEvent read(String json) {
        ShipmentStatusChangedEvent event = parse(json);
        if (event == null || !validator.validate(event).isEmpty()) {
            throw new InvalidEventException("missing value");
        }
        return event;
    }

    private ShipmentStatusChangedEvent parse(String json) {
        try {
            return jsonMapper.readValue(json, ShipmentStatusChangedEvent.class);
        } catch (JacksonException e) {
            // Without the cause, because its message can contain values of the event
            throw new InvalidEventException("unreadable event");
        }
    }
}
