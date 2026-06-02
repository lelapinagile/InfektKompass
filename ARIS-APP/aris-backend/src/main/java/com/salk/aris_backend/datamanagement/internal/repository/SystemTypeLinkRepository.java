package com.salk.aris_backend.datamanagement.internal.repository;

import com.salk.aris_backend.datamanagement.internal.entity.System;
import com.salk.aris_backend.datamanagement.internal.entity.TypeSystemLink;
import com.salk.aris_backend.datamanagement.internal.entity.Type;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SystemTypeLinkRepository extends JpaRepository<TypeSystemLink, Long> {
    List<TypeSystemLink> findByType(Type type);
    List<TypeSystemLink> findBySystem(System system);
    Optional<TypeSystemLink> findBySystemAndType(System system, Type type);
}

