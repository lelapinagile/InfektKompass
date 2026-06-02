"use client";

import { useState } from "react";
import useSWR from "swr";
import { useFetchWithCsrf, getApiError } from "@/app/api/fetchWithCsrf";
import { useUser } from "@/app/_context/UserContext";
import AdminNav from "@/app/_components/AdminNav";
import Pagination from "@/app/_components/Pagination";
import { PagedResponse, UserPageRequest } from "@/app/_types/pagination";
import shared from "@/styles/admin.shared.module.css";
import styles from "@/styles/admin.users.module.css";

interface User {
  userId: number;
  firstname: string;
  lastname: string;
  email: string;
  isEnabled: boolean;
  isVerified?: boolean;
  emailVerified?: boolean;
  completedSignup: boolean;
  createdAt: string | null;
  lastActive: string | null;
}

export default function UserManagement() {
  const { hasPermission } = useUser();
  const canCreate = hasPermission("USER_CREATE");
  const canEdit = hasPermission("USER_UPDATE_INFO") || hasPermission("USER_UPDATE_EMAIL") || hasPermission("USER_ENABLE");
  const canDelete = hasPermission("USER_DELETE");
  const canResetPw = hasPermission("USER_RESET_PASS");

  const [page, setPage] = useState(0);
  const [filters, setFilters] = useState({ firstname: "", lastname: "", email: "" });
  const [useOrLogic, setUseOrLogic] = useState(false);
  const [isSubmitting, setIsSubmitting] = useState(false);

  const [editingId, setEditingId] = useState<number | null>(null);
  const [editForm, setEditForm] = useState({
    firstname: "",
    lastname: "",
    email: "",
    isEnabled: true
  });

  // ── Add User ─────────────────────────────────────────────────────────────────
  const [showAddModal, setShowAddModal] = useState(false);
  const [addForm, setAddForm] = useState({ firstname: "", lastname: "", email: "" });
  const [addError, setAddError] = useState("");

  // ── Copy Link Modal ───────────────────────────────────────────────────────────
  const [inviteLink, setInviteLink] = useState<string | null>(null);
  const [linkCopied, setLinkCopied] = useState(false);

  // ── Reinvite ──────────────────────────────────────────────────────────────────
  const [reinviteTarget, setReinviteTarget] = useState<{ userId: number; email: string; firstname: string; lastname: string } | null>(null);
  const [reinviteError, setReinviteError] = useState("");
  const [reinviteSuccess, setReinviteSuccess] = useState("");

  // ── Reset Password ────────────────────────────────────────────────────────────
  const [resetTarget, setResetTarget] = useState<{ userId: number; email: string } | null>(null);
  const [resetMessage, setResetMessage] = useState("");

  const pageSize = 10;
  const fetchWithCsrf = useFetchWithCsrf();

  const searchBody: UserPageRequest = {
    page,
    size: pageSize,
    sortBy: "userId",
    ascending: true,
    useOrLogic: useOrLogic || undefined,
    firstname: filters.firstname || undefined,
    lastname: filters.lastname || undefined,
    email: filters.email || undefined,
  };

  const { data: pagedUsers, mutate: refreshData } = useSWR<PagedResponse<User>>(
    ["/api/users/search/page", page, filters, useOrLogic],
    async () => (await fetchWithCsrf("/api/users/search/page", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(searchBody),
    })).json()
  );

  const users = pagedUsers?.content ?? [];
  const totalPages = pagedUsers?.totalPages ?? 1;
  const isLastPage = pagedUsers?.last ?? true;

  const formatDate = (iso: string | null) =>
    iso ? new Date(iso).toLocaleString() : "—";

  const startEditing = (user: User) => {
    setEditingId(user.userId);
    setEditForm({
      firstname: user.firstname,
      lastname: user.lastname,
      email: user.email,
      isEnabled: user.isEnabled
    });
  };

  const cancelEdit = () => {
    setEditingId(null);
  };

  const saveUserEdit = async (userId: number, originalUser: User) => {
    if (isSubmitting) return;
    setIsSubmitting(true);
    try {
      const calls: Promise<Response>[] = [];

      if (editForm.firstname !== originalUser.firstname || editForm.lastname !== originalUser.lastname) {
        calls.push(fetchWithCsrf(`/api/users/${userId}/info`, {
          method: "PUT",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ firstname: editForm.firstname, lastname: editForm.lastname }),
        }));
      }

      if (editForm.email !== originalUser.email) {
        calls.push(fetchWithCsrf(`/api/users/${userId}/email`, {
          method: "PUT",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ email: editForm.email }),
        }));
      }

      if (editForm.isEnabled !== originalUser.isEnabled) {
        calls.push(fetchWithCsrf(`/api/users/${userId}/status`, {
          method: "PUT",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ isEnabled: editForm.isEnabled }),
        }));
      }

      if (calls.length === 0) {
        setEditingId(null);
        return;
      }

      const results = await Promise.all(calls);
      const failed = results.find(r => !r.ok);
      if (failed) {
        alert(await getApiError(failed, "Failed to save changes"));
      } else {
        setEditingId(null);
        refreshData();
      }
    } catch (err) {
      console.error(err);
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleDelete = async (userId: number) => {
    if (isSubmitting) return;
    if (!confirm(`Delete user #${userId}?`)) return;

    setIsSubmitting(true);
    try {
      const res = await fetchWithCsrf(`/api/users/${userId}`, { method: "DELETE" });
      if (res.ok) refreshData();
    } finally {
      setIsSubmitting(false);
    }
  };

  // ── Add User handlers ─────────────────────────────────────────────────────────
  const validateAddForm = (): string | null => {
    if (!addForm.firstname.trim() || !addForm.lastname.trim() || !addForm.email.trim()) {
      return "All fields are required.";
    }
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!emailRegex.test(addForm.email)) {
      return "Please enter a valid email address.";
    }
    return null;
  };

  const handleAddUserByEmail = async () => {
    const validationError = validateAddForm();
    if (validationError) { setAddError(validationError); return; }
    setAddError("");
    setIsSubmitting(true);
    try {
      const res = await fetchWithCsrf("/api/auth/users/email", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(addForm),
      });
      if (res.status === 409) { setAddError("This email address is already in use."); return; }
      if (!res.ok) { setAddError(await getApiError(res, "Failed to create user.")); return; }
      setShowAddModal(false);
      setAddForm({ firstname: "", lastname: "", email: "" });
      refreshData();
    } catch {
      setAddError("An unexpected error occurred.");
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleAddUserGetLink = async () => {
    const validationError = validateAddForm();
    if (validationError) { setAddError(validationError); return; }
    setAddError("");
    setIsSubmitting(true);
    try {
      const res = await fetchWithCsrf("/api/auth/users/invite-link", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(addForm),
      });
      if (res.status === 409) { setAddError("This email address is already in use."); return; }
      if (!res.ok) { setAddError(await getApiError(res, "Failed to create user.")); return; }
      const data = await res.json();
      setShowAddModal(false);
      setAddForm({ firstname: "", lastname: "", email: "" });
      setInviteLink(data.magicLink);
      setLinkCopied(false);
      refreshData();
    } catch {
      setAddError("An unexpected error occurred.");
    } finally {
      setIsSubmitting(false);
    }
  };

  const copyInviteLink = async () => {
    if (!inviteLink) return;
    if (navigator.clipboard) {
      await navigator.clipboard.writeText(inviteLink);
    } else {
      const el = document.createElement("textarea");
      el.value = inviteLink;
      el.style.position = "fixed";
      el.style.opacity = "0";
      document.body.appendChild(el);
      el.select();
      document.execCommand("copy");
      document.body.removeChild(el);
    }
    setLinkCopied(true);
  };

  // ── Reinvite handlers ─────────────────────────────────────────────────────────
  const handleReinviteByEmail = async () => {
    if (!reinviteTarget) return;
    setReinviteError("");
    setIsSubmitting(true);
    try {
      const res = await fetchWithCsrf(`/api/auth/users/${reinviteTarget.userId}/reinvite/email`, { method: "POST" });
      if (!res.ok) { setReinviteError(await getApiError(res, "Failed to resend invitation.")); return; }
      setReinviteSuccess(`Invitation sent to ${reinviteTarget.email}.`);
      setTimeout(() => { setReinviteTarget(null); setReinviteSuccess(""); }, 2500);
    } catch {
      setReinviteError("An unexpected error occurred.");
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleReinviteGetLink = async () => {
    if (!reinviteTarget) return;
    setReinviteError("");
    setIsSubmitting(true);
    try {
      const res = await fetchWithCsrf(`/api/auth/users/${reinviteTarget.userId}/reinvite/link`, { method: "POST" });
      if (!res.ok) { setReinviteError(await getApiError(res, "Failed to generate invitation link.")); return; }
      const data = await res.json();
      setReinviteTarget(null);
      setInviteLink(data.magicLink);
      setLinkCopied(false);
    } catch {
      setReinviteError("An unexpected error occurred.");
    } finally {
      setIsSubmitting(false);
    }
  };

  // ── Reset Password handler ───────────────────────────────────────────────────
  const handleResetPasswordByEmail = async () => {
    if (!resetTarget) return;
    setResetMessage("");
    setIsSubmitting(true);
    try {
      const res = await fetchWithCsrf(`/api/auth/users/${resetTarget.userId}/reset-password/email`, { method: "POST" });
      if (!res.ok) { setResetMessage(await getApiError(res, "Failed to send reset link. Please try again.")); return; }
      setResetMessage(`Reset link sent to ${resetTarget.email}.`);
      setTimeout(() => { setResetTarget(null); setResetMessage(""); }, 2500);
    } catch {
      setResetMessage("An unexpected error occurred.");
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleResetPasswordGetLink = async () => {
    if (!resetTarget) return;
    setResetMessage("");
    setIsSubmitting(true);
    try {
      const res = await fetchWithCsrf(`/api/auth/users/${resetTarget.userId}/reset-password/link`, { method: "POST" });
      if (!res.ok) { setResetMessage(await getApiError(res, "Failed to generate reset link.")); return; }
      const data = await res.json();
      setResetTarget(null);
      setInviteLink(data.magicLink);
      setLinkCopied(false);
    } catch {
      setResetMessage("An unexpected error occurred.");
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className={shared.body}>
      <header style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "8px" }}>
        <h1>User Management</h1>
        {canCreate && (
          <button
            className={`${shared.btn} ${shared.secondaryBtn}`}
            onClick={() => { setShowAddModal(true); setAddError(""); setAddForm({ firstname: "", lastname: "", email: "" }); }}
          >
            + Add User
          </button>
        )}
      </header>
      <AdminNav />

      {/* ── Add User Modal ──────────────────────────────────────────────────── */}
      {showAddModal && (
        <div style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,0.45)", zIndex: 1000, display: "flex", alignItems: "center", justifyContent: "center" }}>
          <div style={{ background: "var(--white)", borderRadius: 12, padding: "32px", width: "min(480px, 95vw)", boxShadow: "0 20px 40px rgba(0,0,0,0.2)" }}>
            <h2 style={{ marginTop: 0, color: "var(--uk-blue)" }}>Add New User</h2>
            <div style={{ display: "flex", flexDirection: "column", gap: "12px" }}>
              <div>
                <label style={{ display: "block", marginBottom: 4, fontSize: "0.85rem", color: "var(--gray-text)" }}>First Name</label>
                <input className={shared.input} value={addForm.firstname} onChange={e => setAddForm({ ...addForm, firstname: e.target.value })} disabled={isSubmitting} />
              </div>
              <div>
                <label style={{ display: "block", marginBottom: 4, fontSize: "0.85rem", color: "var(--gray-text)" }}>Last Name</label>
                <input className={shared.input} value={addForm.lastname} onChange={e => setAddForm({ ...addForm, lastname: e.target.value })} disabled={isSubmitting} />
              </div>
              <div>
                <label style={{ display: "block", marginBottom: 4, fontSize: "0.85rem", color: "var(--gray-text)" }}>Email</label>
                <input className={shared.input} type="email" value={addForm.email} onChange={e => setAddForm({ ...addForm, email: e.target.value })} disabled={isSubmitting} />
              </div>
            </div>
            {addError && <p style={{ color: "var(--danger)", marginTop: 12, fontSize: "0.9rem" }}>{addError}</p>}
            <div style={{ display: "flex", gap: 12, marginTop: 24, justifyContent: "flex-end" }}>
              <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={() => setShowAddModal(false)} disabled={isSubmitting}>Cancel</button>
              <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={handleAddUserGetLink} disabled={isSubmitting}>{isSubmitting ? "Creating…" : "Copy Link"}</button>
              <button className={`${shared.btn} ${shared.primaryBtn}`} onClick={handleAddUserByEmail} disabled={isSubmitting}>{isSubmitting ? "Creating…" : "Send Email"}</button>
            </div>
          </div>
        </div>
      )}

      {/* ── Invite Link Modal ───────────────────────────────────────────────── */}
      {inviteLink && (
        <div style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,0.45)", zIndex: 1000, display: "flex", alignItems: "center", justifyContent: "center" }}>
          <div style={{ background: "var(--white)", borderRadius: 12, padding: "32px", width: "min(560px, 95vw)", boxShadow: "0 20px 40px rgba(0,0,0,0.2)" }}>
            <h2 style={{ marginTop: 0, color: "var(--uk-blue)" }}>Invitation Link</h2>
            <p style={{ color: "var(--gray-text)", fontSize: "0.9rem", marginBottom: 16 }}>
              Copy this link and share it with the user. It expires in 24 hours.
            </p>
            <div style={{ display: "flex", gap: 8, alignItems: "center" }}>
              <input
                className={shared.input}
                readOnly
                value={inviteLink}
                style={{ flex: 1, fontSize: "0.8rem", fontFamily: "monospace" }}
                onFocus={e => e.target.select()}
              />
              <button className={`${shared.btn} ${shared.secondaryBtn}`} onClick={copyInviteLink} style={{ whiteSpace: "nowrap" }}>
                {linkCopied ? "Copied!" : "Copy"}
              </button>
            </div>
            <div style={{ display: "flex", justifyContent: "flex-end", marginTop: 24 }}>
              <button className={`${shared.btn} ${shared.primaryBtn}`} onClick={() => { setInviteLink(null); setLinkCopied(false); }}>Done</button>
            </div>
          </div>
        </div>
      )}

      {/* ── Reinvite Modal ──────────────────────────────────────────────────── */}
      {reinviteTarget && (
        <div style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,0.45)", zIndex: 1000, display: "flex", alignItems: "center", justifyContent: "center" }}>
          <div style={{ background: "var(--white)", borderRadius: 12, padding: "32px", width: "min(440px, 95vw)", boxShadow: "0 20px 40px rgba(0,0,0,0.2)" }}>
            <h2 style={{ marginTop: 0, color: "var(--uk-blue)" }}>Resend Invitation</h2>
            <p style={{ color: "var(--gray-text)" }}>
              Generate a new invitation link for <strong>{reinviteTarget.email}</strong>.
            </p>
            {reinviteError && <p style={{ color: "var(--danger)", fontSize: "0.9rem" }}>{reinviteError}</p>}
            {reinviteSuccess && <p style={{ color: "var(--salk-green)", fontWeight: 600, fontSize: "0.9rem" }}>✓ {reinviteSuccess}</p>}
            <div style={{ display: "flex", gap: 12, marginTop: 24, justifyContent: "flex-end" }}>
              <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={() => { setReinviteTarget(null); setReinviteError(""); setReinviteSuccess(""); }} disabled={isSubmitting}>Cancel</button>
              <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={handleReinviteGetLink} disabled={isSubmitting}>{isSubmitting ? "Generating…" : "Copy Link"}</button>
              <button className={`${shared.btn} ${shared.primaryBtn}`} onClick={handleReinviteByEmail} disabled={isSubmitting}>{isSubmitting ? "Sending…" : "Send Email"}</button>
            </div>
          </div>
        </div>
      )}

      {/* ── Reset Password Confirmation ─────────────────────────────────────── */}
      {resetTarget && (
        <div style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,0.45)", zIndex: 1000, display: "flex", alignItems: "center", justifyContent: "center" }}>
          <div style={{ background: "var(--white)", borderRadius: 12, padding: "32px", width: "min(420px, 95vw)", boxShadow: "0 20px 40px rgba(0,0,0,0.2)" }}>
            <h2 style={{ marginTop: 0, color: "var(--uk-blue)" }}>Reset Password</h2>
            <p style={{ color: "var(--gray-text)" }}>
              Send a password reset link to <strong>{resetTarget.email}</strong>.
            </p>
            {resetMessage && (
              <p style={{ color: resetMessage.startsWith("Reset link") ? "var(--salk-green)" : "var(--danger)", fontWeight: 600 }}>
                {resetMessage.startsWith("Reset link") ? "✓ " : ""}{resetMessage}
              </p>
            )}
            <div style={{ display: "flex", gap: 12, marginTop: 24, justifyContent: "flex-end" }}>
              <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={() => { setResetTarget(null); setResetMessage(""); }} disabled={isSubmitting}>Cancel</button>
              <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={handleResetPasswordGetLink} disabled={isSubmitting}>{isSubmitting ? "Generating…" : "Copy Link"}</button>
              <button className={`${shared.btn} ${shared.primaryBtn}`} onClick={handleResetPasswordByEmail} disabled={isSubmitting}>{isSubmitting ? "Sending…" : "Send Email"}</button>
            </div>
          </div>
        </div>
      )}

      <div>
        <div className={styles.filterContainer}>
          <div className={styles.filterGroup}>
            <label className={styles.label}>First Name</label>
            <input
              className={shared.input}
              type="text"
              value={filters.firstname}
              onChange={(e) => { setFilters({ ...filters, firstname: e.target.value }); setPage(0); }}
              disabled={isSubmitting}
            />
          </div>
          <div className={styles.filterGroup}>
            <label className={styles.label}>Last Name</label>
            <input
              className={shared.input}
              type="text"
              value={filters.lastname}
              onChange={(e) => { setFilters({ ...filters, lastname: e.target.value }); setPage(0); }}
              disabled={isSubmitting}
            />
          </div>
          <div className={styles.filterGroup}>
            <label className={styles.label}>Email</label>
            <input
              className={shared.input}
              type="text"
              value={filters.email}
              onChange={(e) => { setFilters({ ...filters, email: e.target.value }); setPage(0); }}
              disabled={isSubmitting}
            />
          </div>
          <div className={styles.filterGroup}>
            <label className={styles.label}>Logic</label>
            <div style={{ display: "flex" }}>
              <button
                className={shared.btn}
                style={{ background: !useOrLogic ? "var(--uk-blue)" : "var(--white)", color: !useOrLogic ? "var(--white)" : "var(--uk-blue)", border: "1px solid var(--uk-blue)", borderRadius: "6px 0 0 6px", padding: "10px 14px" }}
                onClick={() => { setUseOrLogic(false); setPage(0); }}
                title="AND – all filters must match"
                disabled={isSubmitting}
              >AND</button>
              <button
                className={shared.btn}
                style={{ background: useOrLogic ? "var(--uk-blue)" : "var(--white)", color: useOrLogic ? "var(--white)" : "var(--uk-blue)", border: "1px solid var(--uk-blue)", borderLeft: "none", borderRadius: "0 6px 6px 0", padding: "10px 14px" }}
                onClick={() => { setUseOrLogic(true); setPage(0); }}
                title="OR – any filter can match"
                disabled={isSubmitting}
              >OR</button>
            </div>
          </div>
        </div>

        <div className={shared.card}>
          <div className={shared.tableWrapper}>
            <table className={shared.table}>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>First Name</th>
                  <th>Last Name</th>
                  <th>Email</th>
                  <th>Status</th>
                  <th>Completed Signup</th>
                  <th>Created At</th>
                  <th>Last Active</th>
                  <th style={{textAlign: "right"}}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {users?.map((user: User) => {
                  const isBeingEdited = editingId === user.userId;
                  const displayStatus = isBeingEdited ? editForm.isEnabled : user.isEnabled;

                  return (
                    <tr key={user.userId}>
                      <td>{user.userId}</td>
                      {isBeingEdited ? (
                        <>
                          <td><input className={shared.input} value={editForm.firstname} onChange={e => setEditForm({...editForm, firstname: e.target.value})} disabled={isSubmitting} /></td>
                          <td><input className={shared.input} value={editForm.lastname} onChange={e => setEditForm({...editForm, lastname: e.target.value})} disabled={isSubmitting} /></td>
                          <td><input className={shared.input} value={editForm.email} onChange={e => setEditForm({...editForm, email: e.target.value})} disabled={isSubmitting} /></td>
                        </>
                      ) : (
                        <>
                          <td>{user.firstname}</td>
                          <td>{user.lastname}</td>
                          <td>{user.email}</td>
                        </>
                      )}

                      <td>
                        <button
                          className={`${styles.statusBtn} ${displayStatus ? styles.statusActive : styles.statusDisabled}`}
                          onClick={() => isBeingEdited && setEditForm({...editForm, isEnabled: !editForm.isEnabled})}
                          disabled={!isBeingEdited || isSubmitting}
                          title={isBeingEdited ? "Click to toggle status" : ""}
                        >
                          {displayStatus ? "Active" : "Disabled"}
                        </button>
                      </td>

                      <td>
                        <span className={`${styles.statusBtn} ${user.completedSignup ? styles.statusActive : styles.statusDisabled}`}>
                          {user.completedSignup ? "Yes" : "No"}
                        </span>
                      </td>
                      <td>{formatDate(user.createdAt)}</td>
                      <td>{formatDate(user.lastActive)}</td>

                      <td className={styles.actionCell}>
                        <div style={{ display: 'flex', gap: '8px', flexWrap: 'wrap' }}>
                          {canEdit && (isBeingEdited ? (
                            <>
                              <button className={`${shared.btn} ${shared.primaryBtn}`} onClick={() => saveUserEdit(user.userId, user)} disabled={isSubmitting}>Save</button>
                              <button className={`${shared.btn} ${shared.neutralBtn}`} onClick={cancelEdit} disabled={isSubmitting}>Cancel</button>
                            </>
                          ) : (
                            <button className={`${shared.btn} ${shared.secondaryBtn}`} onClick={() => startEditing(user)} disabled={isSubmitting}>Edit</button>
                          ))}
                          {canResetPw && !user.completedSignup && (
                            <button
                              className={`${shared.btn} ${shared.neutralBtn}`}
                              onClick={() => { setReinviteTarget({ userId: user.userId, email: user.email, firstname: user.firstname, lastname: user.lastname }); setReinviteError(""); setReinviteSuccess(""); }}
                              disabled={isSubmitting}
                              title="Resend invitation link"
                            >
                              Reinvite
                            </button>
                          )}
                          {canResetPw && user.completedSignup && (
                            <button
                              className={`${shared.btn} ${shared.neutralBtn}`}
                              onClick={() => { setResetTarget({ userId: user.userId, email: user.email }); setResetMessage(""); }}
                              disabled={isSubmitting}
                              title="Send password reset link"
                            >
                              Reset PW
                            </button>
                          )}
                          {canDelete && (
                            <button className={`${shared.btn} ${shared.dangerBtn}`} onClick={() => handleDelete(user.userId)} disabled={isSubmitting}>Delete</button>
                          )}
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>

        <div className={styles.paginationContainer}>
          <Pagination
            page={page}
            totalPages={totalPages}
            totalElements={pagedUsers?.totalElements}
            isLast={isLastPage}
            onPrev={() => setPage((p) => Math.max(0, p - 1))}
            onNext={() => setPage((p) => p + 1)}
          />
        </div>
      </div>
    </div>
  );
}
