"use client";

import { useRef, useState } from "react";
import useSWR from "swr";
import { useFetchWithCsrf, getApiError } from "@/app/api/fetchWithCsrf";
import { useUser } from "@/app/_context/UserContext";
import AdminNav from "@/app/_components/AdminNav";
import Pagination from "@/app/_components/Pagination";
import { PagedResponse } from "@/app/_types/pagination";
import shared from "@/styles/admin.shared.module.css";
import styles from "@/styles/admin.report-templates.module.css";

// ─── Types ─────────────────────────────────────────────────────────────────────

const ENTITY_TYPE_FILTER_KEY: Record<string, string> = {
  ANTI_INFECTIVES: "antiInfectiveFilters",
  PATHOGENS: "pathogenFilters",
  EVENTS: "eventTypeFilters",
  MED_DOSES: "medDoseFilters",
  ROUTES: "routeFilters",
  SYSTEMS: "systemFilters",
  TREATMENTS: "treatmentFilters",
  TYPES: "typeFilters",
  UNIT_DOSES: "unitDoseFilters",
  CATEGORY_RESTRICTORS: "categoryRestrictorFilters",
  USERS: "userFilters",
  USER_ROLES: "userRoleFilters",
  ROLES: "roleFilters",
  PERMISSIONS: "permissionFilters",
  DEPARTMENTS: "departmentFilters",
};

const ENTITY_TYPE_OPTIONS = [
  "ANTI_INFECTIVES", "PATHOGENS", "EVENTS", "MED_DOSES", "ROUTES",
  "SYSTEMS", "TREATMENTS", "TYPES", "UNIT_DOSES", "CATEGORY_RESTRICTORS",
  "USERS", "USER_ROLES", "ROLES", "PERMISSIONS", "DEPARTMENTS",
];

const ENTITY_TYPE_LABELS: Record<string, string> = {
  ANTI_INFECTIVES: "Anti-Infectives",
  PATHOGENS: "Pathogens",
  EVENTS: "Event Types",
  MED_DOSES: "Med Doses",
  ROUTES: "Routes",
  SYSTEMS: "Systems",
  TREATMENTS: "Treatments",
  TYPES: "Types",
  UNIT_DOSES: "Unit Doses",
  CATEGORY_RESTRICTORS: "Category Restrictors",
  USERS: "Users",
  USER_ROLES: "User Roles",
  ROLES: "Roles",
  PERMISSIONS: "Permissions",
  DEPARTMENTS: "Departments",
};

interface ReportTemplate {
  id: number;
  displayName: string;
  description?: string;
  entityTypes: string[];
  custom: boolean;
  createdAt: string;
}

interface TemplateForm {
  displayName: string;
  description: string;
  entityTypes: string[];
  content: string;
}

const emptyForm = (): TemplateForm => ({
  displayName: "",
  description: "",
  entityTypes: [],
  content: "",
});

// ─── Upload modal ──────────────────────────────────────────────────────────────

interface UploadModalProps {
  onClose: () => void;
  onSaved: () => void;
  fetchWithCsrf: ReturnType<typeof useFetchWithCsrf>;
}

