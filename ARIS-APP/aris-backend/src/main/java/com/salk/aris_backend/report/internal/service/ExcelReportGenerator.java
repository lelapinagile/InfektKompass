package com.salk.aris_backend.report.internal.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.salk.aris_backend.report.internal.dto.CombinedReportRequest;
import com.salk.aris_backend.report.internal.dto.ReportEntityType;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.OutputStream;
import java.util.*;
import java.util.stream.Collectors;

@Component
class ExcelReportGenerator {

    private final ReportDataFetcher dataFetcher;
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    ExcelReportGenerator(ReportDataFetcher dataFetcher) {
        this.dataFetcher = dataFetcher;
    }

    void generate(CombinedReportRequest request, List<ReportEntityType> entityTypes, OutputStream outputStream, int maxRows) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            ExcelStyles styles = new ExcelStyles(workbook);
            for (ReportEntityType entityType : entityTypes) {
                List<?> rows = dataFetcher.fetchEntity(entityType, request, maxRows);
                if (rows.isEmpty()) continue;

                List<Map<String, Object>> maps = toMaps(rows);
                List<RowGroup> groups = buildGroups(entityType, maps);
                if (groups.isEmpty()) continue;

                XSSFSheet sheet = workbook.createSheet(getSheetName(entityType));
                String[] headers = getHeaders(entityType);
                writeSheet(sheet, headers, groups, styles, workbook);

                for (int col = 0; col < headers.length; col++) {
                    sheet.autoSizeColumn(col);
                    sheet.setColumnWidth(col, Math.min(sheet.getColumnWidth(col) + 512, 15000));
                }
            }
            workbook.write(outputStream);
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> toMaps(List<?> rows) {
        return rows.stream()
            .map(r -> objectMapper.convertValue(r, new TypeReference<Map<String, Object>>() {}))
            .collect(Collectors.toList());
    }

