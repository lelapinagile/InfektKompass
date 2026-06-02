package com.salk.aris_backend.report.internal;

import com.salk.aris_backend.report.internal.entity.ReportTemplate;
import com.salk.aris_backend.report.internal.repository.ReportTemplateRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StreamUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Inserts bundled system report templates from {@code classpath:templates/reports/} on startup.
 * Templates inserted here have {@code custom = false} and are skipped if already present.
 */
@Order(10)
@Component
public class ReportTemplateDataInserter implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(ReportTemplateDataInserter.class);

    record SystemTemplate(String resource, String displayName, String description, List<String> entityTypes) {}

    private static final List<SystemTemplate> SYSTEM_TEMPLATES = List.of(
        new SystemTemplate(
            "classpath:templates/reports/anti_infective_report.html",
            "Anti-Infective Report",
            "Clinical anti-infective drug report with unit doses, routes, and dosing comments.",
            List.of("ANTI_INFECTIVES")
        ),
        new SystemTemplate(
            "classpath:templates/reports/combined_clinical_report.html",
            "Combined Clinical Report",
            "Comprehensive clinical summary covering all entity types.",
            List.of("ANTI_INFECTIVES", "PATHOGENS", "EVENTS", "MED_DOSES", "ROUTES",
                    "SYSTEMS", "TYPES", "UNIT_DOSES", "CATEGORY_RESTRICTORS",
                    "USERS", "USER_ROLES", "ROLES", "PERMISSIONS", "DEPARTMENTS")
        ),
        new SystemTemplate(
            "classpath:templates/reports/pathogen_report.html",
            "Pathogen Report",
            "Overview of common pathogens, organ systems, and event types.",
            List.of("PATHOGENS", "SYSTEMS", "EVENTS")
        ),
        new SystemTemplate(
            "classpath:templates/reports/drug_reference_report.html",
            "Drug Reference Report",
            "Drug reference covering unit doses, administration routes, med doses, and category restrictors.",
            List.of("UNIT_DOSES", "ROUTES", "MED_DOSES", "CATEGORY_RESTRICTORS")
        ),
        new SystemTemplate(
            "classpath:templates/reports/access_management_report.html",
            "Access Management Report",
            "User access summary including users, role assignments, roles, permissions, and departments.",
            List.of("USERS", "USER_ROLES", "ROLES", "PERMISSIONS", "DEPARTMENTS")
        ),
        new SystemTemplate(
            "classpath:templates/reports/type_report.html",
            "Type Report",
            "Treatments grouped by type with associated med doses, ranks, durations, and comments.",
            List.of("TYPES")
        ),
        new SystemTemplate(
            "classpath:templates/reports/pathogen_type_mapping_report.html",
            "Pathogen — Type Mapping Report",
            "Each common pathogen with its associated infection types, including diagnosis, duration, and comment.",
            List.of("PATHOGENS")
        )
    );

    private final ReportTemplateRepository repository;
    private final ResourceLoader resourceLoader;

    public ReportTemplateDataInserter(ReportTemplateRepository repository, ResourceLoader resourceLoader) {
        this.repository = repository;
        this.resourceLoader = resourceLoader;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        for (SystemTemplate meta : SYSTEM_TEMPLATES) {
            if (repository.existsByDisplayNameAndCustomFalse(meta.displayName())) {
                continue;
            }
            var resource = resourceLoader.getResource(meta.resource());
            String content = StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);

            ReportTemplate template = new ReportTemplate();
            template.setDisplayName(meta.displayName());
            template.setDescription(meta.description());
            template.setEntityTypes(meta.entityTypes());
            template.setContent(content);
            template.setCustom(false);
            repository.save(template);
            log.info("Inserted system report template: {}", meta.displayName());
        }
    }
}
