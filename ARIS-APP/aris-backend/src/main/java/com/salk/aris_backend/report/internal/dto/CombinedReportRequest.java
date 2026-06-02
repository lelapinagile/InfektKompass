package com.salk.aris_backend.report.internal.dto;

import com.salk.aris_backend.datamanagement.api.request.AntiInfectivesPageRequest;
import com.salk.aris_backend.datamanagement.api.request.CategoryRestrictorsPageRequest;
import com.salk.aris_backend.datamanagement.api.request.CommonPathogensPageRequest;
import com.salk.aris_backend.datamanagement.api.request.EventTypePageRequest;
import com.salk.aris_backend.datamanagement.api.request.MedDosePageRequest;
import com.salk.aris_backend.datamanagement.api.request.RoutePageRequest;
import com.salk.aris_backend.datamanagement.api.request.SystemPageRequest;
import com.salk.aris_backend.datamanagement.api.request.TreatmentPageRequest;
import com.salk.aris_backend.datamanagement.api.request.TypePageRequest;
import com.salk.aris_backend.datamanagement.api.request.UnitDosesPageRequest;
import com.salk.aris_backend.usermanagement.api.DepartmentPageRequest;
import com.salk.aris_backend.usermanagement.api.PermissionPageRequest;
import com.salk.aris_backend.usermanagement.api.RolePageRequest;
import com.salk.aris_backend.usermanagement.api.UserPageRequest;
import com.salk.aris_backend.usermanagement.api.UserRolePageRequest;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

public class CombinedReportRequest {

    /** ID of the persisted template to use. Required unless templateContent is provided. */
    private Long templateId;

    /**
     * Raw Thymeleaf template content for preview-before-upload.
     * When present, templateId is ignored and this content is validated and rendered directly.
     */
    @Size(max = 524288, message = "Template content must not exceed 512 KB")
    private String templateContent;

    @Size(max = 200, message = "File name must not exceed 200 characters")
    private String fileName;

    // Datamanagement filters
    private AntiInfectivesPageRequest antiInfectiveFilters;
    private CommonPathogensPageRequest pathogenFilters;
    private EventTypePageRequest eventTypeFilters;
    private MedDosePageRequest medDoseFilters;
    private RoutePageRequest routeFilters;
    private SystemPageRequest systemFilters;
    private TreatmentPageRequest treatmentFilters;
    private TypePageRequest typeFilters;
    private UnitDosesPageRequest unitDoseFilters;
    private CategoryRestrictorsPageRequest categoryRestrictorFilters;

    // Usermanagement filters
    private UserPageRequest userFilters;
    private UserRolePageRequest userRoleFilters;
    private RolePageRequest roleFilters;
    private PermissionPageRequest permissionFilters;
    private DepartmentPageRequest departmentFilters;

    public CombinedReportRequest() {}

    public Long getTemplateId() { return templateId; }
    public void setTemplateId(Long templateId) { this.templateId = templateId; }

    public String getTemplateContent() { return templateContent; }
    public void setTemplateContent(String templateContent) { this.templateContent = templateContent; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public AntiInfectivesPageRequest getAntiInfectiveFilters() { return antiInfectiveFilters; }
    public void setAntiInfectiveFilters(AntiInfectivesPageRequest filters) { this.antiInfectiveFilters = filters; }

    public CommonPathogensPageRequest getPathogenFilters() { return pathogenFilters; }
    public void setPathogenFilters(CommonPathogensPageRequest filters) { this.pathogenFilters = filters; }

    public EventTypePageRequest getEventTypeFilters() { return eventTypeFilters; }
    public void setEventTypeFilters(EventTypePageRequest filters) { this.eventTypeFilters = filters; }

    public MedDosePageRequest getMedDoseFilters() { return medDoseFilters; }
    public void setMedDoseFilters(MedDosePageRequest filters) { this.medDoseFilters = filters; }

    public RoutePageRequest getRouteFilters() { return routeFilters; }
    public void setRouteFilters(RoutePageRequest filters) { this.routeFilters = filters; }

    public SystemPageRequest getSystemFilters() { return systemFilters; }
    public void setSystemFilters(SystemPageRequest filters) { this.systemFilters = filters; }

    public TreatmentPageRequest getTreatmentFilters() { return treatmentFilters; }
    public void setTreatmentFilters(TreatmentPageRequest filters) { this.treatmentFilters = filters; }

    public TypePageRequest getTypeFilters() { return typeFilters; }
    public void setTypeFilters(TypePageRequest filters) { this.typeFilters = filters; }

    public UnitDosesPageRequest getUnitDoseFilters() { return unitDoseFilters; }
    public void setUnitDoseFilters(UnitDosesPageRequest filters) { this.unitDoseFilters = filters; }

    public CategoryRestrictorsPageRequest getCategoryRestrictorFilters() { return categoryRestrictorFilters; }
    public void setCategoryRestrictorFilters(CategoryRestrictorsPageRequest filters) { this.categoryRestrictorFilters = filters; }

    public UserPageRequest getUserFilters() { return userFilters; }
    public void setUserFilters(UserPageRequest filters) { this.userFilters = filters; }

    public UserRolePageRequest getUserRoleFilters() { return userRoleFilters; }
    public void setUserRoleFilters(UserRolePageRequest filters) { this.userRoleFilters = filters; }

    public RolePageRequest getRoleFilters() { return roleFilters; }
    public void setRoleFilters(RolePageRequest filters) { this.roleFilters = filters; }

    public PermissionPageRequest getPermissionFilters() { return permissionFilters; }
    public void setPermissionFilters(PermissionPageRequest filters) { this.permissionFilters = filters; }

    public DepartmentPageRequest getDepartmentFilters() { return departmentFilters; }
    public void setDepartmentFilters(DepartmentPageRequest filters) { this.departmentFilters = filters; }

    /** Returns entity types for which filters were explicitly provided in this request. */
    public List<ReportEntityType> getProvidedEntityTypes() {
        List<ReportEntityType> types = new ArrayList<>();
        if (antiInfectiveFilters != null)       types.add(ReportEntityType.ANTI_INFECTIVES);
        if (pathogenFilters != null)            types.add(ReportEntityType.PATHOGENS);
        if (eventTypeFilters != null)           types.add(ReportEntityType.EVENTS);
        if (medDoseFilters != null)             types.add(ReportEntityType.MED_DOSES);
        if (routeFilters != null)               types.add(ReportEntityType.ROUTES);
        if (systemFilters != null)              types.add(ReportEntityType.SYSTEMS);
        if (treatmentFilters != null)           types.add(ReportEntityType.TREATMENTS);
        if (typeFilters != null)                types.add(ReportEntityType.TYPES);
        if (unitDoseFilters != null)            types.add(ReportEntityType.UNIT_DOSES);
        if (categoryRestrictorFilters != null)  types.add(ReportEntityType.CATEGORY_RESTRICTORS);
        if (userFilters != null)                types.add(ReportEntityType.USERS);
        if (userRoleFilters != null)            types.add(ReportEntityType.USER_ROLES);
        if (roleFilters != null)                types.add(ReportEntityType.ROLES);
        if (permissionFilters != null)          types.add(ReportEntityType.PERMISSIONS);
        if (departmentFilters != null)          types.add(ReportEntityType.DEPARTMENTS);
        return types;
    }
}
