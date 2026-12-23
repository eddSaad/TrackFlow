package com.TrackFlow.network.repositories;

import com.TrackFlow.network.entities.Agency;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.UUID;

public interface AgencyRepository extends JpaRepository<Agency, UUID>, JpaSpecificationExecutor<Agency> {
    @Override
    @EntityGraph(attributePaths = "city")
    List<Agency> findAll(Specification<Agency> specification, Sort sort);

    boolean existsByCode(String code);
    boolean existsByCityCodeAndNameIgnoreCase(String cityCode, String name);
    boolean existsByCityCodeAndNameIgnoreCaseAndIdNot(String cityCode, String name, UUID id);
}
