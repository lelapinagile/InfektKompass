package com.salk.aris_backend.report.internal.controller;

import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.common.PagedResponse;
import com.salk.aris_backend.report.internal.dto.ReportTemplateInfo;
import com.salk.aris_backend.report.internal.dto.ReportTemplatePageRequest;
import com.salk.aris_backend.report.internal.dto.ReportTemplateRequest;
import com.salk.aris_backend.report.internal.service.ReportTemplateService;
import com.salk.aris_backend.report.internal.service.TemplateValidationException;
import com.salk.aris_backend.report.internal.service.TemplateValidator;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports/templates")
public class ReportTemplateController {

    private final ReportTemplateService service;
    private final TemplateValidator validator;

    public ReportTemplateController(ReportTemplateService service, TemplateValidator validator) {
        this.service = service;
        this.validator = validator;
    }

    @PostMapping("/search/page")
    @AuthorityDefinitions.CanReportTemplateRead
    public ResponseEntity<PagedResponse<ReportTemplateInfo>> search(
            @Valid @RequestBody ReportTemplatePageRequest request) {
        return ResponseEntity.ok(service.search(request));
    }

    @PostMapping
    @AuthorityDefinitions.CanReportTemplateCreate
    public ResponseEntity<?> create(@Valid @RequestBody ReportTemplateRequest request) {
        if (request.getContent() == null || request.getContent().isBlank()) {
            return ResponseEntity.badRequest().body("Template content is required.");
        }
        try {
            validator.validate(request.getContent());
        } catch (TemplateValidationException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    @AuthorityDefinitions.CanReportTemplateUpdate
    public ResponseEntity<?> update(@PathVariable Long id,
                                    @Valid @RequestBody ReportTemplateRequest request) {
        if (request.getContent() != null && !request.getContent().isBlank()) {
            try {
                validator.validate(request.getContent());
            } catch (TemplateValidationException e) {
                return ResponseEntity.badRequest().body(e.getMessage());
            }
        }
        try {
            return ResponseEntity.ok(service.update(id, request));
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @DeleteMapping("/{id}")
    @AuthorityDefinitions.CanReportTemplateDelete
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        try {
            service.delete(id);
            return ResponseEntity.noContent().build();
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
