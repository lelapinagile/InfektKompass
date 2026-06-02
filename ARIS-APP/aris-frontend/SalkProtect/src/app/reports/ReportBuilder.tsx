"use client";

import React, { useCallback, useEffect, useRef, useState } from "react";
import useSWR from "swr";
import Navbar from "@/app/_components/NavBar";
import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";
import { PagedResponse } from "@/app/_types/pagination";
import styles from "@/styles/reports.module.css";
import shared from "@/styles/admin.shared.module.css";

// ─── Types ────────────────────────────────────────────────────────────────────

interface ReportTemplateInfo {
  id: number;
  displayName: string;
  description?: string;
  entityTypes: string[];
  custom: boolean;
}

interface EntityPickerConfig {
  endpoint: string;
  labelField: string | ((row: Record<string, unknown>) => string);
  idField: string;
  displayName: string;
}

const ENTITY_CONFIGS: Record<string, EntityPickerConfig> = {
  ANTI_INFECTIVES:      { endpoint: "/api/anti_infectives/search/page",    labelField: "activeIngredient", idField: "id", displayName: "Anti-Infectives" },
  PATHOGENS:            { endpoint: "/api/common_pathogens/search/page",    labelField: "name",             idField: "id", displayName: "Pathogens" },
  EVENTS:               { endpoint: "/api/event_types/search/page",         labelField: "name",             idField: "id", displayName: "Event Types" },
  MED_DOSES:            { endpoint: "/api/med_doses/search/page",           labelField: "name",             idField: "id", displayName: "Med Doses" },
  ROUTES:               { endpoint: "/api/routes/search/page",              labelField: "name",             idField: "id", displayName: "Routes" },
  SYSTEMS:              { endpoint: "/api/systems/search/page",             labelField: "name",             idField: "id", displayName: "Systems" },
  TREATMENTS:           { endpoint: "/api/treatments/search/page",          labelField: "name",             idField: "id", displayName: "Treatments" },
  TYPES:                { endpoint: "/api/types/search/page",               labelField: "name",             idField: "id", displayName: "Types" },
  UNIT_DOSES:           { endpoint: "/api/unit_doses/search/page",          labelField: "name",             idField: "id", displayName: "Unit Doses" },
  CATEGORY_RESTRICTORS: { endpoint: "/api/categoryrestrictors/search/page", labelField: "name",             idField: "id", displayName: "Category Restrictors" },
  USERS:                { endpoint: "/api/users/search/page",               labelField: (r) => `${r.firstname} ${r.lastname}`, idField: "userId", displayName: "Users" },
  USER_ROLES:           { endpoint: "/api/users/userroles/search/page",     labelField: "id",               idField: "id", displayName: "User Roles" },
  ROLES:                { endpoint: "/api/roles/search/page",               labelField: "name",             idField: "roleId", displayName: "Roles" },
  PERMISSIONS:          { endpoint: "/api/permission/search/page",          labelField: "name",             idField: "id", displayName: "Permissions" },
  DEPARTMENTS:          { endpoint: "/api/departments/search/page",         labelField: "name",             idField: "departmentId", displayName: "Departments" },
};

const FILTER_KEY_MAP: Record<string, string> = {
  ANTI_INFECTIVES:      "antiInfectiveFilters",
  PATHOGENS:            "pathogenFilters",
  EVENTS:               "eventTypeFilters",
  MED_DOSES:            "medDoseFilters",
  ROUTES:               "routeFilters",
  SYSTEMS:              "systemFilters",
  TREATMENTS:           "treatmentFilters",
  TYPES:                "typeFilters",
  UNIT_DOSES:           "unitDoseFilters",
  CATEGORY_RESTRICTORS: "categoryRestrictorFilters",
  USERS:                "userFilters",
  USER_ROLES:           "userRoleFilters",
  ROLES:                "roleFilters",
  PERMISSIONS:          "permissionFilters",
  DEPARTMENTS:          "departmentFilters",
};

function getLabel(row: Record<string, unknown>, labelField: string | ((r: Record<string, unknown>) => string)): string {
  if (typeof labelField === "function") return labelField(row) as string;
  return String(row[labelField] ?? "—");
}

