"use client";

import { useState, FormEvent, ChangeEvent } from "react";
import style from "@/app/(auth)/auth.module.css";
import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";

interface Props {
  onSuccess: () => void;
}

export default function TotpSetup({ onSuccess }: Props) {
  const [step, setStep] = useState<"idle" | "scan" | "done">("idle");
  const [qrUri, setQrUri] = useState("");
  const [secret, setSecret] = useState("");
  const [code, setCode] = useState("");
  const [error, setError] = useState("");
  const [shake, setShake] = useState(false);
  const [loading, setLoading] = useState(false);
  const fetchWithCsrf = useFetchWithCsrf();

  const triggerShake = () => {
    setShake(true);
    setTimeout(() => setShake(false), 500);
  };

  const startSetup = async () => {
    setLoading(true);
    setError("");
    try {
      const res = await fetchWithCsrf("/api/auth/mfa/totp/setup", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
      });
      if (!res.ok) {
        setError("Failed to start TOTP setup. Please try again.");
        return;
      }
      const data = await res.json();
      setQrUri(data.qrCodeDataUri);
      setSecret(data.secret);
      setStep("scan");
    } catch {
      setError("An unexpected error occurred.");
    } finally {
      setLoading(false);
    }
  };

  const verifySetup = async (e: FormEvent) => {
    e.preventDefault();
    setError("");

    if (!code || code.length !== 6 || !/^\d{6}$/.test(code)) {
      setError("Please enter the 6-digit code from your authenticator app.");
      triggerShake();
      return;
    }

    setLoading(true);
    try {
      const res = await fetchWithCsrf("/api/auth/mfa/totp/verify-setup", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ code }),
      });

      if (!res.ok) {
        const data = await res.json().catch(() => ({}));
        setError(data.error ?? "Invalid code. Please try again.");
        triggerShake();
        return;
      }

      setStep("done");
      onSuccess();
    } catch {
      setError("An unexpected error occurred.");
      triggerShake();
    } finally {
      setLoading(false);
    }
  };

  if (step === "done") {
    return (
      <div style={{ textAlign: "center", padding: "20px 0" }}>
        <p
          style={{
            color: "var(--accent-color)",
            fontWeight: 600,
            fontSize: "1.1rem",
          }}
        >
          ✓ Authenticator app connected successfully!
        </p>
      </div>
    );
  }

  if (step === "idle") {
    return (
      <div style={{ textAlign: "center" }}>
        <p style={{ marginBottom: "16px", color: "var(--text-color)" }}>
          Use an authenticator app (e.g. Google Authenticator, Aegis) to
          generate time-based codes.
        </p>
        <button
          className={style.button}
          onClick={startSetup}
          disabled={loading}
          style={{ marginTop: 0 }}
        >
          {loading ? "Loading…" : "Set Up Authenticator App"}
        </button>
        {error && <p className={style.errorMessage}>{error}</p>}
      </div>
    );
  }

  // step === "scan"
  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        gap: "16px",
      }}
    >
      <p style={{ color: "var(--text-color)", textAlign: "center" }}>
        Scan this QR code with your authenticator app, then enter the 6-digit
        code below to confirm.
      </p>
      {/* eslint-disable-next-line @next/next/no-img-element */}
      <img
        src={qrUri}
        alt="TOTP QR Code"
        style={{ width: 200, height: 200, borderRadius: 8 }}
      />
      <p
        style={{
          fontSize: "0.85rem",
          color: "var(--text-color)",
          wordBreak: "break-all",
          maxWidth: 320,
          textAlign: "center",
        }}
      >
        Or enter manually:{" "}
        <code style={{ fontFamily: "monospace" }}>{secret}</code>
      </p>
      <form
        className={style.form}
        onSubmit={verifySetup}
        noValidate
        style={{ marginTop: 0, marginBottom: 0 }}
      >
        <div className={style.field}>
          <label htmlFor="totpSetupCode" className={style.label}>
            <span className={style.graphic}>#</span>
          </label>
          <input
            type="text"
            id="totpSetupCode"
            placeholder="6-digit code"
            value={code}
            maxLength={6}
            inputMode="numeric"
            autoComplete="one-time-code"
            onChange={(e: ChangeEvent<HTMLInputElement>) => {
              setCode(e.target.value.replace(/\D/g, "").slice(0, 6));
              setError("");
            }}
            className={style.input}
            disabled={loading}
          />
        </div>
        <button
          type="submit"
          className={`${style.button} ${shake ? style.shake : ""}`}
          disabled={loading}
        >
          {loading ? "Verifying…" : "Confirm"}
        </button>
      </form>
      {error && <p className={style.errorMessage}>{error}</p>}
    </div>
  );
}
