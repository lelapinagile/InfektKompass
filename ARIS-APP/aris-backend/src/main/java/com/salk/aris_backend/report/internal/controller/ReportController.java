package com.salk.aris_backend.report.internal.controller;

import com.salk.aris_backend.common.AuthorityDefinitions;
import com.salk.aris_backend.report.internal.dto.CombinedReportRequest;
import com.salk.aris_backend.report.internal.service.ReportService;
import com.salk.aris_backend.report.internal.service.TemplateValidationException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
@RequestMapping("/api/reports")
@Tag(name = "Reports", description = "Endpunkte zur PDF-Report-Generierung und Vorschau")
public class ReportController {

    private static final Logger logger = LoggerFactory.getLogger(ReportController.class);

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @Operation(summary = "Report-Vorschau generieren",
               description = "Rendert ein Report-Template mit bis zu 10 Zeilen pro Abschnitt und gibt HTML zurück. "
                           + "Wenn templateContent gesetzt ist, wird der Inhalt direkt gerendert (Preview-before-upload).")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Vorschau erfolgreich generiert"),
        @ApiResponse(responseCode = "400", description = "Ungültige Report-Parameter oder Template-Validierungsfehler"),
        @ApiResponse(responseCode = "404", description = "Template nicht gefunden")
    })
    @PostMapping("/preview")
    @AuthorityDefinitions.CanAccessReports
    public ResponseEntity<String> preview(@Valid @RequestBody CombinedReportRequest request) {
        try {
            String html = reportService.generatePreviewHtml(request);
            return ResponseEntity.ok()
                    .contentType(MediaType.TEXT_HTML)
                    .body(html);
        } catch (TemplateValidationException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @Operation(summary = "PDF-Report generieren")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "PDF erfolgreich generiert"),
        @ApiResponse(responseCode = "400", description = "Ungültige Report-Parameter"),
        @ApiResponse(responseCode = "404", description = "Template nicht gefunden"),
        @ApiResponse(responseCode = "500", description = "Fehler bei der Report-Generierung")
    })
    @PostMapping("/generate")
    @AuthorityDefinitions.CanAccessReports
    public ResponseEntity<StreamingResponseBody> generate(@Valid @RequestBody CombinedReportRequest request) {
        String fileName = sanitizeFileName(request.getFileName(), "report", ".pdf");
        StreamingResponseBody body = outputStream -> {
            try {
                reportService.generateCombinedPdfStream(request, outputStream);
            } catch (Exception e) {
                logger.error("PDF generation failed for template {}: {}", request.getTemplateId(), e.getMessage(), e);
                throw new RuntimeException("PDF generation failed: " + e.getMessage(), e);
            }
        };
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(body);
    }

    @Operation(summary = "Excel-Report generieren")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Excel erfolgreich generiert"),
        @ApiResponse(responseCode = "400", description = "Ungültige Report-Parameter"),
        @ApiResponse(responseCode = "404", description = "Template nicht gefunden"),
        @ApiResponse(responseCode = "500", description = "Fehler bei der Excel-Generierung")
    })
    @PostMapping("/generate/excel")
    @AuthorityDefinitions.CanAccessReports
    public ResponseEntity<StreamingResponseBody> generateExcel(@Valid @RequestBody CombinedReportRequest request) {
        String fileName = sanitizeFileName(request.getFileName(), "report", ".xlsx");
        StreamingResponseBody body = outputStream -> {
            try {
                reportService.generateExcel(request, outputStream);
            } catch (Exception e) {
                logger.error("Excel generation failed for template {}: {}", request.getTemplateId(), e.getMessage(), e);
                throw new RuntimeException("Excel generation failed: " + e.getMessage(), e);
            }
        };
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .contentType(MediaType.valueOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(body);
    }

    @Operation(summary = "CSV-Report generieren")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "CSV erfolgreich generiert"),
        @ApiResponse(responseCode = "400", description = "Ungültige Report-Parameter"),
        @ApiResponse(responseCode = "404", description = "Template nicht gefunden"),
        @ApiResponse(responseCode = "500", description = "Fehler bei der CSV-Generierung")
    })
    @PostMapping("/generate/csv")
    @AuthorityDefinitions.CanAccessReports
    public ResponseEntity<StreamingResponseBody> generateCsv(@Valid @RequestBody CombinedReportRequest request) {
        String fileName = sanitizeFileName(request.getFileName(), "report", ".zip");
        StreamingResponseBody body = outputStream -> {
            try {
                reportService.generateCsvZip(request, outputStream);
            } catch (Exception e) {
                logger.error("CSV generation failed for template {}: {}", request.getTemplateId(), e.getMessage(), e);
                throw new RuntimeException("CSV generation failed: " + e.getMessage(), e);
            }
        };
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .contentType(MediaType.valueOf("application/zip"))
                .body(body);
    }

    private String sanitizeFileName(String raw, String fallback, String extension) {
        String name = (raw == null || raw.isBlank()) ? fallback : raw;
        name = name.replaceAll("[^a-zA-Z0-9._\\-]", "_");
        if (!name.endsWith(extension)) name = name + extension;
        return name;
    }
}