// ─── Template Selector (paginated) ────────────────────────────────────────────

interface TemplateSelectorProps {
  selectedId: number | null;
  onSelect: (template: ReportTemplateInfo) => void;
  fetchWithCsrf: ReturnType<typeof useFetchWithCsrf>;
}

function TemplateSelector({ selectedId, onSelect, fetchWithCsrf }: TemplateSelectorProps) {
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState("");
  const [filter, setFilter] = useState<"all" | "system" | "custom">("all");
  const pageSize = 6;

  const customParam = filter === "custom" ? true : filter === "system" ? false : undefined;

  const { data } = useSWR<PagedResponse<ReportTemplateInfo>>(
    ["/api/reports/templates/search/page", page, search, filter],
    async () => {
      const res = await fetchWithCsrf("/api/reports/templates/search/page", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          page,
          size: pageSize,
          sortBy: "displayName",
          ascending: true,
          displayName: search.trim() || undefined,
          custom: customParam,
        }),
      });
      return res.json();
    }
  );

  const templates = data?.content ?? [];
  const totalPages = data?.totalPages ?? 1;
  const isLast = data?.last ?? true;

  return (
    <div>
      <input
        className={`${shared.input} ${styles.sectionSearch}`}
        placeholder="Search templates…"
        value={search}
        onChange={(e) => { setSearch(e.target.value); setPage(0); }}
        style={{ marginBottom: 8, width: "100%" }}
      />
      <div className={styles.formatToggle} style={{ marginBottom: 8 }}>
        {(["all", "system", "custom"] as const).map((opt) => (
          <button
            key={opt}
            type="button"
            className={`${styles.formatBtn} ${filter === opt ? styles.formatBtnActive : ""}`}
            onClick={() => { setFilter(opt); setPage(0); }}
          >
            {opt.charAt(0).toUpperCase() + opt.slice(1)}
          </button>
        ))}
      </div>
      <div style={{ display: "flex", flexDirection: "column", gap: 4 }}>
        {templates.map((t) => (
          <button
            key={t.id}
            type="button"
            className={styles.templateOption}
            style={selectedId === t.id ? { background: "rgba(0,80,158,0.08)", color: "var(--uk-blue)" } : undefined}
            onClick={() => onSelect(t)}
          >
            <span style={{ flex: 1, textAlign: "left" }}>{t.displayName}</span>
            <span className={t.custom ? styles.templateBadgeCustom : styles.templateBadgeSystem}>
              {t.custom ? "Custom" : "System"}
            </span>
            {selectedId === t.id && <span style={{ fontSize: "0.7rem", opacity: 0.7 }}>selected</span>}
          </button>
        ))}
        {templates.length === 0 && (
          <p style={{ fontSize: "0.85rem", color: "var(--gray-text)", textAlign: "center", margin: "8px 0" }}>
            No templates found.
          </p>
        )}
      </div>
      {totalPages > 1 && (
        <div className={styles.sectionPagination} style={{ marginTop: 8, justifyContent: "center" }}>
          <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={() => setPage((p) => Math.max(0, p - 1))} disabled={page === 0}>←</button>
          <span className={styles.pageInfo}>{page + 1} / {totalPages}</span>
          <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={() => setPage((p) => p + 1)} disabled={isLast}>→</button>
        </div>
      )}
    </div>
  );
}

// ─── Entity Picker section ────────────────────────────────────────────────────

interface EntitySectionProps {
  entityType: string;
  config: EntityPickerConfig;
  selectedIds: number[];
  onSelectionChange: (ids: number[]) => void;
  selectAll: boolean;
  onSelectAllChange: (v: boolean) => void;
  fetchWithCsrf: ReturnType<typeof useFetchWithCsrf>;
}

