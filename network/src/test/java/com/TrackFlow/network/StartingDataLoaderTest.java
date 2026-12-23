package com.TrackFlow.network;

import com.TrackFlow.network.entities.City;
import com.TrackFlow.network.repositories.AgencyRepository;
import com.TrackFlow.network.repositories.CityRepository;
import com.TrackFlow.network.repositories.RegionRepository;
import com.TrackFlow.network.repositories.WarehouseRepository;
import com.TrackFlow.network.seed.StartingDataLoader;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;

import static org.assertj.core.api.Assertions.assertThat;

class StartingDataLoaderTest extends NetworkIntegrationTest {

    @Autowired
    private StartingDataLoader loader;
    @Autowired
    private RegionRepository regionRepository;
    @Autowired
    private CityRepository cityRepository;
    @Autowired
    private WarehouseRepository warehouseRepository;
    @Autowired
    private AgencyRepository agencyRepository;

    @Test
    void startingData_isComplete() {
        assertStartingCounts();
        assertThat(cityRepository.findAll()).extracting(City::getCode)
                .allSatisfy(code -> assertThat(warehouseRepository.countByCityCode(code)).isEqualTo(1));
    }

    @Test
    void secondRun_addsNothing() throws Exception {
        loader.run(new DefaultApplicationArguments());

        assertStartingCounts();
    }

    private void assertStartingCounts() {
        assertThat(regionRepository.count()).isEqualTo(12);
        assertThat(cityRepository.count()).isEqualTo(36);
        assertThat(warehouseRepository.count()).isEqualTo(36);
        assertThat(agencyRepository.count()).isEqualTo(41);
    }
}
