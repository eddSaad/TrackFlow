package com.TrackFlow.network.repositories;

import com.TrackFlow.network.entities.Warehouse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface WarehouseRepository extends JpaRepository<Warehouse, UUID> {
    long countByCityCode(String cityCode);
}
