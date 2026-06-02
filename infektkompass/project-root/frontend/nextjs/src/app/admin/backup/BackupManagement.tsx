"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import AdminNav from "@/app/_components/AdminNav";
import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";
import { useUser } from "@/app/_context/UserContext";
import shared from "@/styles/admin.shared.module.css";
import styles from "@/styles/admin.backup.module.css";

// ── Types ─────────────────────────────────────────────────────────────────────

type BackupType = "MANUAL" | "SCHEDULED" | "UPLOADED";
type BackupStatus = "PENDING" | "COMPLETE" | "FAILED";

interface BackupRecord {
  id: number;
  filename: string;
  sizeBytes: number | null;
  createdAt: string;
  type: BackupType;
  createdBy: string | null;
  status: BackupStatus;
}

// ── Helpers ───────────────────────────────────────────────────────────────────

function formatBytes(bytes: number | null): string {
  if (bytes == null) return "—";
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}

function formatDate(iso: string): string {
  try {
    return new Intl.DateTimeFormat("de-AT", {
      dateStyle: "short",
      timeStyle: "medium",
    }).format(new Date(iso));
  } catch {
    return iso;
  }
}

function TypeBadge({ type }: { type: BackupType }) {
  const cls =
    type === "MANUAL" ? styles.badgeManual
    : type === "SCHEDULED" ? styles.badgeScheduled
    : styles.badgeUploaded;
  return <span className={`${styles.badge} ${cls}`}>{type}</span>;
}

function StatusBadge({ status }: { status: BackupStatus }) {
  const cls =
    status === "PENDING" ? styles.badgePending
    : status === "COMPLETE" ? styles.badgeComplete
    : styles.badgeFailed;
  return <span className={`${styles.badge} ${cls}`}>{status}</span>;
}

// ── Delete Popover ────────────────────────────────────────────────────────────

function DeletePopover({
  onConfirm,
  onCancel,
}: {
  onConfirm: () => void;
  onCancel: () => void;
}) {
  const ref = useRef<HTMLDivElement>(null);

  useEffect(() => {
    function handler(e: MouseEvent) {
      if (ref.current && !ref.current.contains(e.target as Node)) onCancel();
    }
    document.addEventListener("mousedown", handler);
    return () => document.removeEventListener("mousedown", handler);
  }, [onCancel]);

  return (
    <div className={styles.popover} ref={ref}>
      <span className={styles.popoverText}>Delete this backup permanently?</span>
      <div className={styles.popoverActions}>
        <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={onCancel}>
          Cancel
        </button>
        <button className={`${shared.btn} ${shared.dangerBtn}`} onClick={onConfirm}>
          Delete
        </button>
      </div>
    </div>
  );
}

// ── Restore Modal ─────────────────────────────────────────────────────────────

function RestoreModal({
  record,
  onConfirm,
  onCancel,
}: {
  record: BackupRecord;
  onConfirm: () => void;
  onCancel: () => void;
}) {
  const [input, setInput] = useState("");

  return (
    <div className={styles.modalBackdrop}>
      <div className={styles.modal}>
        <h2 className={styles.modalTitle}>Restore Database</h2>
        <div className={styles.warningBanner}>
          This will permanently replace ALL current data with the selected backup.
          The system will be unavailable for approximately 30 seconds while it restores and restarts.
        </div>
        <p style={{ fontSize: "0.85rem", color: "#4a5568", marginBottom: "1rem" }}>
          Restoring: <strong>{record.filename}</strong>
          <br />
          Created: {formatDate(record.createdAt)}
        </p>
        <label className={styles.modalLabel}>
          Type RESTORE to confirm
        </label>
        <input
          className={shared.input}
          value={input}
          onChange={(e) => setInput(e.target.value)}
          placeholder="RESTORE"
          autoFocus
        />
        <div className={styles.modalActions}>
          <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={onCancel}>
            Cancel
          </button>
          <button
            className={`${shared.btn} ${shared.dangerBtn}`}
            disabled={input !== "RESTORE"}
            onClick={onConfirm}
          >
            Restore
          </button>
        </div>
      </div>
    </div>
  );
}

// ── Upload Modal ──────────────────────────────────────────────────────────────