function EntitySection({ entityType, config, selectedIds, onSelectionChange, selectAll, onSelectAllChange, fetchWithCsrf }: EntitySectionProps) {
  const [open, setOpen] = useState(false);
  const [search, setSearch] = useState("");
  const [page, setPage] = useState(0);
  const [ascending, setAscending] = useState(true);
  const pageSize = 8;

  const { data } = useSWR<PagedResponse<Record<string, unknown>>>(
    open && !selectAll ? [config.endpoint, page, search, entityType, ascending] : null,
    async () => {
      const body: Record<string, unknown> = { page, size: pageSize, sortBy: null, ascending };
      if (search.trim()) {
        if (entityType === "ANTI_INFECTIVES") {
          body.activeIngredient = search.trim();
        } else if (entityType === "USERS") {
          body.firstname = search.trim();
        } else {
          body.name = search.trim();
        }
      }
      const res = await fetchWithCsrf(config.endpoint, {
        method: "POST",
        body: JSON.stringify(body),
      });
      return res.json();
    }
  );

  const rows = data?.content ?? [];
  const totalPages = data?.totalPages ?? 1;

  const toggleRow = (id: number) => {
    if (selectedIds.includes(id)) {
      onSelectionChange(selectedIds.filter((x) => x !== id));
    } else {
      onSelectionChange([...selectedIds, id]);
    }
  };

  const toggleAllPage = () => {
    const pageIds = rows.map((r) => r[config.idField] as number);
    const allSelected = pageIds.every((id) => selectedIds.includes(id));
    if (allSelected) {
      onSelectionChange(selectedIds.filter((id) => !pageIds.includes(id)));
    } else {
      onSelectionChange(Array.from(new Set([...selectedIds, ...pageIds])));
    }
  };

  const pageIds = rows.map((r) => r[config.idField] as number);
  const allPageSelected = pageIds.length > 0 && pageIds.every((id) => selectedIds.includes(id));
  const badgeText = selectAll ? "All" : selectedIds.length > 0 ? String(selectedIds.length) : null;

  return (
    <div className={styles.entitySection}>
      <button className={styles.sectionHeader} onClick={() => setOpen((o) => !o)} type="button">
        <span className={styles.sectionChevron}>{open ? "▾" : "▸"}</span>
        <span className={styles.sectionTitle}>{config.displayName}</span>
        {badgeText && (
          <span className={selectAll ? `${styles.sectionBadge} ${styles.sectionBadgeAll}` : styles.sectionBadge}>
            {badgeText} selected
          </span>
        )}
      </button>

      {open && (
        <div className={styles.sectionBody}>
          {selectAll ? (
            <div className={styles.selectAllBanner}>
              <span>All entries included in report</span>
              <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={() => onSelectAllChange(false)} type="button">
                Pick specific entries
              </button>
            </div>
          ) : (
            <>
              <div className={styles.sectionToolbar}>
                <input
                  className={`${shared.input} ${styles.sectionSearch}`}
                  placeholder={`Search ${config.displayName.toLowerCase()}…`}
                  value={search}
                  onChange={(e) => { setSearch(e.target.value); setPage(0); }}
                />
                <div className={styles.sortToggle}>
                  <button type="button" className={`${styles.sortBtn} ${ascending ? styles.sortBtnActive : ""}`} onClick={() => { setAscending(true); setPage(0); }} title="Sort ascending">A→Z</button>
                  <button type="button" className={`${styles.sortBtn} ${!ascending ? styles.sortBtnActive : ""}`} onClick={() => { setAscending(false); setPage(0); }} title="Sort descending">Z→A</button>
                </div>
              </div>
              <div className={shared.tableWrapper}>
                <table className={shared.table}>
                  <thead>
                    <tr>
                      <th style={{ width: 36 }}>
                        <input type="checkbox" checked={allPageSelected} onChange={toggleAllPage} />
                      </th>
                      <th>Name</th>
                    </tr>
                  </thead>
                  <tbody>
                    {rows.map((row) => {
                      const id = row[config.idField] as number;
                      return (
                        <tr key={id} className={selectedIds.includes(id) ? styles.rowSelected : ""}>
                          <td><input type="checkbox" checked={selectedIds.includes(id)} onChange={() => toggleRow(id)} /></td>
                          <td>{getLabel(row, config.labelField)}</td>
                        </tr>
                      );
                    })}
                    {rows.length === 0 && (
                      <tr><td colSpan={2} style={{ textAlign: "center", color: "var(--gray-text)" }}>No results</td></tr>
                    )}
                  </tbody>
                </table>
              </div>
              <div className={styles.sectionFooter}>
                {totalPages > 1 && (
                  <div className={styles.sectionPagination}>
                    <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={() => setPage((p) => Math.max(0, p - 1))} disabled={page === 0}>←</button>
                    <span className={styles.pageInfo}>{page + 1} / {totalPages}</span>
                    <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={() => setPage((p) => p + 1)} disabled={page >= totalPages - 1}>→</button>
                  </div>
                )}
                <button type="button" className={`${shared.btn} ${shared.neutralBtn} ${styles.selectAllBtn}`} onClick={() => { onSelectionChange([]); onSelectAllChange(true); }}>
                  Select all for report
                </button>
              </div>
            </>
          )}
        </div>
      )}
    </div>
  );
}

