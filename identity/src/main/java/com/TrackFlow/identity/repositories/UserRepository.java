package com.TrackFlow.identity.repositories;

import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.entities.enums.IdType;
import com.TrackFlow.identity.entities.enums.Role;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID>, JpaSpecificationExecutor<User> {

    Optional<User> findByEmail(String email);

    /** Locked, so that simultaneous codes and tries are all counted. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findWithLockByEmail(String email);

    Optional<User> findByIdAndRoleIn(UUID id, Collection<Role> roles);

    @Override
    @EntityGraph(attributePaths = "customer")
    Page<User> findAll(Specification<User> specification, Pageable pageable);

    boolean existsByEmail(String email);

    boolean existsByIdTypeAndIdNumber(IdType idType, String idNumber);

    boolean existsByRole(Role role);
}
