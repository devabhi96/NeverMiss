package com.nevermiss.google;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ConnectedAccountRepository extends JpaRepository<ConnectedAccount, UUID> {

    List<ConnectedAccount> findByUserId(UUID userId);

    Optional<ConnectedAccount> findByIdAndUserId(UUID id, UUID userId);
}
