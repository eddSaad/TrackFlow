package com.TrackFlow.network.services.implementations;

import com.TrackFlow.network.entities.City;
import com.TrackFlow.network.entities.Warehouse;
import com.TrackFlow.network.repositories.CityRepository;
import com.TrackFlow.network.repositories.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * The only place that saves a new city, so that none exists without its warehouse.
 */
@Component
@RequiredArgsConstructor
public class CityCreator {

    private final CityRepository cityRepository;
    private final WarehouseRepository warehouseRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public City create(City city) {
        City saved = cityRepository.save(city);
        warehouseRepository.save(new Warehouse(saved));
        return saved;
    }
}
