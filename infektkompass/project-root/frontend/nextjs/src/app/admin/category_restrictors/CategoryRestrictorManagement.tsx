"use client";

import { useState, useEffect } from "react";
import useSWR from "swr";
import { useFetchWithCsrf, getApiError } from "@/app/api/fetchWithCsrf";
import { useUser } from "@/app/_context/UserContext";
import AdminNav from "@/app/_components/AdminNav";
import Pagination from "@/app/_components/Pagination";
import { CategoryRestrictor } from "@/app/_types/anti-infectives";
import { PagedResponse, CategoryRestrictorsPageRequest } from "@/app/_types/pagination";
import shared from "@/styles/admin.shared.module.css";
import styles from "@/styles/admin.categories.module.css";

export default function CategoryRestrictorManagement() {
  const fetchWithCsrf = useFetchWithCsrf();
  const { hasPermission } = useUser();
  const canCreate = hasPermission("CATEGORY_RESTRICTOR_CREATE");
  const canUpdate = hasPermission("CATEGORY_RESTRICTOR_UPDATE");
  const canDelete = hasPermission("CATEGORY_RESTRICTOR_DELETE");

  const [formData, setFormData] = useState({ name: "", description: "", color: "#3182ce" });
  const [editingItem, setEditingItem] = useState<CategoryRestrictor | null>(null);
  const [showModal, setShowModal] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [formError, setFormError] = useState("");

  // ── Pagination & search ─────────────────────────────────────────────────────
  const [page, setPage] = useState(0);
  const pageSize = 15;
  const [filters, setFilters] = useState({ name: "", description: "" });
  const [debouncedFilters, setDebouncedFilters] = useState({ name: "", description: "" });
  const [useOrLogic, setUseOrLogic] = useState(false);

  useEffect(() => {
    const t = setTimeout(() => { setDebouncedFilters(filters); setPage(0); }, 400);
    return () => clearTimeout(t);
  }, [filters]);

  const searchBody: CategoryRestrictorsPageRequest = {
    page,
    size: pageSize,
    sortBy: "name",
    ascending: true,
    useOrLogic: useOrLogic || undefined,
    name: debouncedFilters.name || undefined,
    description: debouncedFilters.description || undefined,
  };

  const { data: pagedData, mutate: refresh } = useSWR<PagedResponse<CategoryRestrictor>>(
    ["/api/categoryrestrictors/search/page", page, debouncedFilters, useOrLogic],
    async () => (await fetchWithCsrf("/api/categoryrestrictors/search/page", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(searchBody),
    })).json()
  );

  const restrictors = pagedData?.content ?? [];
  const totalPages = pagedData?.totalPages ?? 1;
  const isLast = pagedData?.last ?? true;

  const openAddModal = () => {
    setEditingItem(null);
    setFormData({ name: "", description: "", color: "#3182ce" });
    setFormError("");
    setShowModal(true);
  };

  const openEditModal = (item: CategoryRestrictor) => {
    setEditingItem(item);
    setFormData({ name: item.name || "", description: item.description || "", color: item.color || "#3182ce" });
    setFormError("");
    setShowModal(true);
  };

  const closeModal = () => {
    setShowModal(false);
    setEditingItem(null);
    setFormData({ name: "", description: "", color: "#3182ce" });
    setFormError("");
  };

  const handleSave = async () => {
    if (!formData.name.trim() || isSubmitting) return;
    setFormError("");
    setIsSubmitting(true);

    try {
      const isEditing = !!editingItem;
      const url = isEditing ? `/api/categoryrestrictors/${editingItem.id}` : "/api/categoryrestrictors";

      const res = await fetchWithCsrf(url, {
        method: isEditing ? "PUT" : "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(formData),
      });

      if (res.ok) {
        closeModal();
        refresh();
      } else {
        setFormError(await getApiError(res, "Failed to save category restrictor"));
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleDelete = async (id: number, name: string) => {
    if (isSubmitting) return;
    if (!confirm(`Delete "${name}"?`)) return;
    setIsSubmitting(true);
    try {
      const res = await fetchWithCsrf(`/api/categoryrestrictors/${id}`, { method: "DELETE" });
      if (res.ok) refresh();
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className={shared.body}>
      <header style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "8px" }}>
        <h1>Category Restrictors</h1>
        {canCreate && (
          <button className={`${shared.btn} ${shared.secondaryBtn}`} onClick={openAddModal}>
            + Add Restrictor
          </button>
        )}
      </header>
      <AdminNav />

      {/* ── Add / Edit Modal ──────────────────────────────────────────────── */}
      {showModal && (
        <div style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,0.45)", zIndex: 1000, display: "flex", alignItems: "center", justifyContent: "center" }}>
          <div style={{ background: "var(--white)", borderRadius: 12, padding: "32px", width: "min(480px, 95vw)", boxShadow: "0 20px 40px rgba(0,0,0,0.2)" }}>
            <h2 style={{ marginTop: 0, color: "var(--uk-blue)" }}>{editingItem ? "Edit Category Restrictor" : "Add Category Restrictor"}</h2>
            <div style={{ display: "flex", flexDirection: "column", gap: "12px" }}>
              <div>
                <label style={{ display: "block", marginBottom: 4, fontSize: "0.85rem", color: "var(--gray-text)" }}>Name</label>
                <input
                  className={shared.input}
                  value={formData.name}
                  onChange={e => setFormData({ ...formData, name: e.target.value })}
                  disabled={isSubmitting}
                  autoFocus
                />
              </div>
              <div>
                <label style={{ display: "block", marginBottom: 4, fontSize: "0.85rem", color: "var(--gray-text)" }}>Description</label>
                <input
                  className={shared.input}
                  value={formData.description}
                  onChange={e => setFormData({ ...formData, description: e.target.value })}
                  disabled={isSubmitting}
                />
              </div>
              <div>
                <label style={{ display: "block", marginBottom: 4, fontSize: "0.85rem", color: "var(--gray-text)" }}>Color</label>
                <div className={styles.colorWrapper}>
                  <input
                    type="color"
                    className={styles.colorInput}
                    value={formData.color}
                    onChange={e => setFormData({ ...formData, color: e.target.value })}
                    disabled={isSubmitting}
                  />
                  <span className={styles.colorValue}>{formData.color}</span>
                </div>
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

      <div className={shared.searchBar} style={{ flexWrap: "wrap", gap: 12 }}>
        <div style={{ display: "flex", flexDirection: "column", gap: 4 }}>
          <label style={{ fontSize: "0.75rem", fontWeight: 700, color: "var(--uk-blue)", textTransform: "uppercase", letterSpacing: "0.5px" }}>Name</label>
          <input
            className={shared.searchInput}
            placeholder="Search by name…"
            value={filters.name}
            onChange={(e) => setFilters({ ...filters, name: e.target.value })}
          />
        </div>
        <div style={{ display: "flex", flexDirection: "column", gap: 4 }}>
          <label style={{ fontSize: "0.75rem", fontWeight: 700, color: "var(--uk-blue)", textTransform: "uppercase", letterSpacing: "0.5px" }}>Description</label>
          <input
            className={shared.searchInput}
            placeholder="Search by description…"
            value={filters.description}
            onChange={(e) => setFilters({ ...filters, description: e.target.value })}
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

      <div className={shared.card}>
        <div className={shared.tableWrapper}>
          <table className={shared.table}>
            <thead>
              <tr>
                <th>Color</th>
                <th>Name</th>
                <th>Description</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {restrictors?.map((item) => (
                <tr key={item.id}>
                  <td>
                    <div className={styles.colorSwatch} style={{ backgroundColor: item.color }} />
                  </td>
                  <td>{item.name}</td>
                  <td>{item.description}</td>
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
