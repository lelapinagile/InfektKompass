package com.salk.aris_backend.report.internal.service;

import com.salk.aris_backend.common.PagedResponse;
import com.salk.aris_backend.common.PaginationUtils;
import com.salk.aris_backend.report.internal.dto.ReportTemplateInfo;
import com.salk.aris_backend.report.internal.dto.ReportTemplatePageRequest;
import com.salk.aris_backend.report.internal.dto.ReportTemplateRequest;
import com.salk.aris_backend.report.internal.entity.ReportTemplate;
import com.salk.aris_backend.report.internal.repository.ReportTemplateRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReportTemplateService {

    private final ReportTemplateRepository repository;

    public ReportTemplateService(ReportTemplateRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public ReportTemplateInfo create(ReportTemplateRequest request) {
        ReportTemplate template = new ReportTemplate();
        applyRequest(template, request);
        return toInfo(repository.save(template));
    }

    @Transactional
    public ReportTemplateInfo update(Long id, ReportTemplateRequest request) {
        ReportTemplate template = require(id);
        applyRequest(template, request);
        return toInfo(repository.save(template));
    }

    @Transactional
    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new EntityNotFoundException("Report template not found: " + id);
        }
        repository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public ReportTemplate requireForGeneration(Long id) {
        return require(id);
    }

    @Transactional(readOnly = true)
    public PagedResponse<ReportTemplateInfo> search(ReportTemplatePageRequest request) {
        Pageable pageable = PaginationUtils.createPageable(request, "displayName");
        Specification<ReportTemplate> spec = buildSpec(request);
        Page<ReportTemplate> page = repository.findAll(spec, pageable);
        return new PagedResponse<>(page.map(ReportTemplateService::toInfo));
    }

    private Specification<ReportTemplate> buildSpec(ReportTemplatePageRequest request) {
        Specification<ReportTemplate> spec = Specification.anyOf();
        if (request.getDisplayName() != null && !request.getDisplayName().isBlank()) {
            spec = spec.and((root, query, cb) ->
                cb.like(cb.lower(root.get("displayName")),
                        "%" + request.getDisplayName().toLowerCase() + "%"));
        }
        if (request.getCustom() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("custom"), request.getCustom()));
        }
        return spec;
    }

    private ReportTemplate require(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Report template not found: " + id));
    }

    private void applyRequest(ReportTemplate template, ReportTemplateRequest request) {
        template.setDisplayName(request.getDisplayName());
        template.setDescription(request.getDescription());
        template.setEntityTypes(request.getEntityTypes() != null ? request.getEntityTypes() : List.of());
        template.setCustom(true);
        if (request.getContent() != null && !request.getContent().isBlank()) {
            template.setContent(request.getContent());
        } else if (template.getContent() == null) {
            throw new IllegalArgumentException("Template content is required");
        }
        // else: keep existing content
    }

    static ReportTemplateInfo toInfo(ReportTemplate t) {
        return new ReportTemplateInfo(
                t.getId(),
                t.getDisplayName(),
                t.getDescription(),
                t.getEntityTypes(),
                t.isCustom(),
                t.getCreatedAt()
        );
    }
}
