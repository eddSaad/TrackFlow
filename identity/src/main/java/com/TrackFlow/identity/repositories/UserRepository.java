package com.TrackFlow.identity.repositories;

import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.entities.enums.IdType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.TrackFlow.identity.entities.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmail(String email);

    Optional<User> findByIdTypeAndIdNumber(IdType idType, String IdNumber);

    boolean existsByEmail(String email);

    boolean existsByIdTypeAndIdNumber(IdType idType, @NotBlank @Size(max = 20) String IdNumber);

    boolean existsByRole(Role role);
}
