package com.TrackFlow.network.repositories;

import com.TrackFlow.network.entities.City;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CityRepository extends JpaRepository<City, UUID> {
    @EntityGraph(attributePaths = "region")
    List<City> findAllByOrderByNameFr();

    @EntityGraph(attributePaths = "region")
    List<City> findByRegionCodeOrderByNameFr(String regionCode);

    Optional<City> findByCode(String code);
    boolean existsByCode(String code);
}