function UploadModal({ onClose, onSaved, fetchWithCsrf }: UploadModalProps) {
  const [step, setStep] = useState<"pick" | "meta" | "preview">("pick");
  const [fileContent, setFileContent] = useState("");
  const [previewHtml, setPreviewHtml] = useState("");
  const [isPreviewLoading, setIsPreviewLoading] = useState(false);
  const [previewError, setPreviewError] = useState("");
  const [form, setForm] = useState<TemplateForm>(emptyForm());
  const [saveError, setSaveError] = useState("");
  const [isSaving, setIsSaving] = useState(false);
  const fileInputRef = useRef<HTMLInputElement>(null);

  const handleFileChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const text = await file.text();
    setFileContent(text);
    setForm((f) => ({ ...f, displayName: f.displayName || file.name.replace(/\.html?$/, "") }));
  };

  const handlePreview = async () => {
    if (!fileContent.trim()) return;
    setIsPreviewLoading(true);
    setPreviewError("");
    try {
      const filters: Record<string, object> = {};
      for (const et of form.entityTypes) {
        const key = ENTITY_TYPE_FILTER_KEY[et];
        if (key) filters[key] = {};
      }
      const res = await fetchWithCsrf("/api/reports/preview", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ templateContent: fileContent, ...filters }),
      });
      if (!res.ok) {
        setPreviewError((await res.text()) || "Preview failed.");
        return;
      }
      setPreviewHtml(await res.text());
      setStep("preview");
    } finally {
      setIsPreviewLoading(false);
    }
  };

  const handleSave = async () => {
    if (!form.displayName.trim()) { setSaveError("Display name is required."); return; }
    setIsSaving(true);
    setSaveError("");
    try {
      const res = await fetchWithCsrf("/api/reports/templates", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ ...form, content: fileContent }),
      });
      if (!res.ok) {
        setSaveError(await getApiError(res, "Failed to save template."));
        return;
      }
      onSaved();
      onClose();
    } finally {
      setIsSaving(false);
    }
  };

  const toggleEntityType = (et: string) => {
    setForm((f) => ({
      ...f,
      entityTypes: f.entityTypes.includes(et)
        ? f.entityTypes.filter((x) => x !== et)
        : [...f.entityTypes, et],
    }));
  };

  return (
    <div style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,0.45)", zIndex: 1000, display: "flex", alignItems: "center", justifyContent: "center" }}>
      <div className={styles.uploadModal}>
        <h2 style={{ marginTop: 0, color: "var(--uk-blue)" }}>Upload Template</h2>

        {/* Step 1: Pick file */}
        {step === "pick" && (
          <>
            <div className={styles.dropZone} onClick={() => fileInputRef.current?.click()}>
              <input ref={fileInputRef} type="file" accept=".html" style={{ display: "none" }} onChange={handleFileChange} />
              {fileContent ? (
                <span className={styles.dropZoneReady}>File loaded — {(new Blob([fileContent]).size / 1024).toFixed(1)} KB</span>
              ) : (
                <span>Click to select a <strong>.html</strong> template file</span>
              )}
            </div>
            <div style={{ display: "flex", gap: 12, marginTop: 24, justifyContent: "flex-end" }}>
              <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={onClose}>Cancel</button>
              <button
                className={`${shared.btn} ${shared.primaryBtn}`}
                onClick={() => setStep("meta")}
                disabled={!fileContent}
              >
                Next →
              </button>
            </div>
          </>
        )}

        {/* Step 2: Metadata */}
        {step === "meta" && (
          <>
            <div style={{ display: "flex", flexDirection: "column", gap: 12 }}>
              <div>
                <label className={styles.fieldLabel}>Display Name</label>
                <input
                  className={shared.input}
                  value={form.displayName}
                  onChange={(e) => setForm({ ...form, displayName: e.target.value })}
                />
              </div>
              <div>
                <label className={styles.fieldLabel}>Description <span style={{ color: "var(--gray-text)" }}>(optional)</span></label>
                <textarea
                  className={`${shared.input} ${styles.textarea}`}
                  value={form.description}
                  onChange={(e) => setForm({ ...form, description: e.target.value })}
                  rows={3}
                />
              </div>
              <div>
                <label className={styles.fieldLabel}>Entity Types used by this template</label>
                <div className={styles.entityTypeGrid}>
                  {ENTITY_TYPE_OPTIONS.map((et) => (
                    <label key={et} className={styles.entityTypeCheckbox}>
                      <input
                        type="checkbox"
                        checked={form.entityTypes.includes(et)}
                        onChange={() => toggleEntityType(et)}
                      />
                      <span>{ENTITY_TYPE_LABELS[et]}</span>
                    </label>
                  ))}
                </div>
              </div>
            </div>
            {previewError && <p className={styles.errorMsg}>{previewError}</p>}
            <div style={{ display: "flex", gap: 12, marginTop: 24, justifyContent: "flex-end" }}>
              <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={() => setStep("pick")}>← Back</button>
              <button
                className={`${shared.btn} ${shared.primaryBtn}`}
                onClick={handlePreview}
                disabled={!form.displayName.trim() || isPreviewLoading}
              >
                {isPreviewLoading ? "Loading preview…" : "Preview →"}
              </button>
            </div>
          </>
        )}

        {/* Step 3: Preview + confirm upload */}
        {step === "preview" && (
          <>
            <p style={{ color: "var(--gray-text)", fontSize: "0.85rem", margin: "0 0 8px" }}>
              Template validated. Review the preview below, then confirm the upload.
            </p>
            <iframe
              className={styles.previewFrame}
              srcDoc={previewHtml}
              title="Template preview"
              sandbox="allow-same-origin"
            />
            {saveError && <p className={styles.errorMsg}>{saveError}</p>}
            <div style={{ display: "flex", gap: 12, marginTop: 16, justifyContent: "flex-end" }}>
              <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={() => setStep("meta")} disabled={isSaving}>← Back</button>
              <button className={`${shared.btn} ${shared.primaryBtn}`} onClick={handleSave} disabled={isSaving}>
                {isSaving ? "Uploading…" : "Upload"}
              </button>
            </div>
          </>
        )}
      </div>
    </div>
  );
}

