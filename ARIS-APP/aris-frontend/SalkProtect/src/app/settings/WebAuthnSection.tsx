"use client";

import { useState } from "react";
import shared from "@/styles/admin.shared.module.css";
import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";
import WebAuthnSetup from "@/app/auth/mfa/setup/WebAuthnSetup";

interface Credential {
  id: number;
  credentialId: string;
  signCount: number;
  deviceName: string;
  createdAt: string;
}

interface Props {
  credentials: Credential[] | undefined;
  onRefresh: () => void;
}

export default function WebAuthnSection({ credentials, onRefresh }: Props) {
  const [showAdd, setShowAdd] = useState(false);
  const [deletingId, setDeletingId] = useState<number | null>(null);
  const [message, setMessage] = useState("");
  const fetchWithCsrf = useFetchWithCsrf();

  const handleDelete = async (id: number, name: string) => {
    if (!confirm(`Remove "${name}"?`)) return;
    setDeletingId(id);
    setMessage("");
    try {
      const res = await fetchWithCsrf(`/api/auth/mfa/webauthn/credentials/${id}`, { method: "DELETE" });
      if (res.ok) {
        setMessage(`"${name}" removed.`);
        onRefresh();
      } else {
        setMessage("Failed to remove credential.");
      }
    } catch {
      setMessage("An error occurred.");
    } finally {
      setDeletingId(null);
    }
  };

  const formatDate = (iso: string) => new Date(iso).toLocaleDateString();

  return (
    <section className={shared.card} style={{ padding: "28px 32px" }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: "16px" }}>
        <h2 style={{ margin: 0, color: "var(--uk-blue)", fontSize: "1.2rem" }}>
          Security Keys / Passkeys
        </h2>
        <button
          className={`${shared.btn} ${shared.secondaryBtn}`}
          onClick={() => { setShowAdd(!showAdd); setMessage(""); }}
        >
          {showAdd ? "Cancel" : "+ Add Key"}
        </button>
      </div>

      {showAdd && (
        <div style={{ borderBottom: "1px solid var(--border-color)", paddingBottom: "20px", marginBottom: "20px" }}>
          <WebAuthnSetup
            onSuccess={() => {
              setShowAdd(false);
              setMessage("Security key registered!");
              onRefresh();
            }}
          />
        </div>
      )}

      {credentials === undefined ? (
        <p style={{ color: "var(--gray-text)" }}>Loading…</p>
      ) : credentials.length === 0 ? (
        <p style={{ color: "var(--gray-text)" }}>No security keys registered yet.</p>
      ) : (
        <div className={shared.tableWrapper}>
          <table className={shared.table}>
            <thead>
              <tr>
                <th>Device Name</th>
                <th>Registered</th>
                <th>Sign Count</th>
                <th style={{ textAlign: "right" }}>Actions</th>
              </tr>
            </thead>
            <tbody>
              {credentials.map((cred) => (
                <tr key={cred.id}>
                  <td>{cred.deviceName}</td>
                  <td>{formatDate(cred.createdAt)}</td>
                  <td>{cred.signCount}</td>
                  <td style={{ textAlign: "right" }}>
                    <button
                      className={`${shared.btn} ${shared.dangerBtn}`}
                      onClick={() => handleDelete(cred.id, cred.deviceName)}
                      disabled={deletingId === cred.id}
                    >
                      {deletingId === cred.id ? "Removing…" : "Remove"}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {message && (
        <p style={{ marginTop: "12px", color: message.includes("Failed") || message.includes("error") ? "var(--danger)" : "var(--salk-green)", fontWeight: 600 }}>
          {message}
        </p>
      )}
    </section>
  );
}
