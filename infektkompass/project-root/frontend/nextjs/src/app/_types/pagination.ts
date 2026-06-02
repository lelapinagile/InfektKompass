// ─── Base Pagination Types ─────────────────────────────────────────────────────

export interface BasePageRequest {
  page?: number;        // 0-based page index (default: 0)
  size?: number;        // entries per page (default: 10)
  ascending?: boolean;  // sort direction (default: true = ASC)
  sortBy?: string;      // field to sort by
  useOrLogic?: boolean; // true = OR-combined filters (default: false = AND)
}

export interface PagedResponse<T> {
  content: T[];
  pageNumber: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface PageCountResponse {
  pageCount: number;
}

// ─── Datamanagement Request Types ─────────────────────────────────────────────

export interface AntiInfectivesPageRequest extends BasePageRequest {
  activeIngredient?: string;
  route?: string;
  unitDose?: string;
  categoryRestrictorId?: number;
}

export interface MedDosePageRequest extends BasePageRequest {
  dose?: string;
  treatmentId?: number;
  antiInfectiveId?: number;
  comment?: string;
}

export interface TreatmentPageRequest extends BasePageRequest {
  comment?: string;
  rank?: number;
  typeId?: number;
}

export interface TypePageRequest extends BasePageRequest {
  name?: string;
  eventTypeId?: number;
  systemId?: number;
  superdivisionId?: number;
  diagnosis?: string;
  duration?: string;
  isRoot?: boolean;
}

export interface UnitDosesPageRequest extends BasePageRequest {
  name?: string;
  adultDose?: string;
  highDose?: string;
  comment?: string;
  route?: string;
  activeIngredient?: string;
  antiInfectiveId?: number;
  categoryRestrictorId?: number;
}

export interface CategoryRestrictorsPageRequest extends BasePageRequest {
  name?: string;
  color?: string;
  description?: string;
}

export interface RoutePageRequest extends BasePageRequest {
  name?: string;
}

export interface SystemPageRequest extends BasePageRequest {
  name?: string;
  comment?: string;
}

export interface EventTypePageRequest extends BasePageRequest {
  name?: string;
  comment?: string;
}

export interface CommonPathogensPageRequest extends BasePageRequest {
  name?: string;
}

// ─── Usermanagement Request Types ─────────────────────────────────────────────

export interface UserPageRequest extends BasePageRequest {
  firstname?: string;
  lastname?: string;
  email?: string;
  roleId?: number;
  permissionId?: number;
}

export interface UserRolePageRequest extends BasePageRequest {
  // Default sort: sortBy="grantedAt", ascending=false
  userId?: number;
  roleId?: number;
  grantedFrom?: number;
}

export interface DepartmentPageRequest extends BasePageRequest {
  name?: string;
  isRoot?: boolean;
  parentId?: number;
}

export interface RolePageRequest extends BasePageRequest {
  name?: string;
}

export interface PermissionPageRequest extends BasePageRequest {
  name?: string;
}
