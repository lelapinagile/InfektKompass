"use client";

import { useState } from "react";
import useSWR from "swr";
import shared from "@/styles/admin.shared.module.css";
import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";
import TotpSetup from "@/app/auth/mfa/setup/TotpSetup";

export default function TotpSection() {
  const fetchWithCsrf = useFetchWithCsrf();

  const { data: statusData, isLoading: statusLoading } = useSWR<{ totpEnabled: boolean }>(
    "/api/auth/mfa/totp/status",
    (url: string) => fetchWithCsrf(url).then((r) => r.json())
  );

  const [totpEnabled, setTotpEnabled] = useState<boolean | null>(null);
  const enabled = totpEnabled ?? statusData?.totpEnabled ?? null;

  const [showSetup, setShowSetup] = useState(false);
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");

  const handleDisable = async () => {
    if (!confirm("Disable authenticator app (TOTP)?")) return;
    setLoading(true);
    setMessage("");
    try {
      const res = await fetchWithCsrf("/api/auth/mfa/totp", { method: "DELETE" });
      if (res.ok) {
        setTotpEnabled(false);
        setMessage("Authenticator app disabled.");
      } else {
        setMessage("Failed to disable TOTP. Please try again.");
      }
    } catch {
      setMessage("An error occurred.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <section className={shared.card} style={{ padding: "28px 32px" }}>
      <h2 style={{ marginTop: 0, marginBottom: "16px", color: "var(--uk-blue)", fontSize: "1.2rem" }}>
        Authenticator App (TOTP)
      </h2>

      {statusLoading && enabled === null ? (
        <p style={{ color: "var(--gray-text)", marginBottom: "16px" }}>Loading…</p>
      ) : enabled ? (
        <div style={{ display: "flex", alignItems: "center", gap: "16px", marginBottom: "16px" }}>
          <StatusBadge active />
          <button className={`${shared.btn} ${shared.dangerBtn}`} onClick={handleDisable} disabled={loading}>
            {loading ? "Disabling…" : "Disable"}
          </button>
        </div>
      ) : (
        <div style={{ display: "flex", alignItems: "center", gap: "16px", marginBottom: "16px" }}>
          <StatusBadge active={false} />
          <button
            className={`${shared.btn} ${shared.secondaryBtn}`}
            onClick={() => { setShowSetup(true); setMessage(""); }}
            disabled={loading}
          >
            Enable
          </button>
        </div>
      )}

      {showSetup && (
        <div style={{ borderTop: "1px solid var(--border-color)", paddingTop: "20px" }}>
          <TotpSetup
            onSuccess={() => {
              setTotpEnabled(true);
              setShowSetup(false);
              setMessage("Authenticator app enabled!");
            }}
          />
        </div>
      )}

      {message && (
        <p style={{
          marginTop: "12px",
          color: message.includes("Failed") || message.includes("error") ? "var(--danger)" : "var(--salk-green)",
          fontWeight: 600,
        }}>
          {message}
        </p>
      )}
    </section>
  );
}

function StatusBadge({ active }: { active: boolean }) {
  return (
    <span style={{
      padding: "4px 12px",
      borderRadius: 20,
      fontSize: "0.8rem",
      fontWeight: 700,
      background: active ? "var(--salk-green)" : "var(--light-gray)",
      color: "var(--white)",
    }}>
      {active ? "Enabled" : "Disabled"}
    </span>
  );
}