// ─── Filter Entries collapsible wrapper ──────────────────────────────────────

interface FilterEntriesSectionProps {
  activeTemplate: ReportTemplateInfo;
  selections: Record<string, number[]>;
  selectAlls: Record<string, boolean>;
  setSelections: React.Dispatch<React.SetStateAction<Record<string, number[]>>>;
  setSelectAlls: React.Dispatch<React.SetStateAction<Record<string, boolean>>>;
  handleSelectionChange: (entityType: string, ids: number[]) => void;
  handleSelectAllChange: (entityType: string, v: boolean) => void;
  fetchWithCsrf: ReturnType<typeof useFetchWithCsrf>;
}

function FilterEntriesSection({
  activeTemplate, selections, selectAlls,
  setSelections, setSelectAlls,
  handleSelectionChange, handleSelectAllChange, fetchWithCsrf,
}: FilterEntriesSectionProps) {
  const [open, setOpen] = useState(false);

  const allSelected = activeTemplate.entityTypes.every((et) => selectAlls[et]);
  const anySelected = activeTemplate.entityTypes.some(
    (et) => selectAlls[et] || (selections[et]?.length ?? 0) > 0
  );

  return (
    <div className={`${styles.section} ${styles.filterEntriesOuter}`}>
      <button type="button" className={styles.filterEntriesToggle} onClick={() => setOpen((o) => !o)}>
        <span className={styles.filterEntriesToggleLeft}>
          <span className={styles.sectionChevron}>{open ? "▾" : "▸"}</span>
          <span className={styles.sectionLabel} style={{ margin: 0 }}>Filter entries</span>
        </span>
        {anySelected && (
          <span className={styles.sectionBadge} style={{ fontSize: "0.7rem" }}>
            {allSelected ? "All categories" : "Custom"}
          </span>
        )}
      </button>

      {open && (
        <div className={styles.filterEntriesBody}>
          <div className={styles.filterEntriesHeader}>
            <span />
            {allSelected ? (
              <button
                type="button"
                className={`${shared.btn} ${shared.neutralBtn} ${styles.selectAllCategoriesBtn}`}
                onClick={() => {
                  const cleared: Record<string, boolean> = {};
                  activeTemplate.entityTypes.forEach((et) => { cleared[et] = false; });
                  setSelectAlls(cleared);
                }}
              >
                Clear all
              </button>
            ) : (
              <button
                type="button"
                className={`${shared.btn} ${shared.neutralBtn} ${styles.selectAllCategoriesBtn}`}
                onClick={() => {
                  const all: Record<string, boolean> = {};
                  activeTemplate.entityTypes.forEach((et) => { all[et] = true; });
                  setSelectAlls(all);
                  setSelections({});
                }}
              >
                Select all categories
              </button>
            )}
          </div>
          {activeTemplate.entityTypes.map((entityType) => {
            const config = ENTITY_CONFIGS[entityType];
            if (!config) return null;
            return (
              <EntitySection
                key={entityType}
                entityType={entityType}
                config={config}
                selectedIds={selections[entityType] ?? []}
                onSelectionChange={(ids) => handleSelectionChange(entityType, ids)}
                selectAll={selectAlls[entityType] ?? false}
                onSelectAllChange={(v) => handleSelectAllChange(entityType, v)}
                fetchWithCsrf={fetchWithCsrf}
              />
            );
          })}
        </div>
      )}
    </div>
  );
}

