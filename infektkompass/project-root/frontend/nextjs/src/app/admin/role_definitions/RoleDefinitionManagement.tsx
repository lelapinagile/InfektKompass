"use client";

import { useState, useEffect } from "react";
import useSWR from "swr";
import { useFetchWithCsrf, getApiError } from "@/app/api/fetchWithCsrf";
import { useUser } from "@/app/_context/UserContext";
import AdminNav from "@/app/_components/AdminNav";
import Pagination from "@/app/_components/Pagination";
import { PagedResponse, RolePageRequest, PermissionPageRequest } from "@/app/_types/pagination";
import shared from "@/styles/admin.shared.module.css";
import styles from "@/styles/admin.roles.module.css";

interface Role { roleId: number; name: string; description: string; }
interface Permission { permissionId: number; name: string; description: string; }
interface AssignedPermission { permissionId: number; }

export default function RoleDefinitionManagement() {
  const fetchWithCsrf = useFetchWithCsrf();
  const { hasPermission } = useUser();
  const canCreate = hasPermission("ROLE_CREATE");
  const canUpdate = hasPermission("ROLE_UPDATE");
  const canDelete = hasPermission("ROLE_DELETE");
  const canAssignPermission = hasPermission("ROLE_ASSIGN_PERMISSION");

  const [selectedRole, setSelectedRole] = useState<Role | null>(null);
  const [isSubmitting, setIsSubmitting] = useState(false);

  // ── Add Role Modal ──────────────────────────────────────────────────────────
  const [showAddModal, setShowAddModal] = useState(false);
  const [newRole, setNewRole] = useState({ name: "", description: "" });
  const [addRoleError, setAddRoleError] = useState("");

  // ── Edit Role Modal ─────────────────────────────────────────────────────────
  const [showEditModal, setShowEditModal] = useState(false);
  const [editingRole, setEditingRole] = useState<Role | null>(null);
  const [editRoleForm, setEditRoleForm] = useState({ name: "", description: "" });
  const [editRoleError, setEditRoleError] = useState("");

  // ── Pagination & search for roles sidebar ───────────────────────────────────
  const [rolePage, setRolePage] = useState(0);
  const rolePageSize = 20;
  const [roleSearch, setRoleSearch] = useState("");
  const [debouncedRoleSearch, setDebouncedRoleSearch] = useState("");

  useEffect(() => {
    const t = setTimeout(() => { setDebouncedRoleSearch(roleSearch); setRolePage(0); }, 400);
    return () => clearTimeout(t);
  }, [roleSearch]);

  const roleSearchBody: RolePageRequest = {
    page: rolePage,
    size: rolePageSize,
    sortBy: "name",
    ascending: true,
    name: debouncedRoleSearch || undefined,
  };

  const { data: rolesPage, mutate: refreshRoles } = useSWR<PagedResponse<Role>>(
    ["/api/roles/search/page", rolePage, debouncedRoleSearch],
    async () => (await fetchWithCsrf("/api/roles/search/page", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(roleSearchBody),
    })).json()
  );

  const roles = rolesPage?.content ?? [];
  const roleTotalPages = rolesPage?.totalPages ?? 1;
  const roleIsLast = rolesPage?.last ?? true;

  const [permSearch, setPermSearch] = useState("");
  const [debouncedPermSearch, setDebouncedPermSearch] = useState("");
  const [permPage, setPermPage] = useState(0);
  const permPageSize = 20;

  useEffect(() => {
    const t = setTimeout(() => { setDebouncedPermSearch(permSearch); setPermPage(0); }, 300);
    return () => clearTimeout(t);
  }, [permSearch]);

  const permSearchBody: PermissionPageRequest = {
    page: permPage,
    size: permPageSize,
    sortBy: "name",
    ascending: true,
    name: debouncedPermSearch || undefined,
  };

  const { data: permissionsPage } = useSWR<PagedResponse<Permission>>(
    ["/api/permission/search/page", permPage, debouncedPermSearch],
    async () => (await fetchWithCsrf("/api/permission/search/page", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(permSearchBody),
    })).json()
  );

  const allPermissions = permissionsPage?.content ?? [];
  const permTotalPages = permissionsPage?.totalPages ?? 1;
  const permIsLast = permissionsPage?.last ?? true;

  const { data: assignedPermissions, mutate: refreshAssigned } = useSWR(
    selectedRole ? `/api/roles/${selectedRole.roleId}/permissions` : null,
    async (url) => {
      const res = await fetchWithCsrf(url);
      return res.json();
    }
  );

  // ── Add Role handlers ───────────────────────────────────────────────────────
  const handleCreateRole = async () => {
    if (!newRole.name.trim()) { setAddRoleError("Role name is required"); return; }
    if (isSubmitting) return;
    setAddRoleError("");
    setIsSubmitting(true);
    try {
      const res = await fetchWithCsrf("/api/roles", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(newRole),
      });
      if (res.ok) {
        setShowAddModal(false);
        setNewRole({ name: "", description: "" });
        refreshRoles();
      } else {
        setAddRoleError(await getApiError(res, "Failed to create role"));
      }
    } catch (e) {
      console.error("Failed to create role", e);
    } finally {
      setIsSubmitting(false);
    }
  };

  // ── Edit Role handlers ──────────────────────────────────────────────────────
  const openEditModal = (role: Role) => {
    setEditingRole(role);
    setEditRoleForm({ name: role.name, description: role.description });
    setEditRoleError("");
    setShowEditModal(true);
  };

  const handleSaveEditRole = async () => {
    if (!editRoleForm.name.trim() || isSubmitting || !editingRole) return;
    setIsSubmitting(true);
    setEditRoleError("");
    try {
      const res = await fetchWithCsrf(`/api/roles/${editingRole.roleId}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(editRoleForm),
      });
      if (res.ok) {
        if (selectedRole?.roleId === editingRole.roleId) {
          setSelectedRole({ ...selectedRole, name: editRoleForm.name, description: editRoleForm.description });
        }
        setShowEditModal(false);
        setEditingRole(null);
        refreshRoles();
      } else {
        setEditRoleError(await getApiError(res, "Failed to update role"));
      }
    } catch (e) {
      console.error("Failed to update role", e);
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleDeleteRole = async (roleId: number, roleName: string) => {
    if (isSubmitting) return;

    const confirmed = confirm(
      `Are you sure you want to delete the role "${roleName}"?\n\n` +
      `This action cannot be undone and will remove this role from all users currently assigned to it.`
    );

    if (!confirmed) return;
    setIsSubmitting(true);

    try {
      const res = await fetchWithCsrf(`/api/roles/${roleId}`, { method: "DELETE" });
      if (res.ok) {
        if (selectedRole?.roleId === roleId) setSelectedRole(null);
        refreshRoles();
      } else {
        alert("Failed to delete role. It may be in use by the system.");
      }
    } catch (e) {
      console.error("Failed to delete role", e);
      alert("An error occurred while trying to delete the role.");
    } finally {
      setIsSubmitting(false);
    }
  };

  const togglePermission = async (permId: number, isCurrentlyAssigned: boolean) => {
    if (!selectedRole || isSubmitting) return;

    setIsSubmitting(true);
    const url = `/api/roles/${selectedRole.roleId}/permissions/${permId}`;
    const method = isCurrentlyAssigned ? "DELETE" : "POST";

    try {
      const res = await fetchWithCsrf(url, { method });
      if (res.ok) refreshAssigned();
    } catch (e) {
      console.error(e);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className={shared.body}>
      <header>
        <h1>Role Definitions</h1>
      </header>
      <AdminNav />

      {/* ── Add Role Modal ────────────────────────────────────────────────── */}
      {showAddModal && (
        <div style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,0.45)", zIndex: 1000, display: "flex", alignItems: "center", justifyContent: "center" }}>
          <div style={{ background: "var(--white)", borderRadius: 12, padding: "32px", width: "min(480px, 95vw)", boxShadow: "0 20px 40px rgba(0,0,0,0.2)" }}>
            <h2 style={{ marginTop: 0, color: "var(--uk-blue)" }}>Create New Role</h2>
            <div style={{ display: "flex", flexDirection: "column", gap: "12px" }}>
              <div>
                <label style={{ display: "block", marginBottom: 4, fontSize: "0.85rem", color: "var(--gray-text)" }}>Role Name</label>
                <input
                  className={shared.input}
                  placeholder="e.g. MANAGER"
                  value={newRole.name}
                  onChange={e => setNewRole({ ...newRole, name: e.target.value })}
                  disabled={isSubmitting}
                  autoFocus
                />
              </div>
              <div>
                <label style={{ display: "block", marginBottom: 4, fontSize: "0.85rem", color: "var(--gray-text)" }}>Description</label>
                <input
                  className={shared.input}
                  placeholder="Description..."
                  value={newRole.description}
                  onChange={e => setNewRole({ ...newRole, description: e.target.value })}
                  disabled={isSubmitting}
                />
              </div>
            </div>
            {addRoleError && <p style={{ color: "var(--danger)", marginTop: 12, fontSize: "0.9rem" }}>{addRoleError}</p>}
            <div style={{ display: "flex", gap: 12, marginTop: 24, justifyContent: "flex-end" }}>
              <button
                className={`${shared.btn} ${shared.neutralBtn}`}
                onClick={() => { setShowAddModal(false); setAddRoleError(""); }}
                disabled={isSubmitting}
              >
                Cancel
              </button>
              <button
                className={`${shared.btn} ${shared.primaryBtn}`}
                onClick={handleCreateRole}
                disabled={isSubmitting || !newRole.name.trim()}
              >
                {isSubmitting ? "Creating…" : "Add Role"}
              </button>
            </div>
          </div>
        </div>
      )}

      {/* ── Edit Role Modal ───────────────────────────────────────────────── */}
      {showEditModal && editingRole && (
        <div style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,0.45)", zIndex: 1000, display: "flex", alignItems: "center", justifyContent: "center" }}>
          <div style={{ background: "var(--white)", borderRadius: 12, padding: "32px", width: "min(480px, 95vw)", boxShadow: "0 20px 40px rgba(0,0,0,0.2)" }}>
            <h2 style={{ marginTop: 0, color: "var(--uk-blue)" }}>Edit Role</h2>
            <div style={{ display: "flex", flexDirection: "column", gap: "12px" }}>
              <div>
                <label style={{ display: "block", marginBottom: 4, fontSize: "0.85rem", color: "var(--gray-text)" }}>Role Name</label>
                <input
                  className={shared.input}
                  value={editRoleForm.name}
                  onChange={e => { setEditRoleForm({ ...editRoleForm, name: e.target.value }); setEditRoleError(""); }}
                  disabled={isSubmitting}
                  autoFocus
                />
              </div>
              <div>
                <label style={{ display: "block", marginBottom: 4, fontSize: "0.85rem", color: "var(--gray-text)" }}>Description</label>
                <input
                  className={shared.input}
                  value={editRoleForm.description}
                  onChange={e => setEditRoleForm({ ...editRoleForm, description: e.target.value })}
                  disabled={isSubmitting}
                />
              </div>
            </div>
            {editRoleError && <p style={{ color: "var(--danger)", marginTop: 12, fontSize: "0.9rem" }}>{editRoleError}</p>}
            <div style={{ display: "flex", gap: 12, marginTop: 24, justifyContent: "flex-end" }}>
              <button
                className={`${shared.btn} ${shared.neutralBtn}`}
                onClick={() => { setShowEditModal(false); setEditingRole(null); setEditRoleError(""); }}
                disabled={isSubmitting}
              >
                Cancel
              </button>
              <button
                className={`${shared.btn} ${shared.primaryBtn}`}
                onClick={handleSaveEditRole}
                disabled={isSubmitting || !editRoleForm.name.trim()}
              >
                {isSubmitting ? "Saving…" : "Update"}
              </button>
            </div>
          </div>
        </div>
      )}

      <div className={styles.container}>

        {/* Sidebar: Role List */}
        <div className={styles.sidebar}>
          {canCreate && (
            <div className={styles.sidebarHeader}>
              <button
                className={`${shared.btn} ${shared.secondaryBtn}`}
                style={{ width: "100%" }}
                onClick={() => { setNewRole({ name: "", description: "" }); setAddRoleError(""); setShowAddModal(true); }}
              >
                + Add Role
              </button>
            </div>
          )}

          <div>
            <input
              className={shared.input}
              placeholder="Search roles..."
              value={roleSearch}
              onChange={(e) => setRoleSearch(e.target.value)}
              style={{ marginBottom: "8px" }}
            />
            {roles?.map((role: Role) => (
              <div
                key={role.roleId}
                className={`${styles.roleItem} ${selectedRole?.roleId === role.roleId ? styles.roleItemActive : ''}`}
                onClick={() => setSelectedRole(role)}
              >
                <div>
                  <span className={styles.roleName}>{role.name}</span>
                  <span className={styles.roleDesc}>{role.description}</span>
                </div>
                <div style={{ display: "flex", gap: 4, flexShrink: 0 }}>
                  {canUpdate && (
                    <button
                      className={`${shared.btn} ${shared.neutralBtn} ${styles.deleteBtn}`}
                      onClick={(e) => { e.stopPropagation(); openEditModal(role); }}
                      title="Edit Role"
                      disabled={isSubmitting}
                    >
                      Edit
                    </button>
                  )}
                  {canDelete && (
                    <button
                      className={`${shared.btn} ${shared.dangerBtn} ${styles.deleteBtn}`}
                      onClick={(e) => { e.stopPropagation(); handleDeleteRole(role.roleId, role.name); }}
                      title="Delete Role"
                      disabled={isSubmitting}
                    >
                      Delete
                    </button>
                  )}
                </div>
              </div>
            ))}
            <Pagination
              page={rolePage}
              totalPages={roleTotalPages}
              isLast={roleIsLast}
              onPrev={() => setRolePage((p) => Math.max(0, p - 1))}
              onNext={() => setRolePage((p) => p + 1)}
            />
          </div>
        </div>

        {/* Main Content: Permissions */}
        <div className={styles.mainContent}>
          <div className={styles.sectionHeader}>
            {selectedRole ? (
              <h2 className={styles.sectionTitle}>
                Permissions for: <span style={{ fontWeight: 'normal' }}>{selectedRole.name}</span>
              </h2>
            ) : (
              <h2 className={styles.sectionSubtitle}>Select a role</h2>
            )}
          </div>

          {selectedRole ? (
            <>
              <input
                className={shared.input}
                placeholder="Search permissions..."
                value={permSearch}
                onChange={(e) => setPermSearch(e.target.value)}
                style={{ marginBottom: "8px" }}
              />
              <div className={shared.tableWrapper}>
                <table className={shared.table}>
                  <thead>
                    <tr>
                      <th>System Permission</th>
                      <th>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {allPermissions.map((p: Permission) => {
                      const isAssigned = assignedPermissions?.some((ap: AssignedPermission) => ap.permissionId === p.permissionId) ?? false;
                      return (
                        <tr key={p.permissionId}>
                          <td>
                            <div className={styles.permissionName}>{p.name}</div>
                            <div className={styles.permissionDesc}>{p.description}</div>
                          </td>
                          <td className={styles.actionCell}>
                            {canAssignPermission && (
                              <button
                                className={`${shared.btn} ${isAssigned ? shared.dangerBtn : shared.secondaryBtn}`}
                                onClick={() => togglePermission(p.permissionId, isAssigned)}
                                disabled={isSubmitting}
                              >
                                {isAssigned ? "Revoke" : "Assign"}
                              </button>
                            )}
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
              <Pagination
                page={permPage}
                totalPages={permTotalPages}
                isLast={permIsLast}
                onPrev={() => setPermPage((p) => Math.max(0, p - 1))}
                onNext={() => setPermPage((p) => p + 1)}
              />
            </>
          ) : (
            <div className={styles.emptyState}>
              Select a role from the sidebar to configure its permissions.
            </div>
          )}
        </div>

      </div>
    </div>
  );
}
