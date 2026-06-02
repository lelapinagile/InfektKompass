// ─── Revision Type ────────────────────────────────────────────────────────────

export type AuditRevisionType = "ADD" | "MOD" | "DEL";

// ─── Generic Audit History Entry ──────────────────────────────────────────────

/**
 * Returned by GET /api/audit/{entityPath}/{id}
 * Array items are sorted by revisionId descending (newest first).
 */
export interface AuditHistoryEntry<T> {
  entity: T;
  revisionId: number;
  /** ISO-8601 LocalDateTime without timezone offset, e.g. "2025-11-03T14:32:10" */
  timestamp: string;
  /** Username of the user who triggered the change; may be null */
  modifiedBy: string | null;
  revisionType: AuditRevisionType;
}

// ─── Revision Snapshot ────────────────────────────────────────────────────────

/**
 * Returned by GET /api/audit/revision/{revId}
 * Keys are Java class names (e.g. "User", "Role", "RolePermission").
 */
export type RevisionSnapshot = Record<string, Record<string, unknown>[]>;

// ─── Per-Entity Audit Shapes ──────────────────────────────────────────────────

// ── Usermanagement ─────────────────────────────────────────────────────────────

export interface AuditDepartment {
  departmentId: number;
  name: string;
  comment: string | null;
  /** parentDepartment is @JsonBackReference – not included in the response */
  childDepartments: AuditDepartment[];
}

export interface AuditPermission {
  permissionId: number;
  name: string;
  description: string | null;
}

export interface AuditRole {
  roleId: number;
  name: string;
  description: string | null;
}

export interface AuditUser {
  userId: number;
  firstname: string;
  lastname: string;
  email: string;
  createdAt: string | null;
  isEnabled: boolean;
  isVerified: boolean;
  mustChangePassword: boolean;
  totpEnabled: boolean;
  memberships: AuditUserDepartment[];
}

export interface AuditUserDepartment {
  id: number;
  user: AuditUser;
  department: AuditDepartment;
  joinedAt: string;
}

export interface AuditUserRole {
  id: number;
  user: AuditUser;
  role: AuditRole;
  /** userId of the granting user – may be null */
  grantedFrom: number | null;
  grantedAt: string;
}

export interface AuditRolePermission {
  id: number;
  role: AuditRole;
  permission: AuditPermission;
}

// ── Datamanagement ─────────────────────────────────────────────────────────────

export interface AuditEventType {
  id: number;
  name: string;
  comment: string | null;
}

export interface AuditType {
  id: number;
  name: string;
  comment: string | null;
  diagnosis: string | null;
  duration: string | null;
  /** parentType is @JsonBackReference – not included in the response */
  childTypes: AuditType[];
}

export interface AuditSystem {
  id: number;
  name: string;
  comment: string | null;
}

export interface AuditCommonPathogen {
  id: number;
  name: string;
}

export interface AuditSystemTypeLink {
  id: number;
  type: AuditType;
  system: AuditSystem;
}

export interface AuditPathogenLink {
  id: number;
  type: AuditType;
  commonPathogen: AuditCommonPathogen;
}

export interface AuditCategoryRestrictor {
  id: number;
  name: string | null;
  color: string;
  description: string | null;
}

export interface AuditRoute {
  id: number;
  name: string;
}

export interface AuditUnitDose {
  id: number;
  name: string | null;
  adultDose: string | null;
  highDose: string | null;
  comment: string | null;
  categoryRestrictor: AuditCategoryRestrictor | null;
  /** Computed getter field derived from routeLinks */
  routes: AuditRoute[];
}

export interface AuditAntiInfective {
  id: number;
  activeIngredient: string | null;
  unitDoses: AuditUnitDose[];
}

/**
 * Corresponds to the `unit_doses_routes` entity path.
 * Note: the field is named `unitDoses` (not `unitDose`) reflecting the Java getter name.
 */
export interface AuditUnitDoseRouteLink {
  id: number;
  unitDoses: AuditUnitDose;
  route: AuditRoute;
}

export interface AuditMedDose {
  id: number;
  dose: string | null;
  rank: number | null;
  comment: string | null;
}

export interface AuditTreatment {
  id: number;
  comment: string | null;
  rank: number;
  medDoses: AuditMedDose[];
}

// ─── Entity Path Registry ─────────────────────────────────────────────────────

/** All audited entity paths registered on the backend (case-insensitive on the server). */
export const AUDIT_ENTITY_PATHS = [
  // Usermanagement
  { path: "users", label: "Users" },
  { path: "departments", label: "Departments" },
  { path: "permissions", label: "Permissions" },
  { path: "roles", label: "Roles" },
  { path: "user_departments", label: "User Departments" },
  { path: "user_roles", label: "User Roles" },
  { path: "role_permissions", label: "Role Permissions" },
  // Datamanagement
  { path: "event_types", label: "Event Types" },
  { path: "types", label: "Types" },
  { path: "systems", label: "Systems" },
  { path: "common_pathogens", label: "Common Pathogens" },
  { path: "system_type_links", label: "System–Type Links" },
  { path: "pathogen_links", label: "Pathogen Links" },
  { path: "treatments", label: "Treatments" },
  { path: "med_doses", label: "Med Doses" },
  { path: "anti_infectives", label: "Anti-Infectives" },
  { path: "categoryrestrictors", label: "Category Restrictors" },
  { path: "routes", label: "Routes" },
  { path: "unit_doses", label: "Unit Doses" },
  { path: "unit_doses_routes", label: "Unit Dose Routes" },
] as const;

export type AuditEntityPath = (typeof AUDIT_ENTITY_PATHS)[number]["path"];
