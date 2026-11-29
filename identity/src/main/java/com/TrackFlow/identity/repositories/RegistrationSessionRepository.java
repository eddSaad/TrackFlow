package com.TrackFlow.identity.repositories;

import com.TrackFlow.identity.entities.RegistrationSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface RegistrationSessionRepository extends JpaRepository<RegistrationSession, UUID> {
}