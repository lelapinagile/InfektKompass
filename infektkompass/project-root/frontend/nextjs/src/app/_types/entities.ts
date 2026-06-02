// ─── Shared sub-types ─────────────────────────────────────────────────────────

export interface SystemOption {
  id: number;
  name: string;
  comment: string;
}

export interface EventTypeRef {
  id: number;
  name: string;
}

export interface SystemRef {
  id: number;
  name: string;
}

// ─── Type (Prophylaxis / Therapy entry) – list view ──────────────────────────

export interface EntityType {
  id: number;
  name: string;
  comment?: string;
  diagnosis?: string;
  duration?: string;
  eventType?: EventTypeRef;
  system?: SystemRef;
}

// ─── Full detail response from GET /api/types/:id ────────────────────────────

export interface MedDose {
  id: number;
  dose: string;
  rank: number;
  comment?: string;
  antiInfectiveId: number;
}

export interface Treatment {
  id: number;
  comment?: string;
  rank: number;
  typeId: number;
  medDoses: MedDose[];
}

export interface EntityDetail {
  id: number;
  name: string;
  comment?: string;
  diagnosis?: string;
  duration?: string;
  eventTypeId?: number | null;
  superdivisionId?: number | null;
  systemIds: number[];
  commonPathogenIds: number[];
  treatments: Treatment[];
}

// ─── Tree response from GET /api/types/:id/children ──────────────────────────

export interface ChildType {
  id: number;
  name: string;
  childTypes: ChildType[];
}

export interface EntityTree {
  id: number;
  name: string;
  childTypes: ChildType[];
}

// ─── Lightweight name-only summary (from /search/page/names) ───────────────────

export interface TypeSummary {
  id: number;
  name: string;
}

export interface TypeSummaryPagedResponse {
  content: TypeSummary[];
  pageNumber: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

// ─── Paginated response ───────────────────────────────────────────────────────

export interface EntityPagedResponse {
  content: EntityType[];
  pageNumber: number;
  pageSize: number;
  totalElements: number;
  totalPages: number;
}

// ─── Search / page request ────────────────────────────────────────────────────

export interface TypePageRequest {
  page: number;
  size: number;
  sortBy: string;
  ascending: boolean;
  useOrLogic: boolean;
  name: string;
  eventTypeId: number | null;
  systemId: number | null;
  superdivisionId: number | null;
  diagnosis: string;
  duration: string;
  isRoot: boolean | null;
  commonPathogenId?: number | null;
}
