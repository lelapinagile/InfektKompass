"use client";

import { useState, useRef, useEffect, useCallback } from "react";
import useSWR from "swr";
import useSWRMutation from "swr/mutation";
import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";
import { useUser } from "@/app/_context/UserContext";
import AdminNav from "@/app/_components/AdminNav";
import Pagination from "@/app/_components/Pagination";
import { PagedResponse, DepartmentPageRequest } from "@/app/_types/pagination";
import shared from "@/styles/admin.shared.module.css";
import styles from "@/styles/admin.departments.module.css";

// ─── Types ───────────────────────────────────────────────────────────────────
interface Department {
  departmentId: number;
  name: string;
  comment: string | null;
  parentDepartmentId: number | null;
}

interface DepartmentTreeNode extends Department {
  children: DepartmentTreeNode[];
}

interface User { userId: number; firstname: string; lastname: string; email: string; }

// ─── Recursive tree renderer (pure function, no hooks) ───────────────────────
function renderTreeNode(
  node: DepartmentTreeNode,
  selectedId: number | null,
  expandedNodes: Set<number>,
  onToggle: (id: number) => void,
  onSelect: (id: number, name: string) => void,
  onEdit: (dept: Department) => void,
  onDelete: (id: number, name: string) => void,
  onAddChild: (id: number, name: string) => void,
  isSubmitting: boolean,
  depth: number,
  canUpdate: boolean,
  canCreate: boolean,
  canDelete: boolean,
): React.ReactNode {
  const isExpanded = expandedNodes.has(node.departmentId);
  const isActive = selectedId === node.departmentId;
  const hasChildren = node.children.length > 0;

  return (
    <div key={node.departmentId} className={styles.treeNode}>
      <div
        className={`${styles.treeRow} ${isActive ? styles.activeItem : ""}`}
        style={{ paddingLeft: `${12 + depth * 22}px`, cursor: isSubmitting ? "default" : "pointer" }}
        onClick={() => !isSubmitting && onSelect(node.departmentId, node.name)}
      >
        <span
          className={styles.expandIcon}
          style={{ visibility: hasChildren ? "visible" : "hidden", pointerEvents: hasChildren ? "auto" : "none" }}
          onClick={(e) => { e.stopPropagation(); hasChildren && onToggle(node.departmentId); }}
          aria-hidden="true"
        >
          {isExpanded ? "▾" : "▸"}
        </span>
        <span className={styles.treeLabel}>
          {node.name}
          {node.comment && <span className={styles.treeComment}> · {node.comment}</span>}
        </span>
        {canUpdate && (
          <button
            className={`${shared.btn} ${shared.neutralBtn} ${styles.deleteBtn}`}
            onClick={(e) => { e.stopPropagation(); onEdit(node); }}
            disabled={isSubmitting}
            title="Edit department"
          >
            Edit
          </button>
        )}
        {canCreate && (
          <button
            className={`${shared.btn} ${shared.secondaryBtn} ${styles.deleteBtn}`}
            onClick={(e) => { e.stopPropagation(); onAddChild(node.departmentId, node.name); }}
            disabled={isSubmitting}
            title="Add child department"
          >
            +
          </button>
        )}
        {canDelete && (
          <button
            className={`${shared.btn} ${shared.dangerBtn} ${styles.deleteBtn}`}
            onClick={(e) => { e.stopPropagation(); onDelete(node.departmentId, node.name); }}
            disabled={isSubmitting}
            title="Delete (also removes all sub-departments)"
          >
            ×
          </button>
        )}
      </div>
      {isExpanded && hasChildren && (
        <div>
          {node.children.map((child) =>
            renderTreeNode(child, selectedId, expandedNodes, onToggle, onSelect, onEdit, onDelete, onAddChild, isSubmitting, depth + 1, canUpdate, canCreate, canDelete)
          )}
        </div>
      )}
    </div>
  );
}

