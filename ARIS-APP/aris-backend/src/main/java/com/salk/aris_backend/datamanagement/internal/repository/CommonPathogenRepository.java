package com.salk.aris_backend.datamanagement.internal.repository;

import com.salk.aris_backend.datamanagement.internal.entity.CommonPathogen;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface CommonPathogenRepository extends JpaRepository<CommonPathogen, Long>, JpaSpecificationExecutor<CommonPathogen> {
    java.util.Optional<CommonPathogen> findByName(String name);
}


