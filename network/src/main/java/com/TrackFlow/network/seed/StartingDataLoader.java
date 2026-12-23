package com.TrackFlow.network.seed;

import com.TrackFlow.network.entities.Agency;
import com.TrackFlow.network.entities.City;
import com.TrackFlow.network.entities.Region;
import com.TrackFlow.network.repositories.AgencyRepository;
import com.TrackFlow.network.repositories.RegionRepository;
import com.TrackFlow.network.services.implementations.CityCreator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;

/**
 * Fills an empty database with the regions, cities and agencies of data/network.json.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StartingDataLoader implements ApplicationRunner {

    private static final String DATA_FILE = "data/network.json";

    private final RegionRepository regionRepository;
    private final AgencyRepository agencyRepository;
    private final CityCreator cityCreator;
    private final JsonMapper jsonMapper;

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        if (regionRepository.count() > 0) {
            log.debug("Starting data already present");
            return;
        }
        RegionSeed[] regions = readRegions();
        for (RegionSeed region : regions) {
            insert(region);
        }
        log.info("Starting data inserted: {} regions", regions.length);
    }

    private RegionSeed[] readRegions() throws IOException {
        try (InputStream input = new ClassPathResource(DATA_FILE).getInputStream()) {
            return jsonMapper.readValue(input, RegionSeed[].class);
        }
    }

    private void insert(RegionSeed seed) {
        Region region = regionRepository.save(new Region(seed.code(), seed.nameFr(), seed.nameAr()));
        for (RegionSeed.CitySeed citySeed : seed.cities()) {
            City city = cityCreator.create(new City(citySeed.code(), citySeed.nameFr(), citySeed.nameAr(),
                    region, citySeed.latitude(), citySeed.longitude()));
            agencyRepository.saveAll(citySeed.agencies().stream()
                    .map(agency -> new Agency(agency.code(), agency.name(), city, agency.address(), agency.phone()))
                    .toList());
        }
    }
}