// ─── Edit modal ────────────────────────────────────────────────────────────────

interface EditModalProps {
  template: ReportTemplate;
  onClose: () => void;
  onSaved: () => void;
  fetchWithCsrf: ReturnType<typeof useFetchWithCsrf>;
}

function EditModal({ template, onClose, onSaved, fetchWithCsrf }: EditModalProps) {
  const [form, setForm] = useState<TemplateForm>({
    displayName: template.displayName,
    description: template.description ?? "",
    entityTypes: template.entityTypes,
    content: "",
  });
  const [replaceContent, setReplaceContent] = useState(false);
  const [newContent, setNewContent] = useState("");
  const [previewHtml, setPreviewHtml] = useState("");
  const [isPreviewLoading, setIsPreviewLoading] = useState(false);
  const [previewError, setPreviewError] = useState("");
  const [showPreview, setShowPreview] = useState(false);
  const [saveError, setSaveError] = useState("");
  const [isSaving, setIsSaving] = useState(false);
  const fileInputRef = useRef<HTMLInputElement>(null);

  const handleFileChange = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setNewContent(await file.text());
    setPreviewHtml("");
    setShowPreview(false);
  };

  const handlePreview = async () => {
    const content = replaceContent ? newContent : undefined;
    if (replaceContent && !content) return;
    setIsPreviewLoading(true);
    setPreviewError("");
    try {
      const body: Record<string, unknown> = replaceContent
        ? { templateContent: content }
        : { templateId: template.id };
      const res = await fetchWithCsrf("/api/reports/preview", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(body),
      });
      if (!res.ok) {
        setPreviewError((await res.text()) || "Preview failed.");
        return;
      }
      setPreviewHtml(await res.text());
      setShowPreview(true);
    } finally {
      setIsPreviewLoading(false);
    }
  };

  const toggleEntityType = (et: string) => {
    setForm((f) => ({
      ...f,
      entityTypes: f.entityTypes.includes(et)
        ? f.entityTypes.filter((x) => x !== et)
        : [...f.entityTypes, et],
    }));
  };

  const handleSave = async () => {
    if (!form.displayName.trim()) { setSaveError("Display name is required."); return; }
    if (form.entityTypes.length === 0) { setSaveError("Select at least one entity type."); return; }
    if (replaceContent && !newContent.trim()) { setSaveError("New content file is empty."); return; }
    setIsSaving(true);
    setSaveError("");
    try {
      const res = await fetchWithCsrf(`/api/reports/templates/${template.id}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          displayName: form.displayName,
          description: form.description,
          entityTypes: form.entityTypes,
          content: replaceContent ? newContent : form.content,
        }),
      });
      if (!res.ok) { setSaveError(await getApiError(res, "Failed to save.")); return; }
      onSaved();
      onClose();
    } finally {
      setIsSaving(false);
    }
  };

  return (
    <div style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,0.45)", zIndex: 1000, display: "flex", alignItems: "center", justifyContent: "center" }}>
      <div className={styles.uploadModal} style={{ maxHeight: "90vh", overflowY: "auto" }}>
        <h2 style={{ marginTop: 0, color: "var(--uk-blue)" }}>Edit Template</h2>

        <div style={{ display: "flex", flexDirection: "column", gap: 12 }}>
          <div>
            <label className={styles.fieldLabel}>Display Name</label>
            <input className={shared.input} value={form.displayName} onChange={(e) => setForm({ ...form, displayName: e.target.value })} disabled={isSaving} />
          </div>
          <div>
            <label className={styles.fieldLabel}>Description <span style={{ color: "var(--gray-text)" }}>(optional)</span></label>
            <textarea className={`${shared.input} ${styles.textarea}`} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} disabled={isSaving} rows={2} />
          </div>
          <div>
            <label className={styles.fieldLabel}>Entity Types</label>
            <div className={styles.entityTypeGrid}>
              {ENTITY_TYPE_OPTIONS.map((et) => (
                <label key={et} className={styles.entityTypeCheckbox}>
                  <input type="checkbox" checked={form.entityTypes.includes(et)} onChange={() => toggleEntityType(et)} disabled={isSaving} />
                  <span>{ENTITY_TYPE_LABELS[et]}</span>
                </label>
              ))}
            </div>
          </div>
          <div>
            <label className={styles.fieldLabel}>
              <input type="checkbox" checked={replaceContent} onChange={(e) => setReplaceContent(e.target.checked)} style={{ marginRight: 6 }} />
              Replace template file
            </label>
            {replaceContent && (
              <div style={{ marginTop: 8 }}>
                <input ref={fileInputRef} type="file" accept=".html" onChange={handleFileChange} />
                {newContent && (
                  <>
                    <button type="button" className={`${shared.btn} ${shared.neutralBtn}`} style={{ marginTop: 8 }} onClick={handlePreview} disabled={isPreviewLoading}>
                      {isPreviewLoading ? "Loading…" : "Preview new file"}
                    </button>
                    {previewError && <p className={styles.errorMsg}>{previewError}</p>}
                    {showPreview && previewHtml && (
                      <iframe className={styles.previewFrame} srcDoc={previewHtml} title="Preview" sandbox="allow-same-origin" style={{ marginTop: 8 }} />
                    )}
                  </>
                )}
              </div>
            )}
          </div>
        </div>

        {saveError && <p className={styles.errorMsg}>{saveError}</p>}
        <div style={{ display: "flex", gap: 12, marginTop: 24, justifyContent: "flex-end" }}>
          <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={onClose} disabled={isSaving}>Cancel</button>
          <button className={`${shared.btn} ${shared.primaryBtn}`} onClick={handleSave} disabled={isSaving}>{isSaving ? "Saving…" : "Save"}</button>
        </div>
      </div>
    </div>
  );
}

// ─── Main page ─────────────────────────────────────────────────────────────────

export default function ReportTemplateManagement() {
  const { hasPermission } = useUser();
  const canCreate = hasPermission("REPORT_TEMPLATE_CREATE");
  const canUpdate = hasPermission("REPORT_TEMPLATE_UPDATE");
  const canDelete = hasPermission("REPORT_TEMPLATE_DELETE");

  const fetchWithCsrf = useFetchWithCsrf();

  const [page, setPage] = useState(0);
  const [search, setSearch] = useState("");
  const [customFilter, setCustomFilter] = useState<boolean | null>(null);
  const pageSize = 10;

  const [showUpload, setShowUpload] = useState(false);
  const [editTarget, setEditTarget] = useState<ReportTemplate | null>(null);
  const [isDeleting, setIsDeleting] = useState(false);

  const searchBody = {
    page, size: pageSize, sortBy: "displayName", ascending: true,
    displayName: search || undefined,
    custom: customFilter ?? undefined,
  };

  const { data: paged, mutate: refresh } = useSWR<PagedResponse<ReportTemplate>>(
    ["/api/reports/templates/search/page", page, search, customFilter],
    async () => (await fetchWithCsrf("/api/reports/templates/search/page", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(searchBody),
    })).json()
  );

  const templates = paged?.content ?? [];

  const handleDelete = async (id: number) => {
    if (!confirm("Delete this template?")) return;
    setIsDeleting(true);
    try {
      const res = await fetchWithCsrf(`/api/reports/templates/${id}`, { method: "DELETE" });
      if (res.ok) refresh();
    } finally {
      setIsDeleting(false);
    }
  };

  const formatDate = (iso: string) => new Date(iso).toLocaleString();

  return (
    <div className={shared.body}>
      <header style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 8 }}>
        <h1>Report Templates</h1>
        {canCreate && (
          <button className={`${shared.btn} ${shared.secondaryBtn}`} onClick={() => setShowUpload(true)}>
            + Upload Template
          </button>
        )}
      </header>
      <AdminNav />

      <div style={{ display: "flex", gap: 12, alignItems: "center", marginBottom: 16, flexWrap: "wrap" }}>
        <input
          className={shared.input}
          style={{ maxWidth: 320 }}
          placeholder="Search by name…"
          value={search}
          onChange={(e) => { setSearch(e.target.value); setPage(0); }}
        />
        <div style={{ display: "flex", gap: 4 }}>
          {([ [null, "All"], [false, "System"], [true, "Custom"] ] as [boolean | null, string][]).map(([val, label]) => (
            <button
              key={label}
              className={`${shared.btn} ${customFilter === val ? shared.primaryBtn : shared.neutralBtn}`}
              onClick={() => { setCustomFilter(val); setPage(0); }}
            >
              {label}
            </button>
          ))}
        </div>
      </div>

      <div className={shared.card}>
        <div className={shared.tableWrapper}>
          <table className={shared.table}>
            <thead>
              <tr>
                <th>ID</th>
                <th>Display Name</th>
                <th>Description</th>
                <th>Type</th>
                <th>Entity Types</th>
                <th>Created At</th>
                <th style={{ textAlign: "right" }}>Actions</th>
              </tr>
            </thead>
            <tbody>
              {templates.map((t) => (
                <tr key={t.id}>
                  <td>{t.id}</td>
                  <td style={{ fontWeight: 600 }}>{t.displayName}</td>
                  <td style={{ color: "var(--gray-text)", fontSize: "0.85rem" }}>{t.description || "—"}</td>
                  <td>
                    <span className={styles.badge} style={t.custom ? undefined : { background: "color-mix(in srgb, var(--success, #2e7d32) 12%, transparent)", color: "var(--success, #2e7d32)" }}>
                      {t.custom ? "Custom" : "System"}
                    </span>
                  </td>
                  <td>
                    <div className={styles.badgeList}>
                      {t.entityTypes.map((et) => (
                        <span key={et} className={styles.badge}>{ENTITY_TYPE_LABELS[et] ?? et}</span>
                      ))}
                    </div>
                  </td>
                  <td style={{ fontSize: "0.85rem" }}>{formatDate(t.createdAt)}</td>
                  <td>
                    <div style={{ display: "flex", gap: 8, justifyContent: "flex-end" }}>
                      {canUpdate && (
                        <button className={`${shared.btn} ${shared.secondaryBtn}`} onClick={() => setEditTarget(t)} disabled={isDeleting}>
                          Edit
                        </button>
                      )}
                      {canDelete && (
                        <button className={`${shared.btn} ${shared.dangerBtn}`} onClick={() => handleDelete(t.id)} disabled={isDeleting}>
                          Delete
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))}
              {templates.length === 0 && (
                <tr><td colSpan={7} style={{ textAlign: "center", color: "var(--gray-text)" }}>No templates found.</td></tr>
              )}
            </tbody>
          </table>
        </div>
      </div>

      <Pagination
        page={page}
        totalPages={paged?.totalPages ?? 1}
        totalElements={paged?.totalElements}
        isLast={paged?.last ?? true}
        onPrev={() => setPage((p) => Math.max(0, p - 1))}
        onNext={() => setPage((p) => p + 1)}
      />

      {showUpload && (
        <UploadModal
          onClose={() => setShowUpload(false)}
          onSaved={() => refresh()}
          fetchWithCsrf={fetchWithCsrf}
        />
      )}
      {editTarget && (
        <EditModal
          template={editTarget}
          onClose={() => setEditTarget(null)}
          onSaved={() => refresh()}
          fetchWithCsrf={fetchWithCsrf}
        />
      )}
    </div>
  );
}