    @SuppressWarnings("unchecked")
    private List<RowGroup> buildGroups(ReportEntityType entityType, List<Map<String, Object>> maps) {
        return switch (entityType) {
            case ANTI_INFECTIVES -> {
                List<RowGroup> groups = new ArrayList<>();
                for (Map<String, Object> ai : maps) {
                    List<String[]> rows = new ArrayList<>();
                    List<Map<Integer, String>> cellColors = new ArrayList<>();
                    List<Map<String, Object>> unitDoses = (List<Map<String, Object>>) ai.getOrDefault("unitDoses", List.of());
                    if (unitDoses.isEmpty()) {
                        rows.add(new String[]{str(ai.get("activeIngredient")), "", "", "", "", ""});
                        cellColors.add(null);
                    } else {
                        for (Map<String, Object> ud : unitDoses) {
                            List<Map<String, Object>> routes = (List<Map<String, Object>>) ud.getOrDefault("routes", List.of());
                            String routeStr = routes.stream().map(r -> str(r.get("name"))).filter(s -> !s.isEmpty()).collect(Collectors.joining(", "));
                            rows.add(new String[]{
                                str(ai.get("activeIngredient")),
                                str(ud.get("name")),
                                routeStr,
                                str(ud.get("adultDose")),
                                str(ud.get("comment")),
                                str(ud.get("highDose"))
                            });
                            Map<String, Object> cat = (Map<String, Object>) ud.get("categoryRestrictor");
                            String catColor = cat != null ? str(cat.get("color")) : null;
                            if (catColor != null && !catColor.isEmpty() && !catColor.equals("null")) {
                                Map<Integer, String> overrides = new HashMap<>();
                                overrides.put(1, catColor); // column 1 = Präparat(e)®
                                cellColors.add(overrides);
                            } else {
                                cellColors.add(null);
                            }
                        }
                    }
                    groups.add(new RowGroup(rows, null, cellColors));
                }
                yield groups;
            }
            case TYPES -> {
                List<RowGroup> groups = new ArrayList<>();
                for (Map<String, Object> type : maps) {
                    List<String[]> rows = new ArrayList<>();
                    List<Map<String, Object>> treatments = (List<Map<String, Object>>) type.getOrDefault("treatments", List.of());
                    if (treatments.isEmpty()) {
                        rows.add(new String[]{str(type.get("name")), str(type.get("duration")), "", "", "", "", "", ""});
                    } else {
                        for (Map<String, Object> treatment : treatments) {
                            List<Map<String, Object>> medDoses = (List<Map<String, Object>>) treatment.getOrDefault("medDoses", List.of());
                            if (medDoses.isEmpty()) {
                                rows.add(new String[]{str(type.get("name")), str(type.get("duration")), str(treatment.get("id")), str(treatment.get("rank")), str(treatment.get("comment")), "", "", ""});
                            } else {
                                for (Map<String, Object> md : medDoses) {
                                    rows.add(new String[]{str(type.get("name")), str(type.get("duration")), str(treatment.get("id")), str(treatment.get("rank")), str(treatment.get("comment")), str(md.get("dose")), str(md.get("rank")), str(md.get("comment"))});
                                }
                            }
                        }
                    }
                    groups.add(new RowGroup(rows, null, null));
                }
                yield groups;
            }
            case UNIT_DOSES -> maps.stream().map(m -> {
                Map<String, Object> cat = (Map<String, Object>) m.get("categoryRestrictor");
                String catName = cat != null ? str(cat.get("name")) : "";
                List<String[]> rList = new ArrayList<>();
                rList.add(new String[]{str(m.get("id")), str(m.get("name")), str(m.get("adultDose")), str(m.get("highDose")), str(m.get("comment")), catName});
                return new RowGroup(rList, null, null);
            }).collect(Collectors.toList());
            case CATEGORY_RESTRICTORS -> maps.stream().map(m -> {
                List<String[]> rList = new ArrayList<>();
                rList.add(new String[]{str(m.get("id")), str(m.get("name")), str(m.get("color")), str(m.get("description"))});
                return new RowGroup(rList, str(m.get("color")), null);
            }).collect(Collectors.toList());
            case USER_ROLES -> maps.stream().map(m -> {
                Map<String, Object> user = (Map<String, Object>) m.getOrDefault("user", Map.of());
                Map<String, Object> role = (Map<String, Object>) m.getOrDefault("role", Map.of());
                String userName = (str(user.get("firstname")) + " " + str(user.get("lastname"))).trim();
                List<String[]> rList = new ArrayList<>();
                rList.add(new String[]{userName, str(role.get("name")), str(m.get("grantedFrom")), str(m.get("grantedAt"))});
                return new RowGroup(rList, null, null);
            }).collect(Collectors.toList());
            default -> maps.stream().map(m -> {
                List<String[]> rList = new ArrayList<>();
                rList.add(extractFlatRow(entityType, m));
                return new RowGroup(rList, null, null);
            }).collect(Collectors.toList());
        };
    }

    private static String[] extractFlatRow(ReportEntityType entityType, Map<String, Object> m) {
        return switch (entityType) {
            case PATHOGENS   -> new String[]{str(m.get("id")), str(m.get("name"))};
            case EVENTS      -> new String[]{str(m.get("id")), str(m.get("name")), str(m.get("comment"))};
            case MED_DOSES   -> new String[]{str(m.get("id")), str(m.get("dose")), str(m.get("rank")), str(m.get("comment")), str(m.get("antiInfectiveId"))};
            case ROUTES      -> new String[]{str(m.get("id")), str(m.get("name"))};
            case SYSTEMS     -> new String[]{str(m.get("id")), str(m.get("name")), str(m.get("comment"))};
            case TREATMENTS  -> new String[]{str(m.get("id")), str(m.get("rank")), str(m.get("comment")), str(m.get("typeId"))};
            case USERS       -> new String[]{str(m.get("userId")), str(m.get("firstname")), str(m.get("lastname")), str(m.get("email"))};
            case ROLES       -> new String[]{str(m.get("roleId")), str(m.get("name")), str(m.get("description"))};
            case PERMISSIONS -> new String[]{str(m.get("permissionId")), str(m.get("name")), str(m.get("description"))};
            case DEPARTMENTS -> new String[]{str(m.get("departmentId")), str(m.get("name")), str(m.get("comment")), str(m.get("parentDepartmentId"))};
            default -> new String[]{};
        };
    }

