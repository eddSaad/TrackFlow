package com.TrackFlow.payment.events;

import com.TrackFlow.payment.exceptions.InvalidEventException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.util.stream.Collectors;

/** Reads the JSON here and not in a Kafka deserializer: a refused event goes unchanged to the dead-letter topic. */
@Component
@RequiredArgsConstructor
public class CashEventReader {

    private final JsonMapper jsonMapper;
    private final Validator validator;

    public CashEvent read(String json) {
        CashEvent event = parse(json);
        if (event == null) {
            throw new InvalidEventException("empty event");
        }
        String problems = validator.validate(event).stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .sorted()
                .collect(Collectors.joining(", "));
        if (!problems.isEmpty()) {
            throw new InvalidEventException(problems);
        }
        return event;
    }

    private CashEvent parse(String json) {
        try {
            return jsonMapper.readValue(json, CashEvent.class);
        } catch (JacksonException e) {
            // Without the cause, because its message can contain values of the event
            throw new InvalidEventException("unreadable event");
        }
    }
}
