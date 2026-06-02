"use client";

import { useState, FormEvent, ChangeEvent } from "react";
import style from "@/app/(auth)/auth.module.css";
import Link from "next/link";
import Logo from "@/app/_components/Logo";
import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";
import { useRouter } from "next/navigation";

interface Props {
  token: string;
}

export default function MagicLinkForm({ token }: Props) {
  const [email, setEmail] = useState("");
  const [error, setError] = useState("");
  const [shake, setShake] = useState(false);
  const [loading, setLoading] = useState(false);
  const fetchWithCsrf = useFetchWithCsrf();
  const router = useRouter();

  const triggerShake = () => {
    setShake(true);
    setTimeout(() => setShake(false), 500);
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setError("");

    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!email || !emailRegex.test(email)) {
      setError("Please enter a valid email address.");
      triggerShake();
      return;
    }

    if (!token) {
      setError("Magic link token is missing. Please check your email link.");
      triggerShake();
      return;
    }

    setLoading(true);
    try {
      const res = await fetchWithCsrf("/api/auth/magic-login", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ token, email }),
      });

      if (res.status === 429) {
        const err = await res.json().catch(() => ({}));
        setError(err.message || err.error || "Too many attempts. Please wait 15 minutes and try again.");
        triggerShake();
        return;
      }

      if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        setError(err.message || err.error || "Invalid or expired magic link. Please ask your administrator for a new one.");
        triggerShake();
        return;
      }

      // Magic-link login always requires password change
      router.push("/auth/change-password");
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
        <h1 className={style.title}>Magic Link</h1>
        <p
          style={{
            marginBottom: "8px",
            color: "var(--text-color)",
            textAlign: "center",
          }}
        >
          Enter your email address to confirm your identity.
        </p>
        <form className={style.form} onSubmit={handleSubmit} noValidate>
          <div className={style.field}>
            <label htmlFor="email" className={style.label}>
              <span className={style.graphic}>@</span>
            </label>
            <input
              type="email"
              id="email"
              placeholder="email"
              value={email}
              onChange={(e: ChangeEvent<HTMLInputElement>) => {
                setEmail(e.target.value);
                setError("");
              }}
              className={style.input}
              autoComplete="email"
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
