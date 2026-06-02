package com.salk.aris_backend.usermanagement.internal.repository;

import com.salk.aris_backend.usermanagement.internal.entity.RememberMeToken;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RememberMeTokenRepository extends JpaRepository<RememberMeToken, String> {
    Optional<RememberMeToken> findByUsername(String username);
    @Transactional
    void deleteByUsername(String username);
}

