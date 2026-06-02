package com.salk.aris_backend.datamanagement.api;

import com.salk.aris_backend.datamanagement.api.request.*;

import java.util.List;

/**
 * Public API for the datamanagement module, used by the report module.
 */
public interface DataManagementReportAPI {

    List<?> getAntiInfectivesPagedList(AntiInfectivesPageRequest request);
    List<?> getCommonPathogensPagedList(CommonPathogensPageRequest request);
    List<?> getEventTypesPagedList(EventTypePageRequest request);
    List<?> getMedDosesPagedList(MedDosePageRequest request);
    List<?> getRoutesPagedList(RoutePageRequest request);
    List<?> getSystemsPagedList(SystemPageRequest request);
    List<?> getTreatmentsPagedList(TreatmentPageRequest request);
    List<?> getTypesPagedList(TypePageRequest request);
    List<?> getUnitDosesPagedList(UnitDosesPageRequest request);
    List<?> getCategoryRestrictorsPagedList(CategoryRestrictorsPageRequest request);
}



