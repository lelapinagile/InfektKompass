"use client";

import { useState, useEffect } from "react";
import useSWR from "swr";
import { useFetchWithCsrf, getApiError } from "@/app/api/fetchWithCsrf";
import { useUser } from "@/app/_context/UserContext";
import AdminNav from "@/app/_components/AdminNav";
import Pagination from "@/app/_components/Pagination";
import { Route } from "@/app/_types/anti-infectives";
import { PagedResponse, RoutePageRequest } from "@/app/_types/pagination";
import shared from "@/styles/admin.shared.module.css";
import styles from "@/styles/admin.routes.module.css";

export default function RouteManagement() {
  const fetchWithCsrf = useFetchWithCsrf();
  const { hasPermission } = useUser();
  const canCreate = hasPermission("ROUTE_CREATE");
  const canUpdate = hasPermission("ROUTE_UPDATE");
  const canDelete = hasPermission("ROUTE_DELETE");

  const [routeName, setRouteName] = useState("");
  const [editingRoute, setEditingRoute] = useState<Route | null>(null);
  const [showModal, setShowModal] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [formError, setFormError] = useState("");

  // ── Pagination & search ─────────────────────────────────────────────────────
  const [page, setPage] = useState(0);
  const pageSize = 15;
  const [searchTerm, setSearchTerm] = useState("");
  const [debouncedSearch, setDebouncedSearch] = useState("");

  useEffect(() => {
    const t = setTimeout(() => { setDebouncedSearch(searchTerm); setPage(0); }, 400);
    return () => clearTimeout(t);
  }, [searchTerm]);

  const searchBody: RoutePageRequest = {
    page,
    size: pageSize,
    sortBy: "name",
    ascending: true,
    name: debouncedSearch || undefined,
  };

  const { data: pagedData, mutate: refreshRoutes } = useSWR<PagedResponse<Route>>(
    ["/api/routes/search/page", page, debouncedSearch],
    async () => (await fetchWithCsrf("/api/routes/search/page", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(searchBody),
    })).json()
  );

  const routes = pagedData?.content ?? [];
  const totalPages = pagedData?.totalPages ?? 1;
  const isLast = pagedData?.last ?? true;

  const openAddModal = () => {
    setEditingRoute(null);
    setRouteName("");
    setFormError("");
    setShowModal(true);
  };

  const openEditModal = (route: Route) => {
    setEditingRoute(route);
    setRouteName(route.name || "");
    setFormError("");
    setShowModal(true);
  };

  const closeModal = () => {
    setShowModal(false);
    setEditingRoute(null);
    setRouteName("");
    setFormError("");
  };

  const handleSubmit = async () => {
    if (!routeName.trim() || isSubmitting) return;
    setFormError("");
    setIsSubmitting(true);
    try {
      const isEditing = !!editingRoute;
      const url = isEditing ? `/api/routes/${editingRoute.id}` : "/api/routes";
      const method = isEditing ? "PUT" : "POST";

      const res = await fetchWithCsrf(url, {
        method,
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ name: routeName }),
      });

      if (res.ok) {
        closeModal();
        refreshRoutes();
      } else {
        setFormError(await getApiError(res, "Failed to save route"));
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleDeleteRoute = async (id: number, name: string) => {
    if (isSubmitting) return;
    if (!confirm(`Delete route "${name}"?`)) return;
    setIsSubmitting(true);
    try {
      const res = await fetchWithCsrf(`/api/routes/${id}`, { method: "DELETE" });
      if (res.ok) refreshRoutes();
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className={shared.body}>
      <header style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "8px" }}>
        <h1>Route Management</h1>
        {canCreate && (
          <button className={`${shared.btn} ${shared.secondaryBtn}`} onClick={openAddModal}>
            + Add Route
          </button>
        )}
      </header>
      <AdminNav />

      {/* ── Add / Edit Modal ──────────────────────────────────────────────── */}
      {showModal && (
        <div style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,0.45)", zIndex: 1000, display: "flex", alignItems: "center", justifyContent: "center" }}>
          <div style={{ background: "var(--white)", borderRadius: 12, padding: "32px", width: "min(480px, 95vw)", boxShadow: "0 20px 40px rgba(0,0,0,0.2)" }}>
            <h2 style={{ marginTop: 0, color: "var(--uk-blue)" }}>{editingRoute ? "Edit Route" : "Add New Route"}</h2>
            <div>
              <label style={{ display: "block", marginBottom: 4, fontSize: "0.85rem", color: "var(--gray-text)" }}>Route Name</label>
              <input
                className={shared.input}
                placeholder="Route name"
                value={routeName}
                onChange={(e) => setRouteName(e.target.value)}
                disabled={isSubmitting}
                autoFocus
              />
            </div>
            {formError && <p style={{ color: "var(--danger)", marginTop: 12, fontSize: "0.9rem" }}>{formError}</p>}
            <div style={{ display: "flex", gap: 12, marginTop: 24, justifyContent: "flex-end" }}>
              <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={closeModal} disabled={isSubmitting}>Cancel</button>
              <button className={`${shared.btn} ${shared.primaryBtn}`} onClick={handleSubmit} disabled={isSubmitting || !routeName.trim()}>
                {isSubmitting ? "Saving…" : (editingRoute ? "Update" : "Add")}
              </button>
            </div>
          </div>
        </div>
      )}

      <div className={styles.wrapper}>
        <div className={styles.listArea}>
          <div className={shared.searchBar}>
            <input
              className={shared.searchInput}
              placeholder="Search by name..."
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
            />
          </div>
          <div className={shared.tableWrapper}>
            <table className={shared.table}>
              <thead>
                <tr>
                  <th className={styles.idColumn}>ID</th>
                  <th>Name</th>
                  <th className={styles.actionColumn}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {routes?.map((route) => (
                  <tr key={route.id}>
                    <td>{route.id}</td>
                    <td>{route.name}</td>
                    <td>
                      <div className={styles.actionCell}>
                        {canUpdate && (
                          <button
                            className={`${shared.btn} ${shared.secondaryBtn}`}
                            onClick={() => openEditModal(route)}
                            disabled={isSubmitting}
                          >
                            Edit
                          </button>
                        )}
                        {canDelete && (
                          <button
                            className={`${shared.btn} ${shared.dangerBtn}`}
                            onClick={() => handleDeleteRoute(route.id, route.name!)}
                            disabled={isSubmitting}
                          >
                            Delete
                          </button>
                        )}
                      </div>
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
    </div>
  );
}
