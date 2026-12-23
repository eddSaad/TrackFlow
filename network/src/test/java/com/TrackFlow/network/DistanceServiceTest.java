package com.TrackFlow.network;

import com.TrackFlow.network.exceptions.ResourceNotFoundException;
import com.TrackFlow.network.services.interfaces.DistanceService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DistanceServiceTest extends NetworkIntegrationTest {

    @Autowired
    private DistanceService distanceService;

    @ParameterizedTest(name = "{0} - {1}: {2} to {3} km")
    @CsvSource({
            "MAR, MAR, 0, 0",
            "MAR, SAF, 170, 190",
            "MAR, CAS, 270, 300",
            "MAR, DAK, 1480, 1580"
    })
    void distance_isInExpectedRange_inBothDirections(String from, String to, long min, long max) {
        long km = distanceService.getDistance(from, to).km();

        assertThat(km).isBetween(min, max);
        assertThat(distanceService.getDistance(to, from).km()).isEqualTo(km);
    }

    @Test
    void distance_withUnknownCity_isRefused() {
        assertThatThrownBy(() -> distanceService.getDistance("MAR", "XXX"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
