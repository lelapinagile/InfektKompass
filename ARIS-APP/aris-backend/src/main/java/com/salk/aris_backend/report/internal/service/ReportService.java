package com.salk.aris_backend.report.internal.service;

import com.salk.aris_backend.report.internal.dto.CombinedReportRequest;
import com.salk.aris_backend.report.internal.dto.ReportEntityType;
import com.salk.aris_backend.report.internal.entity.ReportTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.xhtmlrenderer.pdf.ITextRenderer;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private static final int PREVIEW_ROWS = 10;

    private final TemplateEngine templateEngine;
    private final ReportDataFetcher dataFetcher;
    private final ExcelReportGenerator excelGenerator;
    private final CsvReportGenerator csvGenerator;
    private final ReportTemplateService templateService;
    private final TemplateValidator templateValidator;
    private final ReportPermissionChecker permissionChecker;
    private final Semaphore reportSemaphore;
    private final int maxReportRows;

    public ReportService(@Qualifier("reportTemplateEngine") TemplateEngine templateEngine,
                         ReportDataFetcher dataFetcher,
                         ExcelReportGenerator excelGenerator,
                         CsvReportGenerator csvGenerator,
                         ReportTemplateService templateService,
                         TemplateValidator templateValidator,
                         ReportPermissionChecker permissionChecker,
                         @Value("${report.max-concurrent:4}") int maxConcurrentReports,
                         @Value("${report.max-rows:2000}") int maxReportRows) {
        this.templateEngine = templateEngine;
        this.dataFetcher = dataFetcher;
        this.excelGenerator = excelGenerator;
        this.csvGenerator = csvGenerator;
        this.templateService = templateService;
        this.templateValidator = templateValidator;
        this.permissionChecker = permissionChecker;
        this.reportSemaphore = new Semaphore(maxConcurrentReports);
        this.maxReportRows = maxReportRows;
    }

    /**
     * Generates an HTML preview.
     * If {@code request.templateContent} is set, validates and renders that content directly
     * (preview-before-upload flow). Otherwise loads the template by ID from the database.
     */
    public String generatePreviewHtml(CombinedReportRequest request) {
        if (request.getTemplateContent() != null && !request.getTemplateContent().isBlank()) {
            templateValidator.validate(request.getTemplateContent());
            List<ReportEntityType> providedTypes = request.getProvidedEntityTypes();
            permissionChecker.checkEntityPermissions(providedTypes);
            List<ReportEntityType> allTypes = List.of(ReportEntityType.values());
            Map<String, Object> variables = dataFetcher.populateVariables(request, allTypes, PREVIEW_ROWS);
            variables.put("preview", Boolean.TRUE);
            variables.put("reportTitle", "Template Preview");
            return renderToHtml(request.getTemplateContent(), variables);
        }

        ReportTemplate template = loadTemplate(request);
        List<ReportEntityType> entityTypes = parseEntityTypes(template.getEntityTypes());
        permissionChecker.checkEntityPermissions(entityTypes);
        Map<String, Object> variables = dataFetcher.populateVariables(request, entityTypes, PREVIEW_ROWS);
        variables.put("preview", Boolean.TRUE);
        variables.put("reportTitle", template.getDisplayName() + " (Preview)");
        return renderToHtml(template.getContent(), variables);
    }

    public void generateCombinedPdfStream(CombinedReportRequest request, OutputStream outputStream) {
        ReportTemplate template = loadTemplate(request);
        List<ReportEntityType> entityTypes = parseEntityTypes(template.getEntityTypes());
        permissionChecker.checkEntityPermissions(entityTypes);
        acquirePermit("PDF");
        try {
            Map<String, Object> variables = dataFetcher.populateVariables(request, entityTypes, maxReportRows);
            variables.put("preview", Boolean.FALSE);
            variables.put("reportTitle", template.getDisplayName());
            renderPdfStream(template.getContent(), variables, outputStream);
        } finally {
            reportSemaphore.release();
        }
    }

    public void generateExcel(CombinedReportRequest request, OutputStream outputStream) throws IOException {
        ReportTemplate template = loadTemplate(request);
        List<ReportEntityType> entityTypes = parseEntityTypes(template.getEntityTypes());
        permissionChecker.checkEntityPermissions(entityTypes);
        acquirePermit("Excel");
        try {
            excelGenerator.generate(request, entityTypes, outputStream, maxReportRows);
        } finally {
            reportSemaphore.release();
        }
    }

    public void generateCsvZip(CombinedReportRequest request, OutputStream outputStream) throws IOException {
        ReportTemplate template = loadTemplate(request);
        List<ReportEntityType> entityTypes = parseEntityTypes(template.getEntityTypes());
        permissionChecker.checkEntityPermissions(entityTypes);
        acquirePermit("CSV");
        try {
            csvGenerator.generate(request, entityTypes, outputStream, maxReportRows);
        } finally {
            reportSemaphore.release();
        }
    }

    private ReportTemplate loadTemplate(CombinedReportRequest request) {
        if (request.getTemplateId() == null) {
            throw new IllegalArgumentException("templateId is required");
        }
        return templateService.requireForGeneration(request.getTemplateId());
    }

    private List<ReportEntityType> parseEntityTypes(List<String> names) {
        return names.stream()
                .map(ReportEntityType::fromString)
                .collect(Collectors.toList());
    }

    private String renderToHtml(String templateContent, Map<String, Object> variables) {
        Context context = new Context();
        variables.forEach(context::setVariable);
        return templateEngine.process(templateContent, context);
    }

    private void renderPdfStream(String templateContent, Map<String, Object> variables, OutputStream outputStream) {
        String htmlContent = renderToHtml(templateContent, variables);
        try {
            ITextRenderer renderer = new ITextRenderer();
            renderer.setDocumentFromString(htmlContent);
            renderer.layout();
            renderer.createPDF(outputStream, true);
        } catch (Exception e) {
            throw new RuntimeException("PDF rendering failed: " + e.getMessage(), e);
        }
    }

    private void acquirePermit(String operation) {
        try {
            reportSemaphore.acquire();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(operation + " generation was interrupted while waiting for a permit", e);
        }
    }
}
