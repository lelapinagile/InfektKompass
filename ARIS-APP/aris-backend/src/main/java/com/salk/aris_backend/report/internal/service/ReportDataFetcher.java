package com.salk.aris_backend.report.internal.service;

import com.salk.aris_backend.datamanagement.api.DataManagementReportAPI;
import com.salk.aris_backend.datamanagement.api.request.*;
import com.salk.aris_backend.report.internal.dto.CombinedReportRequest;
import com.salk.aris_backend.report.internal.dto.ReportEntityType;
import com.salk.aris_backend.usermanagement.api.UserManagementReportAPI;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
class ReportDataFetcher {

    private final DataManagementReportAPI dataManagementAPI;
    private final UserManagementReportAPI userManagementAPI;

    ReportDataFetcher(DataManagementReportAPI dataManagementAPI, UserManagementReportAPI userManagementAPI) {
        this.dataManagementAPI = dataManagementAPI;
        this.userManagementAPI = userManagementAPI;
    }

    Map<String, Object> populateVariables(CombinedReportRequest request, List<ReportEntityType> types, int limit) {
        Map<String, Object> variables = new HashMap<>();
        for (ReportEntityType entityType : types) {
            variables.put(entityType.getTemplateKey(), fetchEntity(entityType, request, limit));
        }
        return variables;
    }

    List<?> fetchEntity(ReportEntityType entityType, CombinedReportRequest request, int limit) {
        return switch (entityType) {
            case ANTI_INFECTIVES -> {
                if (request.getAntiInfectiveFilters() == null) yield Collections.emptyList();
                request.getAntiInfectiveFilters().setSize(limit);
                yield dataManagementAPI.getAntiInfectivesPagedList(request.getAntiInfectiveFilters());
            }
            case PATHOGENS -> {
                if (request.getPathogenFilters() == null) yield Collections.emptyList();
                request.getPathogenFilters().setSize(limit);
                yield dataManagementAPI.getCommonPathogensPagedList(request.getPathogenFilters());
            }
            case EVENTS -> {
                if (request.getEventTypeFilters() == null) yield Collections.emptyList();
                request.getEventTypeFilters().setSize(limit);
                yield dataManagementAPI.getEventTypesPagedList(request.getEventTypeFilters());
            }
            case MED_DOSES -> {
                if (request.getMedDoseFilters() == null) yield Collections.emptyList();
                request.getMedDoseFilters().setSize(limit);
                yield dataManagementAPI.getMedDosesPagedList(request.getMedDoseFilters());
            }
            case ROUTES -> {
                if (request.getRouteFilters() == null) yield Collections.emptyList();
                request.getRouteFilters().setSize(limit);
                yield dataManagementAPI.getRoutesPagedList(request.getRouteFilters());
            }
            case SYSTEMS -> {
                if (request.getSystemFilters() == null) yield Collections.emptyList();
                request.getSystemFilters().setSize(limit);
                yield dataManagementAPI.getSystemsPagedList(request.getSystemFilters());
            }
            case TREATMENTS -> {
                if (request.getTreatmentFilters() == null) yield Collections.emptyList();
                request.getTreatmentFilters().setSize(limit);
                yield dataManagementAPI.getTreatmentsPagedList(request.getTreatmentFilters());
            }
            case TYPES -> {
                if (request.getTypeFilters() == null) yield Collections.emptyList();
                request.getTypeFilters().setSize(limit);
                yield dataManagementAPI.getTypesPagedList(request.getTypeFilters());
            }
            case UNIT_DOSES -> {
                if (request.getUnitDoseFilters() == null) yield Collections.emptyList();
                request.getUnitDoseFilters().setSize(limit);
                yield dataManagementAPI.getUnitDosesPagedList(request.getUnitDoseFilters());
            }
            case CATEGORY_RESTRICTORS -> {
                if (request.getCategoryRestrictorFilters() == null) yield Collections.emptyList();
                request.getCategoryRestrictorFilters().setSize(limit);
                yield dataManagementAPI.getCategoryRestrictorsPagedList(request.getCategoryRestrictorFilters());
            }
            case USERS -> {
                if (request.getUserFilters() == null) yield Collections.emptyList();
                request.getUserFilters().setSize(limit);
                yield userManagementAPI.getUsersPagedList(request.getUserFilters());
            }
            case USER_ROLES -> {
                if (request.getUserRoleFilters() == null) yield Collections.emptyList();
                request.getUserRoleFilters().setSize(limit);
                yield userManagementAPI.getUserRolesPagedList(request.getUserRoleFilters());
            }
            case ROLES -> {
                if (request.getRoleFilters() == null) yield Collections.emptyList();
                request.getRoleFilters().setSize(limit);
                yield userManagementAPI.getRolesPagedList(request.getRoleFilters());
            }
            case PERMISSIONS -> {
                if (request.getPermissionFilters() == null) yield Collections.emptyList();
                request.getPermissionFilters().setSize(limit);
                yield userManagementAPI.getPermissionsPagedList(request.getPermissionFilters());
            }
            case DEPARTMENTS -> {
                if (request.getDepartmentFilters() == null) yield Collections.emptyList();
                request.getDepartmentFilters().setSize(limit);
                yield userManagementAPI.getDepartmentsPagedList(request.getDepartmentFilters());
            }
        };
    }
}
