package com.salk.aris_backend.report.internal.dto;

public enum ReportEntityType {
    ANTI_INFECTIVES("anti_infectives"),
    PATHOGENS("pathogens"),
    EVENTS("events"),
    MED_DOSES("med_doses"),
    ROUTES("routes"),
    SYSTEMS("systems"),
    TREATMENTS("treatments"),
    TYPES("types"),
    UNIT_DOSES("unit_doses"),
    CATEGORY_RESTRICTORS("category_restrictors"),
    USERS("users"),
    USER_ROLES("user_roles"),
    ROLES("roles"),
    PERMISSIONS("permissions"),
    DEPARTMENTS("departments");

    private final String templateKey;

    ReportEntityType(String templateKey) {
        this.templateKey = templateKey;
    }

    public String getTemplateKey() {
        return templateKey;
    }

    public String requiredAuthority() {
        return switch (this) {
            case ANTI_INFECTIVES      -> "ANTI_INFECTIVES_READ";
            case PATHOGENS            -> "COMMON_PATHOGENS_READ";
            case EVENTS               -> "EVENT_TYPE_READ";
            case MED_DOSES            -> "MED_DOSE_READ";
            case ROUTES               -> "ROUTE_READ";
            case SYSTEMS              -> "SYSTEM_READ";
            case TREATMENTS           -> "TREATMENT_READ";
            case TYPES                -> "TYPE_READ";
            case UNIT_DOSES           -> "UNIT_DOSES_READ";
            case CATEGORY_RESTRICTORS -> "CATEGORY_RESTRICTOR_READ";
            case USERS                -> "USER_READ";
            case USER_ROLES           -> "USER_READ";
            case ROLES                -> "ROLE_READ";
            case PERMISSIONS          -> "PERMISSION_READ";
            case DEPARTMENTS          -> "DEPT_READ";
        };
    }

    public static ReportEntityType fromString(String value) {
        for (ReportEntityType type : ReportEntityType.values()) {
            if (type.name().equalsIgnoreCase(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown report entity type: " + value);
    }
}