// ─── Main ReportBuilder ───────────────────────────────────────────────────────

export default function ReportBuilder() {
  const fetchWithCsrf = useFetchWithCsrf();

  const [activeTemplate, setActiveTemplate] = useState<ReportTemplateInfo | null>(null);
  const [selections, setSelections] = useState<Record<string, number[]>>({});
  const [selectAlls, setSelectAlls] = useState<Record<string, boolean>>({});
  const [previewHtml, setPreviewHtml] = useState<string | null>(null);
  const [isPreviewLoading, setIsPreviewLoading] = useState(false);
  const [isDownloading, setIsDownloading] = useState(false);
  const [reportError, setReportError] = useState<string | null>(null);
  const [fileName, setFileName] = useState("report");
  const [format, setFormat] = useState<"pdf" | "excel">("pdf");

  const buildRequest = useCallback(
    (overrideSelections?: Record<string, number[]>, overrideSelectAlls?: Record<string, boolean>) => {
      const ids = overrideSelections ?? selections;
      const sas = overrideSelectAlls ?? selectAlls;
      const req: Record<string, unknown> = { templateId: activeTemplate?.id, fileName };
      activeTemplate?.entityTypes.forEach((entityType) => {
        const filterKey = FILTER_KEY_MAP[entityType];
        if (!filterKey) return;
        const selectedForType = ids[entityType] ?? [];
        if (sas[entityType]) {
          req[filterKey] = { size: 2000 };
        } else if (selectedForType.length > 0) {
          req[filterKey] = { ids: selectedForType, size: 2000 };
        }
      });
      return req;
    },
    [activeTemplate, selections, selectAlls, fileName]
  );

  const fetchPreview = useCallback(
    async (overrideSelections?: Record<string, number[]>, overrideSelectAlls?: Record<string, boolean>) => {
      if (!activeTemplate) return;
      setIsPreviewLoading(true);
      setReportError(null);
      try {
        const res = await fetchWithCsrf("/api/reports/preview", {
          method: "POST",
          body: JSON.stringify(buildRequest(overrideSelections, overrideSelectAlls)),
        });
        if (!res.ok) {
          setReportError(
            res.status === 403
              ? "You don't have permission to access one or more data types required by this report. Contact your administrator."
              : "Failed to load preview."
          );
          return;
        }
        setPreviewHtml(await res.text());
      } finally {
        setIsPreviewLoading(false);
      }
    },
    [activeTemplate, buildRequest, fetchWithCsrf]
  );

  const prevTemplateId = useRef<number | null>(null);
  useEffect(() => {
    if (activeTemplate && activeTemplate.id !== prevTemplateId.current) {
      prevTemplateId.current = activeTemplate.id;
      setSelections({});
      const allSelected: Record<string, boolean> = {};
      activeTemplate.entityTypes.forEach((et) => { allSelected[et] = true; });
      setSelectAlls(allSelected);
      fetchPreview({}, allSelected);
    }
  }, [activeTemplate, fetchPreview]);

  const handleTemplateSelect = (template: ReportTemplateInfo) => {
    if (template.id !== activeTemplate?.id) {
      setActiveTemplate(template);
      setPreviewHtml(null);
      setReportError(null);
    }
  };

  const handleSelectionChange = (entityType: string, ids: number[]) => {
    setSelections((prev) => ({ ...prev, [entityType]: ids }));
  };

  const handleSelectAllChange = (entityType: string, v: boolean) => {
    setSelectAlls((prev) => ({ ...prev, [entityType]: v }));
  };

  const handleDownload = async () => {
    if (!activeTemplate || isDownloading) return;
    setIsDownloading(true);
    setReportError(null);
    const endpoint = format === "excel" ? "/api/reports/generate/excel" : "/api/reports/generate";
    const extension = format === "excel" ? ".xlsx" : ".pdf";
    try {
      const res = await fetchWithCsrf(endpoint, {
        method: "POST",
        body: JSON.stringify(buildRequest()),
      });
      if (!res.ok) {
        setReportError(
          res.status === 403
            ? "You don't have permission to access one or more data types required by this report. Contact your administrator."
            : "Failed to generate report."
        );
        return;
      }
      const blob = await res.blob();
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = (fileName || "report") + extension;
      a.click();
      URL.revokeObjectURL(url);
    } finally {
      setIsDownloading(false);
    }
  };

  return (
    <div className={styles.page}>
      <Navbar />
      <div className={styles.layout}>
        {/* ── Left panel ── */}
        <aside className={styles.leftPanel}>
          <h1 className={styles.panelTitle}>Reports</h1>

          {/* Template selector */}
          <div className={styles.section}>
            <h2 className={styles.sectionLabel}>Template</h2>
            <TemplateSelector
              selectedId={activeTemplate?.id ?? null}
              onSelect={handleTemplateSelect}
              fetchWithCsrf={fetchWithCsrf}
            />
          </div>

          {/* File name */}
          {activeTemplate && (
            <div className={styles.section}>
              <h2 className={styles.sectionLabel}>File name</h2>
              <input
                className={shared.input}
                value={fileName}
                onChange={(e) => setFileName(e.target.value)}
                placeholder="report"
              />
            </div>
          )}

          {/* Entity pickers */}
          {activeTemplate && activeTemplate.entityTypes.length > 0 && (
            <FilterEntriesSection
              activeTemplate={activeTemplate}
              selections={selections}
              selectAlls={selectAlls}
              setSelections={setSelections}
              setSelectAlls={setSelectAlls}
              handleSelectionChange={handleSelectionChange}
              handleSelectAllChange={handleSelectAllChange}
              fetchWithCsrf={fetchWithCsrf}
            />
          )}

          {/* Actions */}
          {activeTemplate && (
            <div className={styles.actions}>
              <div className={styles.formatToggle}>
                <button type="button" className={`${styles.formatBtn} ${format === "pdf" ? styles.formatBtnActive : ""}`} onClick={() => setFormat("pdf")}>PDF</button>
                <button type="button" className={`${styles.formatBtn} ${format === "excel" ? styles.formatBtnActive : ""}`} onClick={() => setFormat("excel")}>Excel</button>
              </div>
              <button
                className={`${shared.btn} ${shared.neutralBtn}`}
                onClick={() => fetchPreview()}
                disabled={isPreviewLoading || format === "excel"}
                title={format === "excel" ? "Preview is only available for PDF" : undefined}
              >
                {isPreviewLoading ? "Loading…" : "Preview"}
              </button>
              <button
                className={`${shared.btn} ${shared.primaryBtn}`}
                onClick={handleDownload}
                disabled={isDownloading || (format === "pdf" && !previewHtml)}
              >
                {isDownloading ? "Generating…" : format === "excel" ? "Download Excel" : "Download PDF"}
              </button>
              {reportError && previewHtml && (
                <p style={{ color: "var(--danger)", fontSize: "0.85rem", margin: "8px 0 0" }}>{reportError}</p>
              )}
            </div>
          )}
        </aside>

        {/* ── Right panel ── */}
        <main className={styles.rightPanel}>
          {!activeTemplate && (
            <div className={styles.emptyState}><p>Select a template to see a preview.</p></div>
          )}
          {activeTemplate && isPreviewLoading && (
            <div className={styles.emptyState}><p>Loading preview…</p></div>
          )}
          {activeTemplate && !isPreviewLoading && !previewHtml && reportError && (
            <div className={styles.emptyState}>
              <p style={{ color: "var(--danger)", maxWidth: 360, textAlign: "center" }}>{reportError}</p>
            </div>
          )}
          {activeTemplate && !isPreviewLoading && previewHtml && (
            <iframe className={styles.previewFrame} srcDoc={previewHtml} title="Report preview" sandbox="allow-same-origin" />
          )}
        </main>
      </div>
    </div>
  );
}
