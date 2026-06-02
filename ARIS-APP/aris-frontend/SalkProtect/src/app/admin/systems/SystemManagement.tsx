"use client";

import { useState, useEffect } from "react";
import useSWR from "swr";
import { useFetchWithCsrf, getApiError } from "@/app/api/fetchWithCsrf";
import { useUser } from "@/app/_context/UserContext";
import AdminNav from "@/app/_components/AdminNav";
import Pagination from "@/app/_components/Pagination";
import { PagedResponse, SystemPageRequest } from "@/app/_types/pagination";
import shared from "@/styles/admin.shared.module.css";
import styles from "@/styles/admin.system.module.css";

interface SystemEntity {
  id: number;
  name: string;
  comment?: string;
}

export default function SystemManagement() {
  const fetchWithCsrf = useFetchWithCsrf();
  const { hasPermission } = useUser();
  const canCreate = hasPermission("SYSTEM_CREATE");
  const canUpdate = hasPermission("SYSTEM_UPDATE");
  const canDelete = hasPermission("SYSTEM_DELETE");

  const [formData, setFormData] = useState({ name: "", comment: "" });
  const [editingItem, setEditingItem] = useState<SystemEntity | null>(null);
  const [showModal, setShowModal] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [formError, setFormError] = useState("");

  // ── Pagination & search ─────────────────────────────────────────────────────
  const [page, setPage] = useState(0);
  const pageSize = 15;
  const [searchTerm, setSearchTerm] = useState("");
  const [commentSearch, setCommentSearch] = useState("");
  const [debouncedSearch, setDebouncedSearch] = useState("");
  const [debouncedComment, setDebouncedComment] = useState("");
  const [useOrLogic, setUseOrLogic] = useState(false);

  useEffect(() => {
    const t = setTimeout(() => { setDebouncedSearch(searchTerm); setDebouncedComment(commentSearch); setPage(0); }, 400);
    return () => clearTimeout(t);
  }, [searchTerm, commentSearch]);

  const searchBody: SystemPageRequest = {
    page,
    size: pageSize,
    sortBy: "name",
    ascending: true,
    useOrLogic: useOrLogic || undefined,
    name: debouncedSearch || undefined,
    comment: debouncedComment || undefined,
  };

  const { data: pagedData, mutate: refresh } = useSWR<PagedResponse<SystemEntity>>(
    ["/api/systems/search/page", page, debouncedSearch, debouncedComment, useOrLogic],
    async () => (await fetchWithCsrf("/api/systems/search/page", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(searchBody),
    })).json()
  );

  const systems = pagedData?.content ?? [];
  const totalPages = pagedData?.totalPages ?? 1;
  const isLast = pagedData?.last ?? true;

  const openAddModal = () => {
    setEditingItem(null);
    setFormData({ name: "", comment: "" });
    setFormError("");
    setShowModal(true);
  };

  const openEditModal = (item: SystemEntity) => {
    setEditingItem(item);
    setFormData({ name: item.name, comment: item.comment || "" });
    setFormError("");
    setShowModal(true);
  };

  const closeModal = () => {
    setShowModal(false);
    setEditingItem(null);
    setFormData({ name: "", comment: "" });
    setFormError("");
  };

  const handleSave = async () => {
    if (!formData.name.trim() || isSubmitting) return;
    setFormError("");
    setIsSubmitting(true);
    const isEditing = !!editingItem;
    const url = isEditing ? `/api/systems/${editingItem.id}` : "/api/systems";
    const method = isEditing ? "PUT" : "POST";

    try {
      const res = await fetchWithCsrf(url, {
        method,
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(formData),
      });

      if (res.ok) {
        closeModal();
        refresh();
      } else {
        setFormError(await getApiError(res, "Failed to save system"));
      }
    } catch (e) {
      console.error("Error saving system", e);
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleDelete = async (id: number, itemName: string) => {
    if (isSubmitting) return;
    if (!confirm(`Delete system "${itemName}"?`)) return;
    setIsSubmitting(true);
    try {
      const res = await fetchWithCsrf(`/api/systems/${id}`, { method: "DELETE" });
      if (res.ok) refresh();
    } catch (e) {
      console.error("Error deleting system", e);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className={shared.body}>
      <header style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "8px" }}>
        <h1>System Management</h1>
        {canCreate && (
          <button className={`${shared.btn} ${shared.secondaryBtn}`} onClick={openAddModal}>
            + Add System
          </button>
        )}
      </header>
      <AdminNav />

        {/* ── Add / Edit Modal ──────────────────────────────────────────────── */}
        {showModal && (
          <div style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,0.45)", zIndex: 1000, display: "flex", alignItems: "center", justifyContent: "center" }}>
            <div style={{ background: "var(--white)", borderRadius: 12, padding: "32px", width: "min(480px, 95vw)", boxShadow: "0 20px 40px rgba(0,0,0,0.2)" }}>
              <h2 style={{ marginTop: 0, color: "var(--uk-blue)" }}>{editingItem ? "Edit System" : "Add New System"}</h2>
              <div style={{ display: "flex", flexDirection: "column", gap: "12px" }}>
                <div>
                  <label style={{ display: "block", marginBottom: 4, fontSize: "0.85rem", color: "var(--gray-text)" }}>Name</label>
                  <input
                    className={shared.input}
                    placeholder="System name"
                    value={formData.name}
                    onChange={(e) => setFormData({ ...formData, name: e.target.value })}
                    disabled={isSubmitting}
                    autoFocus
                  />
                </div>
                <div>
                  <label style={{ display: "block", marginBottom: 4, fontSize: "0.85rem", color: "var(--gray-text)" }}>Comment</label>
                  <input
                    className={shared.input}
                    placeholder="Optional comment"
                    value={formData.comment}
                    onChange={(e) => setFormData({ ...formData, comment: e.target.value })}
                    disabled={isSubmitting}
                  />
                </div>
              </div>
              {formError && <p style={{ color: "var(--danger)", marginTop: 12, fontSize: "0.9rem" }}>{formError}</p>}
              <div style={{ display: "flex", gap: 12, marginTop: 24, justifyContent: "flex-end" }}>
                <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={closeModal} disabled={isSubmitting}>Cancel</button>
                <button className={`${shared.btn} ${shared.primaryBtn}`} onClick={handleSave} disabled={isSubmitting || !formData.name.trim()}>
                  {isSubmitting ? "Saving…" : (editingItem ? "Update" : "Add")}
                </button>
              </div>
            </div>
          </div>
        )}

        <div className={shared.card}>
          <div className={shared.searchBar} style={{ padding: "16px", flexWrap: "wrap", gap: 12 }}>
            <div style={{ display: "flex", flexDirection: "column", gap: 4 }}>
              <label style={{ fontSize: "0.75rem", fontWeight: 700, color: "var(--uk-blue)", textTransform: "uppercase", letterSpacing: "0.5px" }}>Name</label>
              <input
                className={shared.searchInput}
                placeholder="Search by name…"
                value={searchTerm}
                onChange={(e) => setSearchTerm(e.target.value)}
              />
            </div>
            <div style={{ display: "flex", flexDirection: "column", gap: 4 }}>
              <label style={{ fontSize: "0.75rem", fontWeight: 700, color: "var(--uk-blue)", textTransform: "uppercase", letterSpacing: "0.5px" }}>Comment</label>
              <input
                className={shared.searchInput}
                placeholder="Search by comment…"
                value={commentSearch}
                onChange={(e) => setCommentSearch(e.target.value)}
              />
            </div>
            <div style={{ display: "flex", flexDirection: "column", gap: 4 }}>
              <label style={{ fontSize: "0.75rem", fontWeight: 700, color: "var(--uk-blue)", textTransform: "uppercase", letterSpacing: "0.5px" }}>Logic</label>
              <div style={{ display: "flex" }}>
                <button
                  className={shared.btn}
                  style={{ background: !useOrLogic ? "var(--uk-blue)" : "var(--white)", color: !useOrLogic ? "var(--white)" : "var(--uk-blue)", border: "1px solid var(--uk-blue)", borderRadius: "6px 0 0 6px", padding: "8px 12px" }}
                  onClick={() => { setUseOrLogic(false); setPage(0); }}
                  title="AND – all filters must match"
                >AND</button>
                <button
                  className={shared.btn}
                  style={{ background: useOrLogic ? "var(--uk-blue)" : "var(--white)", color: useOrLogic ? "var(--white)" : "var(--uk-blue)", border: "1px solid var(--uk-blue)", borderLeft: "none", borderRadius: "0 6px 6px 0", padding: "8px 12px" }}
                  onClick={() => { setUseOrLogic(true); setPage(0); }}
                  title="OR – any filter can match"
                >OR</button>
              </div>
            </div>
          </div>
          <div className={shared.tableWrapper}>
            <table className={shared.table}>
              <thead>
                <tr>
                  <th className={styles.idColumn}>ID</th>
                  <th>Name</th>
                  <th>Comment</th>
                  <th style={{ textAlign: "right" }}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {systems?.map((item) => (
                  <tr key={item.id}>
                    <td className={styles.idColumn}>{item.id}</td>
                    <td>{item.name}</td>
                    <td>{item.comment}</td>
                    <td className={styles.actionCell}>
                      {canUpdate && (
                        <button
                          className={`${shared.btn} ${shared.secondaryBtn}`}
                          onClick={() => openEditModal(item)}
                          disabled={isSubmitting}
                        >
                          Edit
                        </button>
                      )}
                      {canDelete && (
                        <button
                          className={`${shared.btn} ${shared.dangerBtn}`}
                          onClick={() => handleDelete(item.id, item.name)}
                          disabled={isSubmitting}
                        >
                          Delete
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination
            page={page}
            totalPages={totalPages}
            totalElements={pagedData?.totalElements}
            isLast={isLast}
            onPrev={() => setPage((p) => Math.max(0, p - 1))}
            onNext={() => setPage((p) => p + 1)}
          />
      </div>
    </div>
  );
}
