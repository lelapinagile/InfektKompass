"use client";

import { useState, useEffect, FormEvent, ChangeEvent } from "react";
import style from "@/app/(auth)/auth.module.css";
import Logo from "@/app/_components/Logo";
import Link from "next/link";
import { useFetchWithCsrf, fetchCsrfToken } from "@/app/api/fetchWithCsrf";
import { useCsrf } from "@/app/api/CsrfContext";
import { useRouter } from "next/navigation";
import { getMfaState, clearMfaState } from "@/app/auth/_mfaState";
import { startAuthentication } from "@simplewebauthn/browser";

type Tab = "TOTP" | "WEBAUTHN";

export default function MfaVerifyForm() {
  const [methods, setMethods] = useState<string[]>([]);
  const [activeTab, setActiveTab] = useState<Tab>("TOTP");
  const [code, setCode] = useState("");
  const [error, setError] = useState("");
  const [shake, setShake] = useState(false);
  const [loading, setLoading] = useState(false);
  const fetchWithCsrf = useFetchWithCsrf();
  const { setCsrf } = useCsrf();
  const router = useRouter();

  useEffect(() => {
    const state = getMfaState();
    if (!state || state.mfaMethods.length === 0) {
      // No pending MFA state – redirect back to login
      router.replace("/login");
      return;
    }
    setMethods(state.mfaMethods);
    if (state.mfaMethods.includes("TOTP")) setActiveTab("TOTP");
    else setActiveTab("WEBAUTHN");
  }, [router]);

  const triggerShake = () => {
    setShake(true);
    setTimeout(() => setShake(false), 500);
  };

  const handleSuccess = async (data: { requiresPasswordChange?: boolean }) => {
    clearMfaState();
    await fetchCsrfToken(setCsrf);
    if (data?.requiresPasswordChange) {
      router.push("/auth/change-password");
    } else {
      router.push("/");
    }
  };

  // ── TOTP ────────────────────────────────────────────────────────────────────
  const handleTotpSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError("");

    if (!code || code.length !== 6 || !/^\d{6}$/.test(code)) {
      setError("Please enter your 6-digit TOTP code.");
      triggerShake();
      return;
    }

    setLoading(true);
    try {
      const res = await fetchWithCsrf("/api/auth/mfa/totp/verify", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ code }),
      });

      if (res.status === 403) {
        const err = await res.json().catch(() => ({}));
        setError(err.message || err.error || "No active MFA challenge. Please log in again.");
        triggerShake();
        return;
      }
      if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        setError(err.message || err.error || "Invalid TOTP code. Please try again.");
        triggerShake();
        return;
      }

      const data = await res.json().catch(() => ({}));
      await handleSuccess(data);
    } catch {
      setError("An unexpected error occurred. Please try again.");
      triggerShake();
    } finally {
      setLoading(false);
    }
  };

  // ── WebAuthn ─────────────────────────────────────────────────────────────────
  const handleWebAuthn = async () => {
    setError("");
    setLoading(true);
    try {
      // 1. Get challenge options from backend
      const optRes = await fetchWithCsrf(
        "/api/auth/mfa/webauthn/authenticate/start",
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
        },
      );
      if (!optRes.ok) {
        const err = await optRes.json().catch(() => ({}));
        setError(err.message || err.error || "Failed to start WebAuthn challenge. Please try again.");
        triggerShake();
        setLoading(false);
        return;
      }
      const options = await optRes.json();

      // 2. Browser authenticator dialog
      let assertion;
      try {
        assertion = await startAuthentication({ optionsJSON: options });
      } catch (err: unknown) {
        const msg = err instanceof Error ? err.message : "Unknown error";
        if (
          msg.includes("cancel") ||
          msg.includes("abort") ||
          msg.includes("NotAllowed")
        ) {
          setError("Authentication was cancelled.");
        } else {
          setError("Security key authentication failed: " + msg);
        }
        triggerShake();
        setLoading(false);
        return;
      }

      // 3. Send assertion to backend
      const finishRes = await fetchWithCsrf(
        "/api/auth/mfa/webauthn/authenticate/finish",
        {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ assertion: JSON.stringify(assertion) }),
        },
      );

      if (!finishRes.ok) {
        const data = await finishRes.json().catch(() => ({}));
        setError(data.message || data.error || "WebAuthn verification failed. Please try again.");
        triggerShake();
        return;
      }

      const data = await finishRes.json().catch(() => ({}));
      await handleSuccess(data);
    } catch {
      setError("An unexpected error occurred. Please try again.");
      triggerShake();
    } finally {
      setLoading(false);
    }
  };

  const showTotp = methods.includes("TOTP");
  const showWebAuthn = methods.includes("WEBAUTHN");

  return (
    <div className={style.body}>
      <div className={style.wrapper}>
        <Link href="/">
          <Logo className={style.home} />
        </Link>
        <h1 className={style.title}>Two-Factor Auth</h1>
        <p
          style={{
            marginBottom: "16px",
            color: "var(--text-color)",
            textAlign: "center",
          }}
        >
          Verify your identity to continue.
        </p>

        {/* Tab switcher – only shown when both methods are available */}
        {showTotp && showWebAuthn && (
          <div style={{ display: "flex", gap: "12px", marginBottom: "20px" }}>
            {(["TOTP", "WEBAUTHN"] as Tab[]).map((tab) => (
              <button
                key={tab}
                onClick={() => {
                  setActiveTab(tab);
                  setError("");
                  setCode("");
                }}
                className={style.button}
                style={{
                  minWidth: "140px",
                  opacity: activeTab === tab ? 1 : 0.5,
                  marginTop: 0,
                }}
              >
                {tab === "TOTP" ? "Authenticator App" : "Security Key"}
              </button>
            ))}
          </div>
        )}

        {/* TOTP panel */}
        {showTotp && (!showWebAuthn || activeTab === "TOTP") && (
          <form className={style.form} onSubmit={handleTotpSubmit} noValidate>
            <div className={style.field}>
              <label htmlFor="totpCode" className={style.label}>
                <span className={style.graphic}>#</span>
              </label>
              <input
                type="text"
                id="totpCode"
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
              {loading ? "Verifying…" : "Verify"}
            </button>
          </form>
        )}

        {/* WebAuthn panel */}
        {showWebAuthn && (!showTotp || activeTab === "WEBAUTHN") && (
          <div className={style.form} style={{ alignItems: "center" }}>
            <p
              style={{
                color: "var(--text-color)",
                marginBottom: "20px",
                textAlign: "center",
              }}
            >
              Use your security key or biometric authenticator to verify.
            </p>
            <button
              className={`${style.button} ${shake ? style.shake : ""}`}
              onClick={handleWebAuthn}
              disabled={loading}
            >
              {loading ? "Waiting for key…" : "Use Security Key"}
            </button>
          </div>
        )}

        <p className={style.errorMessage}>{error || "\u00A0"}</p>
        <div className={style.switch}>
          <p>Back to&nbsp;</p>
          <p className={style.link} onClick={() => router.push("/login")}>
            Login
          </p>
        </div>
      </div>
    </div>
  );
}
