package com.TrackFlow.network.repositories;

import com.TrackFlow.network.entities.Region;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RegionRepository extends JpaRepository<Region, UUID> {
    List<Region> findAllByOrderByCode();
    Optional<Region> findByCode(String code);
    boolean existsByCode(String code);
}