function UploadModal({
  onUpload,
  onCancel,
}: {
  onUpload: (file: File) => void;
  onCancel: () => void;
}) {
  const [file, setFile] = useState<File | null>(null);

  return (
    <div className={styles.modalBackdrop}>
      <div className={styles.modal}>
        <h2 className={styles.modalTitle}>Upload Backup</h2>
        <p style={{ fontSize: "0.85rem", color: "#4a5568", marginBottom: "1rem" }}>
          Select a <code>.dump</code> file created by <code>pg_dump --format=custom</code>.
        </p>
        <input
          type="file"
          accept=".dump"
          className={shared.input}
          onChange={(e) => setFile(e.target.files?.[0] ?? null)}
        />
        <div className={styles.modalActions}>
          <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={onCancel}>
            Cancel
          </button>
          <button
            className={`${shared.btn} ${shared.primaryBtn}`}
            disabled={!file}
            onClick={() => file && onUpload(file)}
          >
            Upload
          </button>
        </div>
      </div>
    </div>
  );
}

// ── Restore Overlay ───────────────────────────────────────────────────────────

function RestoreOverlay({ onRestored }: { onRestored: () => void }) {
  const fetchWithCsrf = useFetchWithCsrf();

  useEffect(() => {
    let active = true;
    async function poll() {
      while (active) {
        await new Promise((r) => setTimeout(r, 2000));
        try {
          const res = await fetchWithCsrf("/api/auth/csrf");
          if (res.ok && active) {
            active = false;
            onRestored();
          }
        } catch {
          // app not back yet — keep polling
        }
      }
    }
    poll();
    return () => { active = false; };
  }, [fetchWithCsrf, onRestored]);

  return (
    <div className={styles.restoreOverlay}>
      <div className={styles.restoreOverlayTitle}>Restoring database…</div>
      <div className={styles.restoreOverlaySubtitle}>
        The system is restarting. This page will redirect when it&apos;s back.
      </div>
    </div>
  );
}

// ── Main Component ────────────────────────────────────────────────────────────