    private static String[] getHeaders(ReportEntityType entityType) {
        return switch (entityType) {
            case ANTI_INFECTIVES      -> new String[]{"Wirkstoff", "Präparat(e)®", "Route", "Dosierung (Erwachsene)", "Kommentar / Monitoring", "Hochdosis"};
            case PATHOGENS            -> new String[]{"ID", "Name"};
            case EVENTS               -> new String[]{"ID", "Name", "Comment"};
            case MED_DOSES            -> new String[]{"ID", "Dose", "Rank", "Comment", "Anti-Infective ID"};
            case ROUTES               -> new String[]{"ID", "Name"};
            case SYSTEMS              -> new String[]{"ID", "Name", "Comment"};
            case TREATMENTS           -> new String[]{"ID", "Rank", "Comment", "Type ID"};
            case TYPES                -> new String[]{"Type", "Duration", "Treatment ID", "Rank", "Comment", "Dose", "Dose Rank", "Dose Comment"};
            case UNIT_DOSES           -> new String[]{"ID", "Name", "Adult Dose", "High Dose", "Comment", "Category"};
            case CATEGORY_RESTRICTORS -> new String[]{"ID", "Name", "Color", "Description"};
            case USERS                -> new String[]{"ID", "Firstname", "Lastname", "Email"};
            case USER_ROLES           -> new String[]{"User", "Role", "Granted From", "Granted At"};
            case ROLES                -> new String[]{"ID", "Name", "Description"};
            case PERMISSIONS          -> new String[]{"ID", "Name", "Description"};
            case DEPARTMENTS          -> new String[]{"ID", "Name", "Comment", "Parent Department ID"};
        };
    }

    private static String getSheetName(ReportEntityType entityType) {
        return switch (entityType) {
            case ANTI_INFECTIVES      -> "Anti-Infectives";
            case PATHOGENS            -> "Pathogens";
            case EVENTS               -> "Event Types";
            case MED_DOSES            -> "Med Doses";
            case ROUTES               -> "Routes";
            case SYSTEMS              -> "Systems";
            case TREATMENTS           -> "Treatments";
            case TYPES                -> "Types";
            case UNIT_DOSES           -> "Unit Doses";
            case CATEGORY_RESTRICTORS -> "Category Restrictors";
            case USERS                -> "Users";
            case USER_ROLES           -> "User Roles";
            case ROLES                -> "Roles";
            case PERMISSIONS          -> "Permissions";
            case DEPARTMENTS          -> "Departments";
        };
    }

