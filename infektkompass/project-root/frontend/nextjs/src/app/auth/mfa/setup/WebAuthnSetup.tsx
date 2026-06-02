"use client";

import { useState, ChangeEvent } from "react";
import style from "@/app/(auth)/auth.module.css";
import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";
import { startRegistration } from "@simplewebauthn/browser";

interface Props {
  onSuccess: () => void;
}

export default function WebAuthnSetup({ onSuccess }: Props) {
  const [deviceName, setDeviceName] = useState("");
  const [error, setError] = useState("");
  const [shake, setShake] = useState(false);
  const [loading, setLoading] = useState(false);
  const [done, setDone] = useState(false);
  const [registeredName, setRegisteredName] = useState("");
  const fetchWithCsrf = useFetchWithCsrf();

  const triggerShake = () => {
    setShake(true);
    setTimeout(() => setShake(false), 500);
  };

  const handleRegister = async () => {
    setError("");
    const name = deviceName.trim() || "My Security Key";

    setLoading(true);
    try {
      // 1. Get registration options
      const optRes = await fetchWithCsrf("/api/auth/mfa/webauthn/register/start", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
      });
      if (!optRes.ok) {
        setError("Failed to start WebAuthn registration. Please try again.");
        triggerShake();
        setLoading(false);
        return;
      }
      const options = await optRes.json();

      // 2. Browser authenticator dialog
      let credential;
      try {
        credential = await startRegistration({ optionsJSON: options });
      } catch (err: unknown) {
        const msg = err instanceof Error ? err.message : "Unknown error";
        if (msg.includes("cancel") || msg.includes("abort") || msg.includes("NotAllowed")) {
          setError("Registration was cancelled.");
        } else {
          setError("Security key registration failed: " + msg);
        }
        triggerShake();
        setLoading(false);
        return;
      }

      // 3. Finish registration
      const finishRes = await fetchWithCsrf("/api/auth/mfa/webauthn/register/finish", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          response: JSON.stringify(credential),
          deviceName: name,
        }),
      });

      if (!finishRes.ok) {
        const data = await finishRes.json().catch(() => ({}));
        setError(data.error ?? "WebAuthn registration failed. Please try again.");
        triggerShake();
        return;
      }

      setRegisteredName(name);
      setDone(true);
      onSuccess();
    } catch {
      setError("An unexpected error occurred.");
      triggerShake();
    } finally {
      setLoading(false);
    }
  };

  if (done) {
    return (
      <div style={{ textAlign: "center", padding: "20px 0" }}>
        <p style={{ color: "var(--accent-color)", fontWeight: 600, fontSize: "1.1rem" }}>
          ✓ &quot;{registeredName}&quot; registered successfully!
        </p>
      </div>
    );
  }

  return (
    <div style={{ display: "flex", flexDirection: "column", alignItems: "center", gap: "16px" }}>
      <p style={{ color: "var(--text-color)", textAlign: "center" }}>
        Register a hardware security key, Touch ID, or Windows Hello as a second factor.
      </p>
      <div style={{ width: "min(400px, 100%)" }}>
        <label style={{ display: "block", marginBottom: "6px", color: "var(--text-color)", fontSize: "0.9rem" }}>
          Device name (optional)
        </label>
        <input
          type="text"
          placeholder="e.g. MacBook Touch ID"
          value={deviceName}
          onChange={(e: ChangeEvent<HTMLInputElement>) => setDeviceName(e.target.value)}
          className={style.input}
          style={{ borderRadius: "10px", borderLeft: "2px solid var(--input-color)", width: "100%", boxSizing: "border-box" }}
          disabled={loading}
          maxLength={64}
        />
      </div>
      <button
        className={`${style.button} ${shake ? style.shake : ""}`}
        onClick={handleRegister}
        disabled={loading}
        style={{ marginTop: 0 }}
      >
        {loading ? "Waiting for key…" : "Register Security Key"}
      </button>
      {error && <p className={style.errorMessage}>{error}</p>}
    </div>
  );
}