export default function BackupManagement() {
  const { hasPermission } = useUser();
  const fetchWithCsrf = useFetchWithCsrf();

  const canTrigger = hasPermission("BACKUP_TRIGGER");
  const canCreate = hasPermission("BACKUP_CREATE");
  const canRestore = hasPermission("BACKUP_RESTORE");
  const canDelete = hasPermission("BACKUP_DELETE");

  const [backups, setBackups] = useState<BackupRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [restoreTarget, setRestoreTarget] = useState<BackupRecord | null>(null);
  const [restoring, setRestoring] = useState(false);
  const [showUpload, setShowUpload] = useState(false);
  const [deletePopover, setDeletePopover] = useState<number | null>(null);

  const pollRef = useRef<ReturnType<typeof setInterval> | null>(null);

  const fetchBackups = useCallback(async () => {
    try {
      const res = await fetchWithCsrf("/api/admin/backup");
      if (!res.ok) { setError(`Failed to load backups (${res.status})`); return; }
      const data: BackupRecord[] = await res.json();
      setBackups(data);
    } catch (e) {
      setError(String(e));
    } finally {
      setLoading(false);
    }
  }, [fetchWithCsrf]);

  useEffect(() => {
    fetchBackups();
  }, [fetchBackups]);

  // Poll while any backup is PENDING
  useEffect(() => {
    const hasPending = backups.some((b) => b.status === "PENDING");
    if (hasPending && !pollRef.current) {
      pollRef.current = setInterval(fetchBackups, 2000);
    } else if (!hasPending && pollRef.current) {
      clearInterval(pollRef.current);
      pollRef.current = null;
    }
    return () => {
      if (pollRef.current) { clearInterval(pollRef.current); pollRef.current = null; }
    };
  }, [backups, fetchBackups]);

  async function handleTrigger() {
    setError(null);
    const res = await fetchWithCsrf("/api/admin/backup", { method: "POST" });
    if (!res.ok) {
      const body = await res.json().catch(() => null);
      setError(body?.message ?? `Failed to trigger backup (${res.status})`);
      return;
    }
    const record: BackupRecord = await res.json();
    setBackups((prev) => [record, ...prev]);
  }

  async function handleUpload(file: File) {
    setShowUpload(false);
    setError(null);
    const form = new FormData();
    form.append("file", file);
    const res = await fetchWithCsrf("/api/admin/backup/upload", { method: "POST", body: form });
    if (!res.ok) { setError(`Upload failed (${res.status})`); return; }
    await fetchBackups();
  }

  async function handleRestore(record: BackupRecord) {
    setRestoreTarget(null);
    setError(null);
    const res = await fetchWithCsrf(`/api/admin/backup/${record.id}/restore`, { method: "POST" });
    if (!res.ok) { setError(`Restore failed (${res.status})`); return; }
    setRestoring(true);
  }

  async function handleDelete(id: number) {
    setDeletePopover(null);
    setError(null);
    const res = await fetchWithCsrf(`/api/admin/backup/${id}`, { method: "DELETE" });
    if (!res.ok) { setError(`Delete failed (${res.status})`); return; }
    setBackups((prev) => prev.filter((b) => b.id !== id));
  }

  function handleDownload(record: BackupRecord) {
    window.location.href = `/api/admin/backup/${record.id}/download`;
  }

  function handleRestored() {
    window.location.href = "/login";
  }

  return (
    <div className={shared.body}>
      <AdminNav />

      {restoring && <RestoreOverlay onRestored={handleRestored} />}

      {restoreTarget && (
        <RestoreModal
          record={restoreTarget}
          onConfirm={() => handleRestore(restoreTarget)}
          onCancel={() => setRestoreTarget(null)}
        />
      )}

      {showUpload && (
        <UploadModal
          onUpload={handleUpload}
          onCancel={() => setShowUpload(false)}
        />
      )}

      <div className={`${shared.card} ${styles.pageCard}`}>
        <div className={styles.pageHeaderRow}>
          <h1 className={styles.pageTitle}>Backups</h1>
          <div className={styles.headerActions}>
            {canCreate && (
              <button
                className={`${shared.btn} ${shared.secondaryBtn}`}
                onClick={() => setShowUpload(true)}
              >
                Upload .dump
              </button>
            )}
            {canTrigger && (
              <button
                className={`${shared.btn} ${shared.primaryBtn}`}
                onClick={handleTrigger}
              >
                Create Backup
              </button>
            )}
          </div>
        </div>

        {error && (
          <div className={`${shared.card}`} style={{ color: "var(--danger)", padding: "1rem", marginBottom: "1rem" }}>
            {error}
          </div>
        )}

        {loading ? (
          <div className={styles.emptyState}>Loading…</div>
        ) : backups.length === 0 ? (
          <div className={styles.emptyState}>No backups yet.</div>
        ) : (
          <div className={shared.tableWrapper}>
            <table className={styles.backupTable}>
              <thead>
                <tr>
                  <th>Filename</th>
                  <th>Type</th>
                  <th>Status</th>
                  <th>Size</th>
                  <th>Created</th>
                  <th>By</th>
                  <th style={{ textAlign: "right" }}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {backups.map((b) => (
                  <tr key={b.id}>
                    <td className={styles.filename}>{b.filename}</td>
                    <td><TypeBadge type={b.type} /></td>
                    <td><StatusBadge status={b.status} /></td>
                    <td>{formatBytes(b.sizeBytes)}</td>
                    <td style={{ whiteSpace: "nowrap" }}>{formatDate(b.createdAt)}</td>
                    <td>{b.createdBy ?? "—"}</td>
                    <td>
                      <div className={styles.actions}>
                        {canTrigger && b.status === "COMPLETE" && (
                          <button
                            className={styles.iconBtn}
                            title="Download"
                            onClick={() => handleDownload(b)}
                          >
                            ↓ Download
                          </button>
                        )}
                        {canRestore && b.status === "COMPLETE" && (
                          <button
                            className={`${styles.iconBtn} ${styles.iconBtnRestore}`}
                            title="Restore"
                            onClick={() => setRestoreTarget(b)}
                          >
                            ↺ Restore
                          </button>
                        )}
                        {canDelete && (
                          <div className={styles.popoverWrap}>
                            <button
                              className={`${styles.iconBtn} ${styles.iconBtnDanger}`}
                              title="Delete"
                              onClick={() => setDeletePopover(deletePopover === b.id ? null : b.id)}
                            >
                              ✕
                            </button>
                            {deletePopover === b.id && (
                              <DeletePopover
                                onConfirm={() => handleDelete(b.id)}
                                onCancel={() => setDeletePopover(null)}
                              />
                            )}
                          </div>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}
