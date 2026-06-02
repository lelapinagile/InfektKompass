package com.salk.aris_backend.datamanagement.internal;

import com.salk.aris_backend.audit.api.AuditEntityRegistry;
import com.salk.aris_backend.datamanagement.internal.entity.CommonPathogen;
import com.salk.aris_backend.datamanagement.internal.entity.EventType;
import com.salk.aris_backend.datamanagement.internal.entity.MedDose;
import com.salk.aris_backend.datamanagement.internal.entity.System;
import com.salk.aris_backend.datamanagement.internal.entity.Treatment;
import com.salk.aris_backend.datamanagement.internal.entity.Type;
import com.salk.aris_backend.datamanagement.internal.entity.TypeCommonPathogenLink;
import com.salk.aris_backend.datamanagement.internal.entity.TypeSystemLink;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.AntiInfective;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.CategoryRestrictor;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.Route;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.UnitDose;
import com.salk.aris_backend.datamanagement.internal.entity.antiinfectives.UnitDoseRouteLink;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
class DataManagementAuditRegistrar {

    private final AuditEntityRegistry registry;

    DataManagementAuditRegistrar(AuditEntityRegistry registry) {
        this.registry = registry;
    }

    @EventListener(ApplicationReadyEvent.class)
    void registerAuditEntities() {
        registry.register("types",              Type.class);
        registry.register("event_types",        EventType.class);
        registry.register("treatments",         Treatment.class);
        registry.register("med_doses",          MedDose.class);
        registry.register("systems",            System.class);
        registry.register("common_pathogens",   CommonPathogen.class);
        registry.register("system_type_links",  TypeSystemLink.class);
        registry.register("pathogen_links",     TypeCommonPathogenLink.class);
        registry.register("anti_infectives",    AntiInfective.class);
        registry.register("category_restrictors", CategoryRestrictor.class);
        registry.register("routes",             Route.class);
        registry.register("unit_doses",         UnitDose.class);
        registry.register("unit_doses_routes",  UnitDoseRouteLink.class);
    }
}

