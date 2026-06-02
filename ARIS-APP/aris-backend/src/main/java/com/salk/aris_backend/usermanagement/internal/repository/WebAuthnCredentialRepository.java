package com.salk.aris_backend.usermanagement.internal.repository;

import com.salk.aris_backend.usermanagement.internal.entity.WebAuthnCredential;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WebAuthnCredentialRepository extends JpaRepository<WebAuthnCredential, Long> {

    List<WebAuthnCredential> findAllByUser_UserId(Long userId);

    Optional<WebAuthnCredential> findByCredentialId(String credentialId);

    boolean existsByCredentialId(String credentialId);

    void deleteByCredentialId(String credentialId);
}

