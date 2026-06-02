"use client";

import { useEffect, useRef, useState } from "react";
import useSWR from "swr";
import AdminNav from "@/app/_components/AdminNav";
import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";
import { useUser } from "@/app/_context/UserContext";
import {
  AUDIT_ENTITY_PATHS,
  AuditEntityPath,
  AuditHistoryEntry,
  AuditRevisionType,
  RevisionSnapshot,
} from "@/app/_types/audit";
import shared from "@/styles/admin.shared.module.css";
import styles from "@/styles/admin.audit.module.css";

/** Maps Hibernate entity class names (snapshot keys) to their API path segment. */
const ENTITY_CLASS_TO_PATH: Partial<Record<string, AuditEntityPath>> = {
  User: "users",
  Department: "departments",
  Permission: "permissions",
  Role: "roles",
  UserDepartment: "user_departments",
  UserRole: "user_roles",
  RolePermission: "role_permissions",
  EventType: "event_types",
  Type: "types",
  System: "systems",
  CommonPathogen: "common_pathogens",
  TypeSystemLink: "system_type_links",
  TypeCommonPathogenLink: "pathogen_links",
  Treatment: "treatments",
  MedDose: "med_doses",
  AntiInfective: "anti_infectives",
  CategoryRestrictor: "categoryrestrictors",
  Route: "routes",
  UnitDose: "unit_doses",
  UnitDoseRouteLink: "unit_doses_routes",
};

/** Returns the first field whose name is "id" or ends with "Id" and has a numeric value. */
function detectEntityId(rec: Record<string, unknown>): string | null {
  for (const [k, v] of Object.entries(rec)) {
    if ((k === "id" || k.endsWith("Id")) && typeof v === "number") return String(v);
  }
  return null;
}

// Grouped entity paths matching the backend module structure.
const ENTITY_PATH_GROUPS = [
  {
    group: "Usermanagement",
    paths: AUDIT_ENTITY_PATHS.filter((p) =>
      ["users", "departments", "permissions", "roles", "user_departments", "user_roles", "role_permissions"].includes(p.path)
    ),
  },
  {
    group: "Datamanagement",
    paths: AUDIT_ENTITY_PATHS.filter((p) =>
      !["users", "departments", "permissions", "roles", "user_departments", "user_roles", "role_permissions"].includes(p.path)
    ),
  },
];

// ─── Helpers ──────────────────────────────────────────────────────────────────

type Tab = "snapshot" | "history" | "maintenance";

function formatTimestamp(ts: string): string {
  try {
    return new Intl.DateTimeFormat("de-AT", {
      dateStyle: "short",
      timeStyle: "medium",
    }).format(new Date(ts));
  } catch {
    return ts;
  }
}

function RevTypeBadge({ type }: { type: AuditRevisionType }) {
  const cls =
    type === "ADD"
      ? styles.badgeAdd
      : type === "DEL"
      ? styles.badgeDel
      : styles.badgeMod;
  return <span className={`${styles.badge} ${cls}`}>{type}</span>;
}

/**
 * Tries to parse an API error response body and return a human-readable message.
 * Falls back to "Server returned {status}" if the body is not parseable.
 */
async function extractApiError(res: Response): Promise<string> {
  try {
    const data = await res.json();
    if (data?.message) return data.message as string;
    if (data?.error) return `${data.error} (${res.status})`;
  } catch {
    // ignore parse errors
  }
  return `Server returned ${res.status}`;
}

/**
 * Fields that are either @NotAudited, sensitive, or no longer exist on the backend.
 * They are stripped before rendering entity data in the audit view.
 */
const HIDDEN_FIELDS = new Set([
  "pwdhash",
  "lastActive",
  "totpSecretEncrypted",
  "magicLinkTokenHash",
  "magicLinkExpiresAt",
  "verificationCode",
  "verificationCodeTime",
]);

/** Renders a flat entity object as key→value rows. Nested objects/arrays fall back to JSON. */
function EntityKV({ entity }: { entity: Record<string, unknown> }) {
  return (
    <div className={styles.kvList}>
      {Object.entries(entity)
        .filter(([k]) => !HIDDEN_FIELDS.has(k))
        .map(([k, v]) => {
          let display: React.ReactNode;
          if (v === null || v === undefined) {
            display = <span className={styles.kvNull}>—</span>;
          } else if (typeof v === "object") {
            display = (
              <pre className={styles.jsonRaw}>{JSON.stringify(v, null, 2)}</pre>
            );
          } else {
            display = String(v);
          }
          return (
            <div key={k} className={styles.kvRow}>
              <span className={styles.kvKey}>{k}</span>
              <span className={styles.kvValue}>{display}</span>
            </div>
          );
        })}
    </div>
  );
}

