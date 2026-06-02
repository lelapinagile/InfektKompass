"use client";

import { useState, FormEvent, ChangeEvent } from "react";
import style from "@/app/(auth)/auth.module.css";
import Link from "next/link";
import Logo from "@/app/_components/Logo";
import { useFetchWithCsrf, fetchCsrfToken } from "@/app/api/fetchWithCsrf";
import { useCsrf } from "@/app/api/CsrfContext";
import { useRouter } from "next/navigation";

export default function ChangePasswordForm() {
  const [newPassword, setNewPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [errorField, setErrorField] = useState<"new" | "confirm" | "">("");
  const [error, setError] = useState("");
  const [shake, setShake] = useState(false);
  const [loading, setLoading] = useState(false);
  const fetchWithCsrf = useFetchWithCsrf();
  const { setCsrf } = useCsrf();
  const router = useRouter();

  const triggerShake = () => {
    setShake(true);
    setTimeout(() => setShake(false), 500);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError("");

    if (!newPassword || newPassword.length < 8) {
      setError("Password must be at least 8 characters.");
      setErrorField("new");
      triggerShake();
      return;
    }
    if (newPassword !== confirmPassword) {
      setError("Passwords do not match.");
      setErrorField("confirm");
      triggerShake();
      return;
    }

    setLoading(true);
    try {
      const res = await fetchWithCsrf("/api/auth/change-password", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ newPassword }),
      });

      if (!res.ok) {
        const data = await res.json().catch(() => ({}));
        setError(data.error ?? data.message ?? "Failed to change password.");
        triggerShake();
        return;
      }

      // Session is invalidated by backend — refresh CSRF token then redirect to login
      await fetchCsrfToken(setCsrf);
      router.push("/login");
    } catch {
      setError("An unexpected error occurred. Please try again.");
      triggerShake();
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className={style.body}>
      <div className={style.wrapper}>
        <Link href="/">
          <Logo className={style.home} />
        </Link>
        <h1 className={style.title}>Set Password</h1>
        <p
          style={{
            marginBottom: "8px",
            color: "var(--text-color)",
            textAlign: "center",
          }}
        >
          Choose a new password for your account.
        </p>
        <form className={style.form} onSubmit={handleSubmit} noValidate>
          <div
            className={`${style.field} ${errorField === "new" ? style.incorrect : ""}`}
          >
            <label htmlFor="newPassword" className={style.label}>
              <span className={style.graphic}>*</span>
            </label>
            <input
              type="password"
              id="newPassword"
              placeholder="new password"
              value={newPassword}
              onChange={(e: ChangeEvent<HTMLInputElement>) => {
                setNewPassword(e.target.value);
                if (errorField === "new") {
                  setError("");
                  setErrorField("");
                }
              }}
              className={style.input}
              disabled={loading}
            />
          </div>

          <div
            className={`${style.field} ${errorField === "confirm" ? style.incorrect : ""}`}
          >
            <label htmlFor="confirmPassword" className={style.label}>
              <span className={style.graphic}>*</span>
            </label>
            <input
              type="password"
              id="confirmPassword"
              placeholder="confirm password"
              value={confirmPassword}
              onChange={(e: ChangeEvent<HTMLInputElement>) => {
                setConfirmPassword(e.target.value);
                if (errorField === "confirm") {
                  setError("");
                  setErrorField("");
                }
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
            {loading ? "Saving…" : "Set Password"}
          </button>
        </form>
        <p className={style.errorMessage}>{error || "\u00A0"}</p>
      </div>
    </div>
  );
}
