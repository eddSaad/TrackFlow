package com.TrackFlow.shipment;

import com.TrackFlow.shipment.dtos.entitiesDTO.CustomerDTO;
import com.TrackFlow.shipment.entities.enums.IdType;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class CustomerDTOTest {

    @ParameterizedTest(name = "{0}: valid = {1}")
    @CsvSource({
            "+212600000002, true",
            "0600000002, true",
            "06 00 00 00 02, false",
            "0600, false",
            "not-a-phone, false"
    })
    void phone_followsTheSamePatternAsUserAccounts(String phone, boolean valid) {
        CustomerDTO customer = new CustomerDTO(IdType.CIN, "CL200001", "Omar", "Client", phone, "client@example.com");

        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            assertThat(factory.getValidator().validate(customer).isEmpty()).isEqualTo(valid);
        }
    }
}
