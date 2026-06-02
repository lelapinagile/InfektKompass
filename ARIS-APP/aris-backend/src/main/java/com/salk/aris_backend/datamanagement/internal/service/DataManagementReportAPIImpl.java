package com.salk.aris_backend.datamanagement.internal.service;

import com.salk.aris_backend.datamanagement.api.request.*;
import com.salk.aris_backend.datamanagement.api.response.*;
import com.salk.aris_backend.datamanagement.api.*;
import com.salk.aris_backend.datamanagement.internal.entity.*;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.*;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DataManagementReportAPIImpl implements DataManagementReportAPI {

    private final AntiInfectiveService antiInfectiveService;
    private final CommonPathogenService commonPathogenService;
    private final EventTypeService eventTypeService;
    private final MedDoseService medDoseService;
    private final RouteService routeService;
    private final SystemService systemService;
    private final TreatmentService treatmentService;
    private final TypeService typeService;
    private final UnitDoseService unitDoseService;
    private final CategoryRestrictorService categoryRestrictorService;

    public DataManagementReportAPIImpl(AntiInfectiveService antiInfectiveService,
                                       CommonPathogenService commonPathogenService,
                                       EventTypeService eventTypeService,
                                       MedDoseService medDoseService,
                                       RouteService routeService,
                                       SystemService systemService,
                                       TreatmentService treatmentService,
                                       TypeService typeService,
                                       UnitDoseService unitDoseService,
                                       CategoryRestrictorService categoryRestrictorService) {
        this.antiInfectiveService = antiInfectiveService;
        this.commonPathogenService = commonPathogenService;
        this.eventTypeService = eventTypeService;
        this.medDoseService = medDoseService;
        this.routeService = routeService;
        this.systemService = systemService;
        this.treatmentService = treatmentService;
        this.typeService = typeService;
        this.unitDoseService = unitDoseService;
        this.categoryRestrictorService = categoryRestrictorService;
    }

    @Override public List<?> getAntiInfectivesPagedList(AntiInfectivesPageRequest r)      { return antiInfectiveService.getPagedList(r); }
    @Override public List<?> getCommonPathogensPagedList(CommonPathogensPageRequest r)     { return commonPathogenService.getPagedList(r); }
    @Override public List<?> getEventTypesPagedList(EventTypePageRequest r)               { return eventTypeService.getPagedList(r); }
    @Override public List<?> getMedDosesPagedList(MedDosePageRequest r)                   { return medDoseService.getPagedList(r); }
    @Override public List<?> getRoutesPagedList(RoutePageRequest r)                        { return routeService.getPagedList(r); }
    @Override public List<?> getSystemsPagedList(SystemPageRequest r)                      { return systemService.getPagedList(r); }
    @Override public List<?> getTreatmentsPagedList(TreatmentPageRequest r)               { return treatmentService.getPagedList(r); }
    @Override public List<?> getTypesPagedList(TypePageRequest r)                          { return typeService.getPagedList(r); }
    @Override public List<?> getUnitDosesPagedList(UnitDosesPageRequest r)                { return unitDoseService.getPagedList(r); }
    @Override public List<?> getCategoryRestrictorsPagedList(CategoryRestrictorsPageRequest r) { return categoryRestrictorService.getPagedList(r); }
}




