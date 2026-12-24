package com.TrackFlow.shipment.dtos.requests;

import com.TrackFlow.shipment.entities.Recipient;
import com.TrackFlow.shipment.validation.Phone;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecipientRequest(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Phone String phone,
        @Email @Size(max = 255) String email
) {
    public RecipientRequest {
        email = email == null || email.isBlank() ? null : email.trim();
    }

    public Recipient toRecipient() {
        return new Recipient(name.trim(), phone, email);
    }
}