export default function DepartmentManagement() {
  const fetchWithCsrf = useFetchWithCsrf();
  const { hasPermission } = useUser();
  const canCreate = hasPermission("DEPT_CREATE");
  const canUpdate = hasPermission("DEPT_UPDATE");
  const canDelete = hasPermission("DEPT_DELETE");

  // ── Selection & submission ──────────────────────────────────────────────────
  const [selectedDeptId, setSelectedDeptId] = useState<number | null>(null);
  const [selectedDeptName, setSelectedDeptName] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);

  // ── Tree state ──────────────────────────────────────────────────────────────
  const [expandedNodes, setExpandedNodes] = useState<Set<number>>(new Set());
  const [treeCache, setTreeCache] = useState<Map<number, DepartmentTreeNode>>(new Map());
  const [loadingNodes, setLoadingNodes] = useState<Set<number>>(new Set());
  const [refreshKey, setRefreshKey] = useState(0);

  // ── Search / pagination ─────────────────────────────────────────────────────
  const [searchTerm, setSearchTerm] = useState("");
  const [debouncedSearch, setDebouncedSearch] = useState("");
  const [isRootFilter, setIsRootFilter] = useState<boolean | undefined>(undefined);
  const [page, setPage] = useState(0);
  const pageSize = 15;

  // ── Create modal ────────────────────────────────────────────────────────────
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [newDeptName, setNewDeptName] = useState("");
  const [newDeptComment, setNewDeptComment] = useState("");
  const [childParentId, setChildParentId] = useState<number | null>(null);
  const [childParentName, setChildParentName] = useState("");
  const [createError, setCreateError] = useState("");

  // ── Edit modal ──────────────────────────────────────────────────────────────
  const [showEditModal, setShowEditModal] = useState(false);
  const [editingDept, setEditingDept] = useState<Department | null>(null);
  const [editForm, setEditForm] = useState({ name: "", comment: "" });
  const [editError, setEditError] = useState("");

  // ── Member management ───────────────────────────────────────────────────────
  const [memberTerm, setMemberTerm] = useState("");
  const [selectedUserToAdd, setSelectedUserToAdd] = useState<User | null>(null);
  const [showMemberDropdown, setShowMemberDropdown] = useState(false);
  const [memberError, setMemberError] = useState("");
  const memberSearchRef = useRef<HTMLDivElement>(null);

  const isSearchMode = debouncedSearch.length > 0 || isRootFilter !== undefined;

  // Debounce search → reset to page 0
  useEffect(() => {
    const t = setTimeout(() => { setDebouncedSearch(searchTerm); setPage(0); }, 400);
    return () => clearTimeout(t);
  }, [searchTerm]);

  // ── SWR: root departments ───────────────────────────────────────────────────
  const { data: roots, mutate: refreshRoots } = useSWR<Department[]>(
    ["/api/departments/roots", refreshKey],
    async ([url]: [string]) => { const res = await fetchWithCsrf(url); return res.json(); }
  );

  // ── SWR: paginated search (active only when search mode) ───────────────────
  const { data: pageData } = useSWR<PagedResponse<Department>>(
    isSearchMode ? ["/api/departments/search/page", debouncedSearch, page, pageSize, isRootFilter] : null,
    async ([, name, p, size, isRoot]: [string, string, number, number, boolean | undefined]) => {
      const body: DepartmentPageRequest = { name: name || undefined, page: p, size, sortBy: "name", ascending: true, isRoot: isRoot };
      const res = await fetchWithCsrf("/api/departments/search/page", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(body),
      });
      return res.json();
    }
  );

  // ── SWR: members for selected department ───────────────────────────────────
  const { data: members, mutate: refreshMembers } = useSWR<User[]>(
    selectedDeptId ? [`/api/departments/${selectedDeptId}/users`] : null,
    async ([url]: [string]) => { const res = await fetchWithCsrf(url); return res.json(); }
  );

  // ── SWR Mutation: user search for member add ────────────────────────────────
  const { data: userSearchResults, trigger: searchUsers } = useSWRMutation(
    "/api/users/search",
    async (url: string, { arg }: { arg: string }) => {
      const res = await fetchWithCsrf(url, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ email: arg, page: 0, size: 10, sortBy: "email", ascending: true }),
      });
      const data = await res.json();
      return Array.isArray(data) ? data : (data.content ?? []);
    }
  );

  // ── Close dropdowns on outside click ───────────────────────────────────────
  useEffect(() => {
    const h = (e: MouseEvent) => {
      if (memberSearchRef.current && !memberSearchRef.current.contains(e.target as Node))
        setShowMemberDropdown(false);
    };
    document.addEventListener("mousedown", h);
    return () => document.removeEventListener("mousedown", h);
  }, []);

  // ── Debounce member search ──────────────────────────────────────────────────
  useEffect(() => {
    if (memberTerm.length > 1 && !selectedUserToAdd) {
      searchUsers(memberTerm);
      setShowMemberDropdown(true);
    } else {
      setShowMemberDropdown(false);
    }
  }, [memberTerm, searchUsers, selectedUserToAdd]);

  // ── Invalidate the tree cache and reload roots ──────────────────────────────
  const invalidateAll = useCallback(() => {
    setTreeCache(new Map());
    setExpandedNodes(new Set());
    setRefreshKey((k) => k + 1);
  }, []);

  // ── Toggle tree node (fetch subtree on first expand of a root) ──────────────
  const handleToggle = useCallback(
    async (nodeId: number, isRoot: boolean) => {
      setExpandedNodes((prev) => {
        const next = new Set(prev);
        if (next.has(nodeId)) { next.delete(nodeId); } else { next.add(nodeId); }
        return next;
      });
      if (isRoot && !treeCache.has(nodeId)) {
        setLoadingNodes((prev) => new Set([...prev, nodeId]));
        try {
          const res = await fetchWithCsrf(`/api/departments/${nodeId}/tree`);
          const data: DepartmentTreeNode = await res.json();
          setTreeCache((prev) => new Map([...prev, [nodeId, data]]));
        } catch (e) {
          console.error("Failed to load department tree", e);
        } finally {
          setLoadingNodes((prev) => { const n = new Set(prev); n.delete(nodeId); return n; });
        }
      }
    },
    [fetchWithCsrf, treeCache]
  );

  // ── Handlers ─────────────────────────────────────────────────────────────────
  const handleSelect = (id: number, name: string) => {
    setSelectedDeptId(id);
    setSelectedDeptName(name);
    setMemberTerm("");
    setSelectedUserToAdd(null);
  };

  const openCreateModal = (parentId: number | null, parentName: string) => {
    setChildParentId(parentId);
    setChildParentName(parentName);
    setNewDeptName("");
    setNewDeptComment("");
    setCreateError("");
    setShowCreateModal(true);
  };

  const handleCreate = async () => {
    if (!newDeptName.trim() || isSubmitting) return;
    setIsSubmitting(true);
    setCreateError("");
    try {
      const res = await fetchWithCsrf("/api/departments", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          name: newDeptName.trim(),
          comment: newDeptComment.trim() || null,
          parentDepartmentId: childParentId,
        }),
      });
      if (res.ok) {
        setShowCreateModal(false);
        setNewDeptName("");
        setNewDeptComment("");
        setChildParentId(null);
        setChildParentName("");
        invalidateAll();
      } else {
        const err = await res.json().catch(() => ({})) as { message?: string; error?: string };
        setCreateError(err.message || err.error || "Failed to create department.");
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleAddChild = (parentId: number, parentName: string) => {
    openCreateModal(parentId, parentName);
  };

  const handleDelete = async (id: number, name: string) => {
    if (isSubmitting) return;
    if (!confirm(`Delete "${name}" and all its sub-departments?`)) return;
    setIsSubmitting(true);
    try {
      const res = await fetchWithCsrf(`/api/departments/${id}`, { method: "DELETE" });
      if (res.ok) {
        if (selectedDeptId === id) { setSelectedDeptId(null); setSelectedDeptName(""); }
        invalidateAll();
      } else {
        const err = await res.json().catch(() => ({})) as { message?: string; error?: string };
        alert(err.message || err.error || "Failed to delete department.");
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleEdit = (dept: Department) => {
    setEditingDept(dept);
    setEditForm({ name: dept.name, comment: dept.comment || "" });
    setEditError("");
    setShowEditModal(true);
  };

  const handleSaveEdit = async () => {
    if (!editForm.name.trim() || isSubmitting || !editingDept) return;
    setIsSubmitting(true);
    setEditError("");
    try {
      const res = await fetchWithCsrf(`/api/departments/${editingDept.departmentId}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ name: editForm.name.trim(), comment: editForm.comment.trim() || null }),
      });
      if (res.ok) {
        if (selectedDeptId === editingDept.departmentId) {
          setSelectedDeptName(editForm.name.trim());
        }
        setShowEditModal(false);
        setEditingDept(null);
        invalidateAll();
      } else {
        const err = await res.json().catch(() => ({})) as { message?: string; error?: string };
        setEditError(err.message || err.error || "Failed to update department.");
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  const addUserToDept = async () => {
    if (!selectedDeptId || !selectedUserToAdd || isSubmitting) return;
    setIsSubmitting(true);
    setMemberError("");
    try {
      const res = await fetchWithCsrf(
        `/api/departments/${selectedDeptId}/users/${selectedUserToAdd.userId}`,
        { method: "POST" }
      );
      if (res.ok) {
        refreshMembers();
        setMemberTerm("");
        setSelectedUserToAdd(null);
      } else {
        const err = await res.json().catch(() => ({})) as { message?: string; error?: string };
        setMemberError(err.message || err.error || "Failed to add user.");
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  const removeUserFromDept = async (userId: number) => {
    if (!selectedDeptId || isSubmitting) return;
    if (!confirm("Remove this user from the department?")) return;
    setIsSubmitting(true);
    setMemberError("");
    try {
      const res = await fetchWithCsrf(
        `/api/departments/${selectedDeptId}/users/${userId}`,
        { method: "DELETE" }
      );
      if (res.ok) {
        refreshMembers();
      } else {
        const err = await res.json().catch(() => ({})) as { message?: string; error?: string };
        setMemberError(err.message || err.error || "Failed to remove user.");
      }
    } finally {
      setIsSubmitting(false);
    }
  };

  // Pagination helpers
  const totalPages = pageData?.totalPages ?? 1;
  const isLastPage = pageData?.last ?? true;

  // ── Render ───────────────────────────────────────────────────────────────────
  return (
    <div className={shared.body}>
      <header>
        <h1>Department Management</h1>
      </header>
      <AdminNav />

      {/* ── Create Department Modal ───────────────────────────────────────── */}
      {showCreateModal && (
        <div style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,0.45)", zIndex: 1000, display: "flex", alignItems: "center", justifyContent: "center" }}>
          <div style={{ background: "var(--white)", borderRadius: 12, padding: "32px", width: "min(480px, 95vw)", boxShadow: "0 20px 40px rgba(0,0,0,0.2)" }}>
            <h2 style={{ marginTop: 0, color: "var(--uk-blue)" }}>
              {childParentId !== null ? "Add Sub-Department" : "Add Root Department"}
            </h2>
            {childParentId !== null && (
              <p style={{ fontSize: "0.85rem", color: "var(--gray-text)", margin: "0 0 16px" }}>
                Child of: <strong>{childParentName}</strong>
              </p>
            )}
            <div style={{ display: "flex", flexDirection: "column", gap: "12px" }}>
              <div>
                <label style={{ display: "block", marginBottom: 4, fontSize: "0.85rem", color: "var(--gray-text)" }}>Name</label>
                <input
                  className={shared.input}
                  placeholder="Department name"
                  value={newDeptName}
                  onChange={(e) => { setNewDeptName(e.target.value); setCreateError(""); }}
                  disabled={isSubmitting}
                  autoFocus
                />
              </div>
              <div>
                <label style={{ display: "block", marginBottom: 4, fontSize: "0.85rem", color: "var(--gray-text)" }}>Comment</label>
                <input
                  className={shared.input}
                  placeholder="Optional comment"
                  value={newDeptComment}
                  onChange={(e) => setNewDeptComment(e.target.value)}
                  disabled={isSubmitting}
                />
              </div>
            </div>
            {createError && <p style={{ color: "var(--danger)", marginTop: 12, fontSize: "0.9rem" }}>{createError}</p>}
            <div style={{ display: "flex", gap: 12, marginTop: 24, justifyContent: "flex-end" }}>
              <button
                className={`${shared.btn} ${shared.neutralBtn}`}
                onClick={() => { setShowCreateModal(false); setCreateError(""); }}
                disabled={isSubmitting}
              >
                Cancel
              </button>
              <button
                className={`${shared.btn} ${shared.primaryBtn}`}
                onClick={handleCreate}
                disabled={isSubmitting || !newDeptName.trim()}
              >
                {isSubmitting ? "Creating…" : "Create"}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* ── Edit Department Modal ─────────────────────────────────────────── */}
      {showEditModal && editingDept && (
        <div style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,0.45)", zIndex: 1000, display: "flex", alignItems: "center", justifyContent: "center" }}>
          <div style={{ background: "var(--white)", borderRadius: 12, padding: "32px", width: "min(480px, 95vw)", boxShadow: "0 20px 40px rgba(0,0,0,0.2)" }}>
            <h2 style={{ marginTop: 0, color: "var(--uk-blue)" }}>Edit Department</h2>
            <div style={{ display: "flex", flexDirection: "column", gap: "12px" }}>
              <div>
                <label style={{ display: "block", marginBottom: 4, fontSize: "0.85rem", color: "var(--gray-text)" }}>Name</label>
                <input
                  className={shared.input}
                  value={editForm.name}
                  onChange={(e) => { setEditForm({ ...editForm, name: e.target.value }); setEditError(""); }}
                  disabled={isSubmitting}
                  autoFocus
                />
              </div>
              <div>
                <label style={{ display: "block", marginBottom: 4, fontSize: "0.85rem", color: "var(--gray-text)" }}>Comment</label>
                <input
                  className={shared.input}
                  placeholder="Optional comment"
                  value={editForm.comment}
                  onChange={(e) => setEditForm({ ...editForm, comment: e.target.value })}
                  disabled={isSubmitting}
                />
              </div>
            </div>
            {editError && <p style={{ color: "var(--danger)", marginTop: 12, fontSize: "0.9rem" }}>{editError}</p>}
            <div style={{ display: "flex", gap: 12, marginTop: 24, justifyContent: "flex-end" }}>
              <button
                className={`${shared.btn} ${shared.neutralBtn}`}
                onClick={() => { setShowEditModal(false); setEditingDept(null); setEditError(""); }}
                disabled={isSubmitting}
              >
                Cancel
              </button>
              <button
                className={`${shared.btn} ${shared.primaryBtn}`}
                onClick={handleSaveEdit}
                disabled={isSubmitting || !editForm.name.trim()}
              >
                {isSubmitting ? "Saving…" : "Update"}
              </button>
            </div>
          </div>
        </div>
      )}

      <div className={styles.layoutGrid}>

        {/* ── Left: Department Tree / Search ──────────────────────────── */}
        <div className={styles.panel}>
          <div className={styles.panelHeader} style={{ display: "flex", alignItems: "center", justifyContent: "space-between" }}>
            <span>Departments</span>
            {canCreate && (
              <button
                className={`${shared.btn} ${shared.primaryBtn}`}
                style={{ fontSize: "0.75rem", padding: "4px 10px", textTransform: "none", fontWeight: 600 }}
                onClick={() => openCreateModal(null, "")}
                title="Add root department"
              >
                + Add Root
              </button>
            )}
          </div>

          {/* Search */}
          <div className={styles.treeSearchRow}>
            <input
              className={shared.input}
              placeholder="Search departments…"
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
            />
          </div>

          {/* Root-only filter toggle */}
          <div style={{ padding: "0 12px 8px", display: "flex", alignItems: "center", gap: 8 }}>
            <button
              className={shared.btn}
              style={{ background: isRootFilter ? "var(--uk-blue)" : "var(--white)", color: isRootFilter ? "var(--white)" : "var(--uk-blue)", border: "1px solid var(--uk-blue)", borderRadius: 6, padding: "5px 10px", fontSize: "0.8rem" }}
              onClick={() => { setIsRootFilter(isRootFilter ? undefined : true); setPage(0); }}
              title={isRootFilter ? "Show all departments" : "Show only root (top-level) departments"}
            >
              {isRootFilter ? "✓ Root only" : "Root only"}
            </button>
          </div>

          {/* Tree View (when no search term) */}
          {!isSearchMode && (
            <div className={styles.treeContainer}>
              {!roots ? (
                <div className={styles.emptyState}>Loading…</div>
              ) : roots.length === 0 ? (
                <div className={styles.emptyState}>No departments yet. Create one above.</div>
              ) : (
                roots.map((root) => {
                  const isExpanded = expandedNodes.has(root.departmentId);
                  const isLoading = loadingNodes.has(root.departmentId);
                  const isActive = selectedDeptId === root.departmentId;
                  const treeNode = treeCache.get(root.departmentId);

                  return (
                    <div key={root.departmentId} className={styles.treeNode}>
                      <div
                        className={`${styles.treeRow} ${isActive ? styles.activeItem : ""}`}
                        style={{ paddingLeft: "12px", cursor: isSubmitting ? "default" : "pointer" }}
                        onClick={() => !isSubmitting && handleSelect(root.departmentId, root.name)}
                      >
                        <span
                          className={styles.expandIcon}
                          onClick={(e) => { e.stopPropagation(); handleToggle(root.departmentId, true); }}
                          aria-hidden="true"
                        >
                          {isLoading ? "…" : isExpanded ? "▾" : "▸"}
                        </span>
                        <span className={styles.treeLabel}>
                          {root.name}
                          {root.comment && <span className={styles.treeComment}> · {root.comment}</span>}
                        </span>
                        {canUpdate && (
                          <button
                            className={`${shared.btn} ${shared.neutralBtn} ${styles.deleteBtn}`}
                            onClick={(e) => { e.stopPropagation(); handleEdit(root); }}
                            disabled={isSubmitting}
                            title="Edit department"
                          >
                            Edit
                          </button>
                        )}
                        {canCreate && (
                          <button
                            className={`${shared.btn} ${shared.secondaryBtn} ${styles.deleteBtn}`}
                            onClick={(e) => { e.stopPropagation(); handleAddChild(root.departmentId, root.name); }}
                            disabled={isSubmitting}
                            title="Add child department"
                          >
                            +
                          </button>
                        )}
                        {canDelete && (
                          <button
                            className={`${shared.btn} ${shared.dangerBtn} ${styles.deleteBtn}`}
                            onClick={(e) => { e.stopPropagation(); handleDelete(root.departmentId, root.name); }}
                            disabled={isSubmitting}
                            title="Delete department and all sub-departments"
                          >
                            ×
                          </button>
                        )}
                      </div>
                      {isExpanded && treeNode && treeNode.children.length > 0 && (
                        <div>
                          {treeNode.children.map((child) =>
                            renderTreeNode(
                              child, selectedDeptId, expandedNodes,
                              (id) => handleToggle(id, false),
                              handleSelect, handleEdit, handleDelete, handleAddChild, isSubmitting, 1, canUpdate, canCreate, canDelete
                            )
                          )}
                        </div>
                      )}
                      {isExpanded && treeNode && treeNode.children.length === 0 && !isLoading && (
                        <div className={styles.treeEmpty}>No sub-departments</div>
                      )}
                    </div>
                  );
                })
              )}
            </div>
          )}

          {/* Paginated Search List (when search term active) */}
          {isSearchMode && (
            <>
              <div className={styles.treeContainer}>
                {!pageData ? (
                  <div className={styles.emptyState}>Searching…</div>
                ) : pageData.content.length === 0 ? (
                  <div className={styles.emptyState}>No departments found.</div>
                ) : (
                  pageData.content.map((dept) => (
                    <div
                      key={dept.departmentId}
                      className={`${styles.treeRow} ${selectedDeptId === dept.departmentId ? styles.activeItem : ""}`}
                      style={{ paddingLeft: "12px", cursor: isSubmitting ? "default" : "pointer" }}
                      onClick={() => !isSubmitting && handleSelect(dept.departmentId, dept.name)}
                    >
                      <span className={styles.expandIcon} style={{ visibility: "hidden", pointerEvents: "none" }}>▸</span>
                      <span className={styles.treeLabel}>
                        {dept.name}
                        {dept.parentDepartmentId && (
                          <span className={styles.treeComment}> (sub-department)</span>
                        )}
                      </span>
                      {canUpdate && (
                        <button
                          className={`${shared.btn} ${shared.neutralBtn} ${styles.deleteBtn}`}
                          onClick={(e) => { e.stopPropagation(); handleEdit(dept); }}
                          disabled={isSubmitting}
                          title="Edit department"
                        >
                          Edit
                        </button>
                      )}
                      {canDelete && (
                        <button
                          className={`${shared.btn} ${shared.dangerBtn} ${styles.deleteBtn}`}
                          onClick={(e) => { e.stopPropagation(); handleDelete(dept.departmentId, dept.name); }}
                          disabled={isSubmitting}
                        >
                          ×
                        </button>
                      )}
                    </div>
                  ))
                )}
              </div>
              {/* Pagination bar */}
              <Pagination
                page={page}
                totalPages={totalPages}
                totalElements={pageData?.totalElements}
                isLast={isLastPage}
                onPrev={() => setPage((p) => Math.max(0, p - 1))}
                onNext={() => setPage((p) => p + 1)}
              />
            </>
          )}
        </div>

        {/* ── Right: Member Management ──────────────────────────────────── */}
        <div className={styles.detailView}>
          {!selectedDeptId ? (
            <div className={styles.emptyState}>
              Select a department to manage its members.
            </div>
          ) : (
            <>
              <div className={styles.detailHeader}>
                <h2>{selectedDeptName} — Members</h2>
                {canUpdate && (
                  <div className={styles.memberSearchRow}>
                    <div className={styles.searchBox} ref={memberSearchRef}>
                      <input
                        className={shared.input}
                        placeholder="Find user by email…"
                        value={selectedUserToAdd ? selectedUserToAdd.email : memberTerm}
                        onChange={(e) => {
                          if (selectedUserToAdd) setSelectedUserToAdd(null);
                          setMemberTerm(e.target.value);
                          setMemberError("");
                        }}
                        disabled={isSubmitting}
                      />
                      {showMemberDropdown && userSearchResults && (userSearchResults as User[]).length > 0 && (
                        <div className={styles.dropdown}>
                          {(userSearchResults as User[]).map((u) => (
                            <div
                              key={u.userId}
                              className={styles.dropdownItem}
                              onClick={() => {
                                setSelectedUserToAdd(u);
                                setMemberTerm(u.email);
                                setShowMemberDropdown(false);
                              }}
                            >
                              <div className={styles.userEmail}>{u.email}</div>
                              <div style={{ fontSize: "0.75rem", color: "#666" }}>
                                {u.firstname} {u.lastname}
                              </div>
                            </div>
                          ))}
                        </div>
                      )}
                    </div>
                    <button
                      className={`${shared.btn} ${shared.secondaryBtn}`}
                      disabled={!selectedUserToAdd || isSubmitting}
                      onClick={addUserToDept}
                    >
                      Add Member
                    </button>
                  </div>
                )}
                {memberError && <p style={{ color: "var(--danger)", fontSize: "0.85rem", marginTop: 6 }}>{memberError}</p>}
              </div>

              <div className={styles.tableScrollContainer}>
                <table className={styles.membersTable}>
                  <thead>
                    <tr>
                      <th>User</th>
                      <th>Email</th>
                      <th className={styles.actionCell}>Action</th>
                    </tr>
                  </thead>
                  <tbody>
                    {members?.map((user: User) => (
                      <tr key={user.userId}>
                        <td>{user.firstname} {user.lastname}</td>
                        <td>{user.email}</td>
                        <td className={styles.actionCell}>
                          {canUpdate && (
                            <button
                              className={`${shared.btn} ${shared.dangerBtn}`}
                              onClick={() => removeUserFromDept(user.userId)}
                              disabled={isSubmitting}
                            >
                              Remove
                            </button>
                          )}
                        </td>
                      </tr>
                    ))}
                    {(!members || members.length === 0) && (
                      <tr>
                        <td colSpan={3} className={styles.emptyTable}>
                          No members in this department.
                        </td>
                      </tr>
                    )}
                  </tbody>
                </table>
              </div>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