    private static void writeSheet(XSSFSheet sheet, String[] headers, List<RowGroup> groups, ExcelStyles styles, XSSFWorkbook workbook) {
        Row headerRow = sheet.createRow(0);
        for (int col = 0; col < headers.length; col++) {
            Cell cell = headerRow.createCell(col);
            cell.setCellValue(headers[col]);
            cell.setCellStyle(styles.header);
        }

        int rowNum = 1;
        for (int gi = 0; gi < groups.size(); gi++) {
            RowGroup group = groups.get(gi);
            boolean isEven = gi % 2 == 0;
            List<String[]> dataRows = group.rows();
            String color = group.colorHex();

            for (int ri = 0; ri < dataRows.size(); ri++) {
                boolean isLast = ri == dataRows.size() - 1;

                XSSFCellStyle rowStyle;
                if (color != null && !color.isEmpty()) {
                    rowStyle = isLast ? styles.getColoredBottom(workbook, color) : styles.getColored(workbook, color);
                } else {
                    rowStyle = isEven ? (isLast ? styles.evenBottom : styles.even)
                                     : (isLast ? styles.oddBottom  : styles.odd);
                }

                Map<Integer, String> rowCellColors = (group.cellColors() != null && ri < group.cellColors().size())
                    ? group.cellColors().get(ri) : null;

                Row row = sheet.createRow(rowNum++);
                String[] values = dataRows.get(ri);
                for (int col = 0; col < values.length; col++) {
                    Cell cell = row.createCell(col);
                    cell.setCellValue(values[col] != null ? values[col] : "");
                    if (rowCellColors != null && rowCellColors.containsKey(col)) {
                        String overrideColor = rowCellColors.get(col);
                        cell.setCellStyle(isLast ? styles.getColoredBottom(workbook, overrideColor)
                                                 : styles.getColored(workbook, overrideColor));
                    } else {
                        cell.setCellStyle(rowStyle);
                    }
                }
            }
        }
    }

    private record RowGroup(List<String[]> rows, String colorHex, List<Map<Integer, String>> cellColors) {}

    private static class ExcelStyles {
        final XSSFCellStyle header;
        final XSSFCellStyle even, odd;
        final XSSFCellStyle evenBottom, oddBottom;
        private final Map<String, XSSFCellStyle> colorCache = new HashMap<>();
        private final Map<String, XSSFCellStyle> colorBottomCache = new HashMap<>();

        ExcelStyles(XSSFWorkbook wb) {
            header     = build(wb, "D9E1F2", true,  BorderStyle.THIN, BorderStyle.THIN);
            even       = build(wb, "EBF3FB", false, BorderStyle.THIN, BorderStyle.THIN);
            odd        = build(wb, "F5F5F5", false, BorderStyle.THIN, BorderStyle.THIN);
            evenBottom = build(wb, "EBF3FB", false, BorderStyle.THIN, BorderStyle.MEDIUM);
            oddBottom  = build(wb, "F5F5F5", false, BorderStyle.THIN, BorderStyle.MEDIUM);
        }

        XSSFCellStyle getColored(XSSFWorkbook wb, String hex) {
            return colorCache.computeIfAbsent(hex, h -> build(wb, h, false, BorderStyle.THIN, BorderStyle.THIN));
        }

        XSSFCellStyle getColoredBottom(XSSFWorkbook wb, String hex) {
            return colorBottomCache.computeIfAbsent(hex, h -> build(wb, h, false, BorderStyle.THIN, BorderStyle.MEDIUM));
        }

        private static XSSFCellStyle build(XSSFWorkbook wb, String hex, boolean bold, BorderStyle sideBorder, BorderStyle bottomBorder) {
            XSSFCellStyle s = wb.createCellStyle();
            String clean = hex.startsWith("#") ? hex.substring(1) : hex;
            if (clean.length() == 6) {
                try {
                    byte r = (byte) Integer.parseInt(clean.substring(0, 2), 16);
                    byte g = (byte) Integer.parseInt(clean.substring(2, 4), 16);
                    byte b = (byte) Integer.parseInt(clean.substring(4, 6), 16);
                    s.setFillForegroundColor(new XSSFColor(new byte[]{r, g, b}, null));
                    s.setFillPattern(FillPatternType.SOLID_FOREGROUND);
                } catch (NumberFormatException ignored) {}
            }
            if (bold) {
                XSSFFont font = wb.createFont();
                font.setBold(true);
                s.setFont(font);
            }
            s.setBorderTop(sideBorder);
            s.setBorderLeft(sideBorder);
            s.setBorderRight(sideBorder);
            s.setBorderBottom(bottomBorder);
            return s;
        }
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }
}
