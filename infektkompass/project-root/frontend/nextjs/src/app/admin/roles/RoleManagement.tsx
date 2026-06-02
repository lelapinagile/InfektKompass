"use client";

import { useState, useEffect } from "react";
import useSWR from "swr";
import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";
import { useUser } from "@/app/_context/UserContext";
import AdminNav from "@/app/_components/AdminNav";
import Pagination from "@/app/_components/Pagination";
import { PagedResponse, UserPageRequest } from "@/app/_types/pagination";
import shared from "@/styles/admin.shared.module.css";
import styles from "@/styles/admin.roles.module.css";

interface UserSummary { userId: number; firstname: string; lastname: string; email: string; }
interface Role { roleId: number; name: string; description: string; }
interface UserRole { role?: Role; roleId?: number; name?: string; }

export default function RoleManagement() {
  const fetchWithCsrf = useFetchWithCsrf();
  const { hasPermission } = useUser();
  const canAssignRole = hasPermission("USER_ASSIGN_ROLE");

  const [selectedUser, setSelectedUser] = useState<UserSummary | null>(null);
  const [searchQuery, setSearchQuery] = useState("");
  const [debouncedSearch, setDebouncedSearch] = useState("");
  const [userPage, setUserPage] = useState(0);
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    const t = setTimeout(() => { setDebouncedSearch(searchQuery); setUserPage(0); }, 300);
    return () => clearTimeout(t);
  }, [searchQuery]);

  const userSearchBody: UserPageRequest = {
    page: userPage,
    size: 15,
    sortBy: "userId",
    ascending: true,
    firstname: !debouncedSearch.includes("@") ? debouncedSearch || undefined : undefined,
    email: debouncedSearch.includes("@") ? debouncedSearch || undefined : undefined,
  };

  const { data: pagedUsers } = useSWR<PagedResponse<UserSummary>>(
    ["/api/users/search/page", userPage, debouncedSearch],
    async () => (await fetchWithCsrf("/api/users/search/page", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(userSearchBody),
    })).json()
  );

  const userList = pagedUsers?.content ?? [];
  const userTotalPages = pagedUsers?.totalPages ?? 1;
  const userIsLast = pagedUsers?.last ?? true;

  const { data: allRoles } = useSWR("/api/roles", async (url) => {
    const res = await fetchWithCsrf(url);
    return res.json();
  });

  const { data: userRoles, mutate: refreshUserRoles } = useSWR(
    selectedUser ? `/api/users/${selectedUser.userId}/roles` : null,
    async (url) => {
      const res = await fetchWithCsrf(url);
      return res.json();
    }
  );

  const assignRole = async (roleId: number) => {
    if (!selectedUser || isSubmitting) return;
    setIsSubmitting(true);
    try {
      const res = await fetchWithCsrf(
        `/api/users/${selectedUser.userId}/roles/${roleId}`,
        { method: "POST" }
      );
      if (res.ok) refreshUserRoles();
    } catch (e) {
      alert("Failed to assign role");
    } finally {
      setIsSubmitting(false);
    }
  };

  const removeRole = async (roleId: number) => {
    if (!selectedUser || isSubmitting) return;
    if (!confirm("Remove this role from user?")) return;
    
    setIsSubmitting(true);
    try {
      const res = await fetchWithCsrf(
        `/api/users/${selectedUser.userId}/roles/${roleId}`,
        { method: "DELETE" }
      );
      if (res.ok) refreshUserRoles();
    } catch (e) {
      console.error(e);
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className={shared.body}>
      <header>
        <h1>User Roles & Permissions</h1>
      </header>
      <AdminNav />

      <div className={styles.container}>
        
        {/* Sidebar: User Search */}
        <div className={styles.sidebar}>
          <div className={styles.sidebarHeader}>
             <input 
                className={shared.input}
                placeholder="Search user..." 
                value={searchQuery}
                onChange={e => setSearchQuery(e.target.value)}
                disabled={isSubmitting}
             />
          </div>
          
          <div>
            {userList.map((user: UserSummary) => (
              <div
                key={user.userId}
                className={`${styles.roleItem} ${selectedUser?.userId === user.userId ? styles.roleItemActive : ''}`}
                onClick={() => !isSubmitting && setSelectedUser(user)}
              >
                <div>
                  <div className={styles.roleName}>{user.firstname} {user.lastname}</div>
                  <div className={styles.roleDesc}>{user.email}</div>
                </div>
              </div>
            ))}
            {userList.length === 0 && (
                <div className={styles.emptyState} style={{ height: '100px' }}>No users found</div>
            )}
            <Pagination
              page={userPage}
              totalPages={userTotalPages}
              isLast={userIsLast}
              onPrev={() => setUserPage((p) => Math.max(0, p - 1))}
              onNext={() => setUserPage((p) => p + 1)}
            />
          </div>
        </div>

        {/* Main Content: Role Assignment */}
        <div className={styles.mainContent}>
          <div className={styles.sectionHeader}>
             {selectedUser
               ? <h2 className={styles.sectionTitle}>Roles for <span style={{ fontWeight: 'normal' }}>{selectedUser.firstname} {selectedUser.lastname}</span></h2>
               : <h2 className={styles.sectionSubtitle}>Select a user to manage roles</h2>}
          </div>

          {selectedUser ? (
            <>
              <div className={styles.roleBadgeContainer}>
                {userRoles?.map((ur: UserRole) => {
                   const rId = ur.role?.roleId ?? ur.roleId;
                   const matched = allRoles?.find((r: Role) => r.roleId === rId);
                   const roleName = matched?.name ?? ur.role?.name ?? ur.name ?? `Role ${rId ?? "?"}`;
                   
                   return (
                      <span key={rId} className={styles.roleBadge}>
                        {roleName}
                        {canAssignRole && (
                          <button
                            onClick={() => { if (rId !== undefined) removeRole(rId); }}
                            title="Remove Role"
                            disabled={isSubmitting}
                            className={styles.roleBadgeRemove}
                          >
                            &times;
                          </button>
                        )}
                      </span>
                   )
                })}
                {(!userRoles || userRoles.length === 0) && <span style={{ color: '#666' }}>No roles currently assigned.</span>}
              </div>

              {canAssignRole && (
                <>
                  <h4 className={styles.assignHeader}>Assign New Role</h4>
                  <div className={shared.tableWrapper}>
                    <table className={shared.table}>
                      <tbody>
                        {allRoles?.map((role: Role) => {
                          const hasRole = userRoles?.some((ur: UserRole) => {
                              const existingId = ur.role ? ur.role.roleId : ur.roleId;
                              return existingId === role.roleId;
                          });
                          if (hasRole) return null;

                          return (
                            <tr key={role.roleId}>
                              <td>
                                <div className={styles.permissionName}>{role.name}</div>
                                <div className={styles.permissionDesc}>{role.description}</div>
                              </td>
                              <td className={styles.actionCell}>
                                <button
                                  className={`${shared.btn} ${shared.secondaryBtn}`}
                                  onClick={() => assignRole(role.roleId)}
                                  disabled={isSubmitting}
                                >
                                  Assign
                                </button>
                              </td>
                            </tr>
                          )
                        })}
                      </tbody>
                    </table>
                  </div>
                </>
              )}
            </>
          ) : (
             <div className={styles.emptyState}>
                Select a user from the left list to view and edit their roles.
             </div>
          )}
        </div>
      </div>
    </div>
  );
}