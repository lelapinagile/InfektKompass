package com.salk.aris_backend.report.internal.repository;

import com.salk.aris_backend.report.internal.entity.ReportTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ReportTemplateRepository
        extends JpaRepository<ReportTemplate, Long>, JpaSpecificationExecutor<ReportTemplate> {

    boolean existsByDisplayNameAndCustomFalse(String displayName);
}
