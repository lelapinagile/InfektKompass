package com.salk.aris_backend.datamanagement.internal.repository;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.CategoryRestrictor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoryRestrictorRepository extends JpaRepository<CategoryRestrictor, Long>, JpaSpecificationExecutor<CategoryRestrictor> {
}

