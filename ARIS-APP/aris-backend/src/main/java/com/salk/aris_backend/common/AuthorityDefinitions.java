package com.salk.aris_backend.common;

import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public final class AuthorityDefinitions {

    private AuthorityDefinitions() {}

    public enum Authorities {
        // === ADMIN ===
        ADMIN_ACCESS("Grants access to the main administration dashboard"),

        // === USER ===
        USER_READ("Allows viewing user lists and details in the admin panel"),
        USER_UPDATE_INFO("Allows updating basic user information (name fields)"),
        USER_UPDATE_EMAIL("Allows changing a user's registered email address"),
        USER_DELETE("Allows permanent deletion of user accounts"),
        USER_CREATE("Allows creating new user accounts"),
        USER_RESET_PASS("Allows triggering password resets for existing user accounts"),
        USER_ENABLE("Allows enabling or disabling a user account"),
        USER_ASSIGN_ROLE("Allows assigning or revoking roles on a user"),

        // === ROLE ===
        ROLE_CREATE("Allows creating new roles"),
        ROLE_READ("Allows viewing roles and their details"),
        ROLE_UPDATE("Allows updating role name and description"),
        ROLE_DELETE("Allows deleting roles"),
        ROLE_ASSIGN_PERMISSION("Allows adding or removing permissions from a role"),

        // === PERMISSION ===
        PERMISSION_CREATE("Allows creating new permissions"),
        PERMISSION_READ("Allows viewing permissions and their details"),
        PERMISSION_UPDATE("Allows updating permission name and description"),
        PERMISSION_DELETE("Allows deleting permissions"),

        // === DEPARTMENT ===
        DEPT_CREATE("Allows creating new departments"),
        DEPT_READ("Allows viewing departments and their hierarchy"),
        DEPT_UPDATE("Allows updating departments and their parent assignments"),
        DEPT_DELETE("Allows deleting departments"),

        // === ANTI-INFECTIVES ===
        ANTI_INFECTIVES_CREATE("Allows creating new anti-infective entries"),
        ANTI_INFECTIVES_READ("Allows viewing anti-infective entries"),
        ANTI_INFECTIVES_UPDATE("Allows updating anti-infective entries"),
        ANTI_INFECTIVES_DELETE("Allows deleting anti-infective entries"),

        // === TREATMENT ===
        TREATMENT_CREATE("Allows creating new treatment recommendations"),
        TREATMENT_READ("Allows viewing treatment recommendations"),
        TREATMENT_UPDATE("Allows updating treatment recommendations"),
        TREATMENT_DELETE("Allows deleting treatment recommendations"),

        // === COMMON PATHOGENS ===
        COMMON_PATHOGENS_CREATE("Allows creating new common pathogen entries"),
        COMMON_PATHOGENS_READ("Allows viewing common pathogen entries"),
        COMMON_PATHOGENS_UPDATE("Allows updating common pathogen entries"),
        COMMON_PATHOGENS_DELETE("Allows deleting common pathogen entries"),

        // === MED DOSE ===
        MED_DOSE_CREATE("Allows creating new medication dose entries"),
        MED_DOSE_READ("Allows viewing medication dose entries"),
        MED_DOSE_UPDATE("Allows updating medication dose entries"),
        MED_DOSE_DELETE("Allows deleting medication dose entries"),

        // === UNIT DOSES ===
        UNIT_DOSES_CREATE("Allows creating new unit dose entries"),
        UNIT_DOSES_READ("Allows viewing unit dose entries"),
        UNIT_DOSES_UPDATE("Allows updating unit dose entries"),
        UNIT_DOSES_DELETE("Allows deleting unit dose entries"),

        // === ROUTE ===
        ROUTE_CREATE("Allows creating new administration routes"),
        ROUTE_READ("Allows viewing administration routes"),
        ROUTE_UPDATE("Allows updating administration routes"),
        ROUTE_DELETE("Allows deleting administration routes"),

        // === SYSTEM ===
        SYSTEM_CREATE("Allows creating new organ system entries"),
        SYSTEM_READ("Allows viewing organ system entries"),
        SYSTEM_UPDATE("Allows updating organ system entries"),
        SYSTEM_DELETE("Allows deleting organ system entries"),

        // === TYPE ===
        TYPE_CREATE("Allows creating new infection type entries"),
        TYPE_READ("Allows viewing infection type entries and their hierarchy"),
        TYPE_UPDATE("Allows updating infection type entries"),
        TYPE_DELETE("Allows deleting infection type entries"),

        // === EVENT TYPE ===
        EVENT_TYPE_READ("Allows viewing event types used in the audit trail"),

        // === AUDIT ===
        AUDIT_SNAPSHOT_READ("Allows reading system-wide revision snapshots in the audit trail"),
        AUDIT_HISTORY_READ("Allows reading the revision history of individual entities in the audit trail"),

        // === CATEGORY RESTRICTOR ===
        CATEGORY_RESTRICTOR_CREATE("Allows creating new category restrictors"),
        CATEGORY_RESTRICTOR_READ("Allows viewing category restrictors"),
        CATEGORY_RESTRICTOR_UPDATE("Allows updating category restrictors"),
        CATEGORY_RESTRICTOR_DELETE("Allows deleting category restrictors"),

        // === REPORTS ===
        REPORT_ACCESS("Allows generating and previewing clinical reports"),
        REPORT_TEMPLATE_CREATE("Allows uploading new report templates"),
        REPORT_TEMPLATE_READ("Allows viewing report templates"),
        REPORT_TEMPLATE_UPDATE("Allows updating report template content and metadata"),
        REPORT_TEMPLATE_DELETE("Allows deleting report templates"),

        // === INTERNAL / TOOLING ===
        INTERNAL_API("Grants access to internal pagination and search endpoints not used by the frontend"),

        // === BACKUP ===
        BACKUP_TRIGGER("Allows viewing the backup list and triggering a new manual pg_dump backup"),
        BACKUP_CREATE("Allows uploading an external .dump file as a backup"),
        BACKUP_RESTORE("Allows restoring the database from a listed backup"),
        BACKUP_DELETE("Allows deleting a backup record and its file"),

        // === AUDIT RESET ===
        AUDIT_LOGS_RESET("Allows deleting Envers audit rows older than the configured retention window"),

        // === TEST / MISC ===
        TEST_PING("Enables the test ping functionality for system health checks");

        private final String description;

        Authorities(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }

    // === String constants ===
    public static final String ADMIN_ACCESS              = Authorities.ADMIN_ACCESS.name();
    public static final String USER_READ                 = Authorities.USER_READ.name();
    public static final String USER_UPDATE_INFO          = Authorities.USER_UPDATE_INFO.name();
    public static final String USER_UPDATE_EMAIL         = Authorities.USER_UPDATE_EMAIL.name();
    public static final String USER_DELETE               = Authorities.USER_DELETE.name();
    public static final String USER_CREATE               = Authorities.USER_CREATE.name();
    public static final String USER_RESET_PASS           = Authorities.USER_RESET_PASS.name();
    public static final String USER_ENABLE               = Authorities.USER_ENABLE.name();
    public static final String USER_ASSIGN_ROLE          = Authorities.USER_ASSIGN_ROLE.name();
    public static final String ROLE_CREATE               = Authorities.ROLE_CREATE.name();
    public static final String ROLE_READ                 = Authorities.ROLE_READ.name();
    public static final String ROLE_UPDATE               = Authorities.ROLE_UPDATE.name();
    public static final String ROLE_DELETE               = Authorities.ROLE_DELETE.name();
    public static final String ROLE_ASSIGN_PERMISSION    = Authorities.ROLE_ASSIGN_PERMISSION.name();
    public static final String PERMISSION_CREATE         = Authorities.PERMISSION_CREATE.name();
    public static final String PERMISSION_READ           = Authorities.PERMISSION_READ.name();
    public static final String PERMISSION_UPDATE         = Authorities.PERMISSION_UPDATE.name();
    public static final String PERMISSION_DELETE         = Authorities.PERMISSION_DELETE.name();
    public static final String DEPT_CREATE               = Authorities.DEPT_CREATE.name();
    public static final String DEPT_READ                 = Authorities.DEPT_READ.name();
    public static final String DEPT_UPDATE               = Authorities.DEPT_UPDATE.name();
    public static final String DEPT_DELETE               = Authorities.DEPT_DELETE.name();
    public static final String ANTI_INFECTIVES_CREATE    = Authorities.ANTI_INFECTIVES_CREATE.name();
    public static final String ANTI_INFECTIVES_READ      = Authorities.ANTI_INFECTIVES_READ.name();
    public static final String ANTI_INFECTIVES_UPDATE    = Authorities.ANTI_INFECTIVES_UPDATE.name();
    public static final String ANTI_INFECTIVES_DELETE    = Authorities.ANTI_INFECTIVES_DELETE.name();
    public static final String TREATMENT_CREATE          = Authorities.TREATMENT_CREATE.name();
    public static final String TREATMENT_READ            = Authorities.TREATMENT_READ.name();
    public static final String TREATMENT_UPDATE          = Authorities.TREATMENT_UPDATE.name();
    public static final String TREATMENT_DELETE          = Authorities.TREATMENT_DELETE.name();
    public static final String COMMON_PATHOGENS_CREATE   = Authorities.COMMON_PATHOGENS_CREATE.name();
    public static final String COMMON_PATHOGENS_READ     = Authorities.COMMON_PATHOGENS_READ.name();
    public static final String COMMON_PATHOGENS_UPDATE   = Authorities.COMMON_PATHOGENS_UPDATE.name();
    public static final String COMMON_PATHOGENS_DELETE   = Authorities.COMMON_PATHOGENS_DELETE.name();
    public static final String MED_DOSE_CREATE           = Authorities.MED_DOSE_CREATE.name();
    public static final String MED_DOSE_READ             = Authorities.MED_DOSE_READ.name();
    public static final String MED_DOSE_UPDATE           = Authorities.MED_DOSE_UPDATE.name();
    public static final String MED_DOSE_DELETE           = Authorities.MED_DOSE_DELETE.name();
    public static final String UNIT_DOSES_CREATE         = Authorities.UNIT_DOSES_CREATE.name();
    public static final String UNIT_DOSES_READ           = Authorities.UNIT_DOSES_READ.name();
    public static final String UNIT_DOSES_UPDATE         = Authorities.UNIT_DOSES_UPDATE.name();
    public static final String UNIT_DOSES_DELETE         = Authorities.UNIT_DOSES_DELETE.name();
    public static final String ROUTE_CREATE              = Authorities.ROUTE_CREATE.name();
    public static final String ROUTE_READ                = Authorities.ROUTE_READ.name();
    public static final String ROUTE_UPDATE              = Authorities.ROUTE_UPDATE.name();
    public static final String ROUTE_DELETE              = Authorities.ROUTE_DELETE.name();
    public static final String SYSTEM_CREATE             = Authorities.SYSTEM_CREATE.name();
    public static final String SYSTEM_READ               = Authorities.SYSTEM_READ.name();
    public static final String SYSTEM_UPDATE             = Authorities.SYSTEM_UPDATE.name();
    public static final String SYSTEM_DELETE             = Authorities.SYSTEM_DELETE.name();
    public static final String TYPE_CREATE               = Authorities.TYPE_CREATE.name();
    public static final String TYPE_READ                 = Authorities.TYPE_READ.name();
    public static final String TYPE_UPDATE               = Authorities.TYPE_UPDATE.name();
    public static final String TYPE_DELETE               = Authorities.TYPE_DELETE.name();
    public static final String EVENT_TYPE_READ           = Authorities.EVENT_TYPE_READ.name();
    public static final String AUDIT_SNAPSHOT_READ        = Authorities.AUDIT_SNAPSHOT_READ.name();
    public static final String AUDIT_HISTORY_READ         = Authorities.AUDIT_HISTORY_READ.name();
    public static final String CATEGORY_RESTRICTOR_CREATE  = Authorities.CATEGORY_RESTRICTOR_CREATE.name();
    public static final String CATEGORY_RESTRICTOR_READ    = Authorities.CATEGORY_RESTRICTOR_READ.name();
    public static final String CATEGORY_RESTRICTOR_UPDATE  = Authorities.CATEGORY_RESTRICTOR_UPDATE.name();
    public static final String CATEGORY_RESTRICTOR_DELETE  = Authorities.CATEGORY_RESTRICTOR_DELETE.name();
    public static final String REPORT_ACCESS                = Authorities.REPORT_ACCESS.name();
    public static final String REPORT_TEMPLATE_CREATE       = Authorities.REPORT_TEMPLATE_CREATE.name();
    public static final String REPORT_TEMPLATE_READ         = Authorities.REPORT_TEMPLATE_READ.name();
    public static final String REPORT_TEMPLATE_UPDATE       = Authorities.REPORT_TEMPLATE_UPDATE.name();
    public static final String REPORT_TEMPLATE_DELETE       = Authorities.REPORT_TEMPLATE_DELETE.name();
    public static final String BACKUP_TRIGGER             = Authorities.BACKUP_TRIGGER.name();
    public static final String BACKUP_CREATE              = Authorities.BACKUP_CREATE.name();
    public static final String BACKUP_RESTORE             = Authorities.BACKUP_RESTORE.name();
    public static final String BACKUP_DELETE              = Authorities.BACKUP_DELETE.name();
    public static final String AUDIT_LOGS_RESET           = Authorities.AUDIT_LOGS_RESET.name();
    public static final String INTERNAL_API              = Authorities.INTERNAL_API.name();
    public static final String TEST_PING                 = Authorities.TEST_PING.name();

    // === Utility ===
    public static List<String> getAllAuthorities() {
        return Arrays.stream(Authorities.values())
                .map(Enum::name)
                .collect(Collectors.toList());
    }

    // === Annotation shortcuts ===

    // --- Admin ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('ADMIN_ACCESS')")
    public @interface CanAccessAdmin {}

    // --- User ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('USER_READ')")
    public @interface CanUserRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('USER_UPDATE_INFO')")
    public @interface CanUserUpdateInfo {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('USER_UPDATE_EMAIL')")
    public @interface CanUserUpdateEmail {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('USER_DELETE')")
    public @interface CanUserDelete {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('USER_CREATE')")
    public @interface CanUserCreate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('USER_RESET_PASS')")
    public @interface CanUserResetPass {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('USER_ENABLE')")
    public @interface CanUserEnable {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('USER_ASSIGN_ROLE')")
    public @interface CanUserAssignRole {}

    // --- Role ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('ROLE_CREATE')")
    public @interface CanRoleCreate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('ROLE_READ')")
    public @interface CanRoleRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('ROLE_UPDATE')")
    public @interface CanRoleUpdate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('ROLE_DELETE')")
    public @interface CanRoleDelete {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('ROLE_ASSIGN_PERMISSION')")
    public @interface CanRoleAssignPermission {}

    // --- Permission ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('PERMISSION_CREATE')")
    public @interface CanPermissionCreate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('PERMISSION_READ')")
    public @interface CanPermissionRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('PERMISSION_UPDATE')")
    public @interface CanPermissionUpdate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('PERMISSION_DELETE')")
    public @interface CanPermissionDelete {}

    // --- Department ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('DEPT_CREATE')")
    public @interface CanDeptCreate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('DEPT_READ')")
    public @interface CanDeptRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('DEPT_UPDATE')")
    public @interface CanDeptUpdate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('DEPT_DELETE')")
    public @interface CanDeptDelete {}

    // --- Anti-Infectives ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('ANTI_INFECTIVES_CREATE')")
    public @interface CanAntiInfectivesCreate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('ANTI_INFECTIVES_READ')")
    public @interface CanAntiInfectivesRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('ANTI_INFECTIVES_UPDATE')")
    public @interface CanAntiInfectivesUpdate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('ANTI_INFECTIVES_DELETE')")
    public @interface CanAntiInfectivesDelete {}

    // --- Treatment ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('TREATMENT_CREATE')")
    public @interface CanTreatmentCreate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('TREATMENT_READ')")
    public @interface CanTreatmentRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('TREATMENT_UPDATE')")
    public @interface CanTreatmentUpdate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('TREATMENT_DELETE')")
    public @interface CanTreatmentDelete {}

    // --- Common Pathogens ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('COMMON_PATHOGENS_CREATE')")
    public @interface CanCommonPathogensCreate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('COMMON_PATHOGENS_READ')")
    public @interface CanCommonPathogensRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('COMMON_PATHOGENS_UPDATE')")
    public @interface CanCommonPathogensUpdate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('COMMON_PATHOGENS_DELETE')")
    public @interface CanCommonPathogensDelete {}

    // --- Med Dose ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('MED_DOSE_CREATE')")
    public @interface CanMedDoseCreate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('MED_DOSE_READ')")
    public @interface CanMedDoseRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('MED_DOSE_UPDATE')")
    public @interface CanMedDoseUpdate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('MED_DOSE_DELETE')")
    public @interface CanMedDoseDelete {}

    // --- Unit Doses ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('UNIT_DOSES_CREATE')")
    public @interface CanUnitDosesCreate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('UNIT_DOSES_READ')")
    public @interface CanUnitDosesRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('UNIT_DOSES_UPDATE')")
    public @interface CanUnitDosesUpdate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('UNIT_DOSES_DELETE')")
    public @interface CanUnitDosesDelete {}

    // --- Route ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('ROUTE_CREATE')")
    public @interface CanRouteCreate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('ROUTE_READ')")
    public @interface CanRouteRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('ROUTE_UPDATE')")
    public @interface CanRouteUpdate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('ROUTE_DELETE')")
    public @interface CanRouteDelete {}

    // --- System ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('SYSTEM_CREATE')")
    public @interface CanSystemCreate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('SYSTEM_READ')")
    public @interface CanSystemRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('SYSTEM_UPDATE')")
    public @interface CanSystemUpdate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('SYSTEM_DELETE')")
    public @interface CanSystemDelete {}

    // --- Type ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('TYPE_CREATE')")
    public @interface CanTypeCreate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('TYPE_READ')")
    public @interface CanTypeRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('TYPE_UPDATE')")
    public @interface CanTypeUpdate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('TYPE_DELETE')")
    public @interface CanTypeDelete {}

    // --- Event Type ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('EVENT_TYPE_READ')")
    public @interface CanEventTypeRead {}

    // --- Audit ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('AUDIT_SNAPSHOT_READ')")
    public @interface CanAuditSnapshotRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('AUDIT_HISTORY_READ')")
    public @interface CanAuditHistoryRead {}

    // --- Category Restrictor ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('CATEGORY_RESTRICTOR_CREATE')")
    public @interface CanCategoryRestrictorCreate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('CATEGORY_RESTRICTOR_READ')")
    public @interface CanCategoryRestrictorRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('CATEGORY_RESTRICTOR_UPDATE')")
    public @interface CanCategoryRestrictorUpdate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('CATEGORY_RESTRICTOR_DELETE')")
    public @interface CanCategoryRestrictorDelete {}

    // --- Reports ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('REPORT_ACCESS')")
    public @interface CanAccessReports {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('REPORT_TEMPLATE_CREATE')")
    public @interface CanReportTemplateCreate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('REPORT_TEMPLATE_READ')")
    public @interface CanReportTemplateRead {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('REPORT_TEMPLATE_UPDATE')")
    public @interface CanReportTemplateUpdate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('REPORT_TEMPLATE_DELETE')")
    public @interface CanReportTemplateDelete {}

    // --- Backup ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('BACKUP_TRIGGER')")
    public @interface CanBackupTrigger {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('BACKUP_CREATE')")
    public @interface CanBackupCreate {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('BACKUP_RESTORE')")
    public @interface CanBackupRestore {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('BACKUP_DELETE')")
    public @interface CanBackupDelete {}

    // --- Audit Reset ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('AUDIT_LOGS_RESET')")
    public @interface CanAuditLogsReset {}

    // --- Internal API ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('INTERNAL_API')")
    public @interface CanUseInternalApi {}

    // --- Test ---
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @PreAuthorize("hasAuthority('TEST_PING')")
    public @interface CanPing {}
}
