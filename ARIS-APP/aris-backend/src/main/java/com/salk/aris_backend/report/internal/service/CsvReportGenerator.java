package com.salk.aris_backend.report.internal.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.salk.aris_backend.report.internal.dto.CombinedReportRequest;
import com.salk.aris_backend.report.internal.dto.ReportEntityType;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Component
class CsvReportGenerator {

    private final ReportDataFetcher dataFetcher;
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    CsvReportGenerator(ReportDataFetcher dataFetcher) {
        this.dataFetcher = dataFetcher;
    }

    void generate(CombinedReportRequest request, List<ReportEntityType> entityTypes, OutputStream outputStream, int maxRows) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(outputStream)) {
            for (ReportEntityType entityType : entityTypes) {
                List<?> rows = dataFetcher.fetchEntity(entityType, request, maxRows);
                if (rows.isEmpty()) continue;
                zip.putNextEntry(new ZipEntry(entityType.getTemplateKey() + ".csv"));
                writeCsv(zip, rows);
                zip.closeEntry();
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void writeCsv(OutputStream out, List<?> rows) throws IOException {
        List<Map<String, Object>> maps = rows.stream()
            .map(r -> objectMapper.convertValue(r, new TypeReference<Map<String, Object>>() {}))
            .collect(Collectors.toList());

        if (maps.isEmpty()) return;

        LinkedHashSet<String> columnSet = new LinkedHashSet<>();
        for (Map<String, Object> row : maps) {
            row.entrySet().stream()
                .filter(e -> isScalar(e.getValue()))
                .map(Map.Entry::getKey)
                .forEach(columnSet::add);
            break; // column order from first row is sufficient
        }
        List<String> columns = new ArrayList<>(columnSet);

        out.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF}); // UTF-8 BOM
        OutputStreamWriter writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
        writer.write(columns.stream().map(this::csvEscape).collect(Collectors.joining(",")) + "\r\n");
        for (Map<String, Object> row : maps) {
            writer.write(columns.stream()
                .map(col -> csvEscape(row.get(col) == null ? "" : String.valueOf(row.get(col))))
                .collect(Collectors.joining(",")) + "\r\n");
        }
        writer.flush();
    }

    private boolean isScalar(Object value) {
        return value == null || value instanceof String || value instanceof Number || value instanceof Boolean;
    }

    private String csvEscape(String value) {
        if (value == null || value.isEmpty()) return "";
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
