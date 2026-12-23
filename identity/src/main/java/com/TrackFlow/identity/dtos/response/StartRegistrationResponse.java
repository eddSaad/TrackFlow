package com.TrackFlow.identity.dtos.response;

import java.util.List;
import java.util.UUID;

public record StartRegistrationResponse(
        boolean customerFound,
        UUID registrationId,
        List<ContactOption> contactOptions
) {
    public static StartRegistrationResponse notFound() {
        return new StartRegistrationResponse(false, null, List.of());
    }

    /** The code is sent by email, so an agent must first add one to the customer. */
    public static StartRegistrationResponse withoutEmail() {
        return new StartRegistrationResponse(true, null, List.of());
    }
}