// ─── Snapshot Tab ─────────────────────────────────────────────────────────────

function SnapshotEntityGroup({
  entityType,
  records,
  onViewHistory,
}: {
  entityType: string;
  records: Record<string, unknown>[];
  onViewHistory: (path: AuditEntityPath, id: string) => void;
}) {
  const [open, setOpen] = useState(false);
  const entityPath = ENTITY_CLASS_TO_PATH[entityType];

  return (
    <div className={styles.entityGroup}>
      <div
        className={`${styles.entityGroupHeader} ${
          open ? styles.entityGroupHeaderOpen : ""
        }`}
        onClick={() => setOpen((o) => !o)}
      >
        <span className={styles.entityGroupTitle}>{entityType}</span>
        <span className={styles.countBadge}>{records.length}</span>
        <span
          className={`${styles.entityGroupChevron} ${
            open ? styles.entityGroupChevronOpen : ""
          }`}
        >
          ▼
        </span>
      </div>

      {open && (
        <div className={styles.entityGroupBody}>
          <div className={styles.snapshotRecordList}>
            {records.map((rec, i) => {
              const entityId = detectEntityId(rec);
              return (
                <div key={i} className={styles.snapshotRecord}>
                  <div className={styles.snapshotRecordHeader}>
                    <span className={styles.snapshotRecordIndex}>#{i + 1}</span>
                    {entityPath && entityId && (
                      <button
                        className={styles.historyLinkBtn}
                        onClick={() => onViewHistory(entityPath, entityId)}
                        title={`View full history for this ${entityType}`}
                      >
                        History
                      </button>
                    )}
                  </div>
                  <EntityKV entity={rec} />
                </div>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
}

function SnapshotView({
  currentRevision,
  onViewHistory,
}: {
  currentRevision: number | null | undefined;
  onViewHistory: (path: AuditEntityPath, id: string) => void;
}) {
  const fetchWithCsrf = useFetchWithCsrf();
  const [revId, setRevId] = useState("");
  const [snapshot, setSnapshot] = useState<RevisionSnapshot | null>(null);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const load = async (idOverride?: string) => {
    const id = (idOverride ?? revId).trim();
    if (!id || isLoading) return;
    setIsLoading(true);
    setError(null);
    setSnapshot(null);
    try {
      const res = await fetchWithCsrf(`/api/audit/revision/${id}`);
      if (!res.ok) {
        setError(await extractApiError(res));
        return;
      }
      const data: RevisionSnapshot = await res.json();
      setSnapshot(data);
    } catch (e) {
      setError(String(e));
    } finally {
      setIsLoading(false);
    }
  };

  const entityCount = snapshot ? Object.keys(snapshot).length : 0;
  const totalRecords = snapshot
    ? Object.values(snapshot).reduce((sum, arr) => sum + arr.length, 0)
    : 0;

  return (
    <>
      <div className={styles.queryBar}>
        <label>
          Revision ID
          <input
            className={shared.input}
            type="number"
            min={1}
            placeholder="e.g. 2"
            value={revId}
            onChange={(e) => setRevId(e.target.value)}
            onKeyDown={(e) => e.key === "Enter" && load()}
          />
        </label>
        <button
          className={`${shared.btn} ${shared.primaryBtn}`}
          onClick={() => load()}
          disabled={isLoading || !revId.trim()}
        >
          {isLoading ? "Loading…" : "Load Snapshot"}
        </button>
        {currentRevision != null && (
          <button
            className={`${shared.btn} ${shared.secondaryBtn}`}
            onClick={() => {
              const id = String(currentRevision);
              setRevId(id);
              load(id);
            }}
            disabled={isLoading}
            title={`Jump to current revision #${currentRevision}`}
          >
            Use Current (#{currentRevision})
          </button>
        )}
      </div>

      {error && (
        <div className={`${shared.card} ${styles.errorCard}`}>
          {error}
        </div>
      )}

      {isLoading && <div className={styles.loadingState}>Loading revision…</div>}

      {snapshot && !isLoading && (
        <>
          <div className={styles.resultSummary}>
            Revision <strong>{revId}</strong> — {entityCount} entity type
            {entityCount !== 1 ? "s" : ""}, {totalRecords} record
            {totalRecords !== 1 ? "s" : ""} total
          </div>
          {entityCount === 0 ? (
            <div className={styles.emptyState}>No data found for this revision.</div>
          ) : (
            Object.entries(snapshot).map(([entityType, records]) => (
              <SnapshotEntityGroup
                key={entityType}
                entityType={entityType}
                records={records}
                onViewHistory={onViewHistory}
              />
            ))
          )}
        </>
      )}

      {!snapshot && !isLoading && !error && (
        <div className={styles.emptyState}>
          Enter a revision ID and click &ldquo;Load Snapshot&rdquo; to view all entities changed in that
          revision. Valid IDs range from 1 to{" "}
          {currentRevision != null ? (
            <strong>#{currentRevision}</strong>
          ) : (
            "the current revision"
          )}
          .
        </div>
      )}
    </>
  );
}

// ─── History Tab ──────────────────────────────────────────────────────────────

function HistoryView({
  preset,
}: {
  preset: { path: AuditEntityPath; id: string } | null;
}) {
  const fetchWithCsrf = useFetchWithCsrf();
  const [entityPath, setEntityPath] = useState<AuditEntityPath>(
    preset?.path ?? AUDIT_ENTITY_PATHS[0].path
  );
  const [entityId, setEntityId] = useState(preset?.id ?? "");
  const [history, setHistory] = useState<
    AuditHistoryEntry<Record<string, unknown>>[] | null
  >(null);
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const initialPreset = useRef(preset);

  const load = async (overridePath?: AuditEntityPath, overrideId?: string) => {
    const path = overridePath ?? entityPath;
    const id = (overrideId ?? entityId).trim();
    if (!id || isLoading) return;
    setIsLoading(true);
    setError(null);
    setHistory(null);
    try {
      const res = await fetchWithCsrf(`/api/audit/${path}/${id}`);
      if (!res.ok) {
        setError(await extractApiError(res));
        return;
      }
      const data: AuditHistoryEntry<Record<string, unknown>>[] =
        await res.json();
      setHistory(data);
    } catch (e) {
      setError(String(e));
    } finally {
      setIsLoading(false);
    }
  };

  // When mounted via a snapshot "History" button, auto-load immediately.
  useEffect(() => {
    if (initialPreset.current) {
      load(initialPreset.current.path, initialPreset.current.id);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const selectedLabel =
    AUDIT_ENTITY_PATHS.find((p) => p.path === entityPath)?.label ?? entityPath;

  return (
    <>
      <div className={styles.queryBar}>
        <label>
          Entity Type
          <select
            className={shared.input}
            value={entityPath}
            onChange={(e) => {
              setEntityPath(e.target.value as AuditEntityPath);
              setHistory(null);
              setError(null);
            }}
          >
            {ENTITY_PATH_GROUPS.map(({ group, paths }) => (
              <optgroup key={group} label={group}>
                {paths.map(({ path, label }) => (
                  <option key={path} value={path}>
                    {label}
                  </option>
                ))}
              </optgroup>
            ))}
          </select>
        </label>
        <label>
          Entity ID
          <input
            className={shared.input}
            type="number"
            min={1}
            placeholder="e.g. 1"
            value={entityId}
            onChange={(e) => setEntityId(e.target.value)}
            onKeyDown={(e) => e.key === "Enter" && load()}
          />
        </label>
        <button
          className={`${shared.btn} ${shared.primaryBtn}`}
          onClick={() => load()}
          disabled={isLoading || !entityId.trim()}
        >
          {isLoading ? "Loading…" : "Load History"}
        </button>
      </div>

      {error && (
        <div className={`${shared.card} ${styles.errorCard}`}>
          {error}
        </div>
      )}

      {isLoading && <div className={styles.loadingState}>Loading history…</div>}

      {history && !isLoading && (
        <>
          <div className={styles.resultSummary}>
            <strong>{selectedLabel}</strong> #{entityId} — {history.length} revision
            {history.length !== 1 ? "s" : ""}
          </div>

          {history.length === 0 ? (
            <div className={styles.emptyState}>No revision history found.</div>
          ) : (
            <div className={shared.card}>
              <div className={shared.tableWrapper}>
                <table className={styles.historyTable}>
                  <thead>
                    <tr>
                      <th>Rev ID</th>
                      <th>Type</th>
                      <th>Timestamp</th>
                      <th>Modified By</th>
                      <th>Entity Data</th>
                    </tr>
                  </thead>
                  <tbody>
                    {history.map((entry) => (
                      <tr key={entry.revisionId}>
                        <td className={styles.cellRevId}>
                          #{entry.revisionId}
                        </td>
                        <td>
                          <RevTypeBadge type={entry.revisionType} />
                        </td>
                        <td className={styles.cellNoWrap}>
                          {formatTimestamp(entry.timestamp)}
                        </td>
                        <td className={styles.cellNoWrap}>
                          {entry.modifiedBy ?? <span className={styles.kvNull}>—</span>}
                        </td>
                        <td>
                          <EntityKV entity={entry.entity} />
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </>
      )}

      {!history && !isLoading && !error && (
        <div className={styles.emptyState}>
          Select an entity type, enter an ID and click &ldquo;Load History&rdquo;.
        </div>
      )}
    </>
  );
}

// ─── Maintenance Tab ──────────────────────────────────────────────────────────

interface AuditResetResult {
  deletedRevisions: number;
  cutoff: string;
}

function MaintenanceView() {
  const fetchWithCsrf = useFetchWithCsrf();
  const [confirmInput, setConfirmInput] = useState("");
  const [isResetting, setIsResetting] = useState(false);
  const [result, setResult] = useState<AuditResetResult | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [hasTodayBackup, setHasTodayBackup] = useState<boolean | null>(null);

  useEffect(() => {
    async function checkBackup() {
      try {
        const res = await fetchWithCsrf("/api/admin/backup");
        if (!res.ok) return;
        const backups: Array<{ createdAt: string; status: string }> = await res.json();
        const today = new Date().toISOString().slice(0, 10);
        const found = backups.some(
          (b) => b.status === "COMPLETE" && b.createdAt.startsWith(today)
        );
        setHasTodayBackup(found);
      } catch {
        setHasTodayBackup(false);
      }
    }
    checkBackup();
  }, [fetchWithCsrf]);

  async function handleReset() {
    setError(null);
    setResult(null);
    setIsResetting(true);
    try {
      const res = await fetchWithCsrf("/api/audit/reset", { method: "POST" });
      if (!res.ok) {
        setError(await extractApiError(res));
        return;
      }
      const data: AuditResetResult = await res.json();
      setResult(data);
      setConfirmInput("");
    } catch (e) {
      setError(String(e));
    } finally {
      setIsResetting(false);
    }
  }

  const confirmWord = "DELETE AUDIT LOGS";
  const canReset = hasTodayBackup && confirmInput === confirmWord && !isResetting;

  return (
    <div>
      <div style={{ marginBottom: "1.5rem" }}>
        <p style={{ fontSize: "0.875rem", color: "var(--gray-text)", margin: "0 0 0.5rem" }}>
          Permanently delete Hibernate Envers audit rows older than the server-configured retention
          window. This operation cannot be undone.
        </p>
        <p style={{ fontSize: "0.875rem", color: "var(--gray-text)", margin: 0 }}>
          Retention window is configured via the <code>AUDIT_RETENTION_DAYS</code> environment
          variable (default: 365 days).
        </p>
      </div>

      {hasTodayBackup === false && (
        <div className={`${shared.card}`} style={{ padding: "1rem", marginBottom: "1rem", color: "#b45309", background: "#fffbeb", border: "1px solid #fcd34d" }}>
          A completed backup must be created today before resetting audit logs. Go to the{" "}
          <a href="/admin/backup" style={{ color: "inherit", fontWeight: 600 }}>Backup page</a>{" "}
          and create one first.
        </div>
      )}

      {error && (
        <div className={`${shared.card} ${styles.errorCard}`} style={{ marginBottom: "1rem" }}>
          {error}
        </div>
      )}

      {result && (
        <div className={shared.card} style={{ padding: "1rem", marginBottom: "1rem", color: "#065f46", background: "#d1fae5", border: "1px solid #6ee7b7" }}>
          Reset complete. Deleted <strong>{result.deletedRevisions}</strong> revision
          {result.deletedRevisions !== 1 ? "s" : ""} older than{" "}
          {new Date(result.cutoff).toLocaleDateString("de-AT")}.
        </div>
      )}

      <label style={{ display: "block", fontSize: "0.8rem", fontWeight: 600, color: "var(--gray-text)", textTransform: "uppercase", letterSpacing: "0.04em", marginBottom: "0.4rem" }}>
        Type &ldquo;{confirmWord}&rdquo; to enable reset
      </label>
      <input
        className={shared.input}
        style={{ maxWidth: "340px", marginBottom: "1rem" }}
        value={confirmInput}
        onChange={(e) => setConfirmInput(e.target.value)}
        placeholder={confirmWord}
        disabled={hasTodayBackup === false}
      />
      <div>
        <button
          className={`${shared.btn} ${shared.dangerBtn}`}
          disabled={!canReset}
          onClick={handleReset}
        >
          {isResetting ? "Resetting…" : "Reset Audit Logs"}
        </button>
      </div>
    </div>
  );
}

// ─── Main Component ───────────────────────────────────────────────────────────

export default function AuditManagement() {
  const { hasPermission } = useUser();
  const canSnapshot = hasPermission("AUDIT_SNAPSHOT_READ");
  const canHistory = hasPermission("AUDIT_HISTORY_READ");
  const canReset = hasPermission("AUDIT_LOGS_RESET");

  const [activeTab, setActiveTab] = useState<Tab>(() =>
    canSnapshot ? "snapshot" : "history"
  );
  const [historyPreset, setHistoryPreset] = useState<{
    path: AuditEntityPath;
    id: string;
  } | null>(null);
  const fetchWithCsrf = useFetchWithCsrf();

  const handleViewHistory = (path: AuditEntityPath, id: string) => {
    setHistoryPreset({ path, id });
    setActiveTab("history");
  };
  const { data: currentRevision, isLoading: revLoading } = useSWR<number | null>(
    canSnapshot ? "/api/audit/current-revision" : null,
    async (url: string) => {
      const res = await fetchWithCsrf(url);
      if (!res.ok) throw new Error(`${res.status}`);
      return res.json(); // null when revinfo is empty
    }
  );

  return (
    <div className={shared.body}>
      <AdminNav />

      <div className={`${shared.card} ${styles.pageCard}`}>
        <div className={styles.pageHeaderRow}>
          <h1 className={styles.pageTitle}>Audit Trail</h1>
          {currentRevision != null ? (
            <span className={styles.currentRevBadge}>
              Current Revision: #{currentRevision}
            </span>
          ) : revLoading ? (
            <span className={styles.currentRevLoading}>
              Loading revision…
            </span>
          ) : canSnapshot ? (
            <span className={styles.currentRevLoading}>
              No revisions yet
            </span>
          ) : null}
        </div>
        <p className={styles.pageDescription}>
          Inspect the Hibernate Envers revision history. View a full system
          snapshot at a given revision, or browse all changes to a single entity.
        </p>

        {(!canSnapshot && !canHistory && !canReset) ? (
          <div className={styles.emptyState}>
            You do not have permission to access the audit trail.
          </div>
        ) : (
          <>
            {/* Tab Bar */}
            <div className={styles.tabs}>
              {canSnapshot && (
                <button
                  className={`${styles.tab} ${activeTab === "snapshot" ? styles.tabActive : ""}`}
                  onClick={() => setActiveTab("snapshot")}
                >
                  Revision Snapshot
                </button>
              )}
              {canHistory && (
                <button
                  className={`${styles.tab} ${activeTab === "history" ? styles.tabActive : ""}`}
                  onClick={() => setActiveTab("history")}
                >
                  Entity History
                </button>
              )}
              {canReset && (
                <button
                  className={`${styles.tab} ${activeTab === "maintenance" ? styles.tabActive : ""}`}
                  onClick={() => setActiveTab("maintenance")}
                >
                  Maintenance
                </button>
              )}
            </div>

            {/* Tab Content */}
            {activeTab === "snapshot" && canSnapshot && (
              <SnapshotView
                currentRevision={currentRevision}
                onViewHistory={handleViewHistory}
              />
            )}
            {activeTab === "history" && canHistory && (
              <HistoryView preset={historyPreset} />
            )}
            {activeTab === "maintenance" && canReset && (
              <MaintenanceView />
            )}
          </>
        )}
      </div>
    </div>
  );
}
