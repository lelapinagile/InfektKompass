"use client";

import { useState } from "react";
import style from "@/app/(auth)/auth.module.css";
import Logo from "@/app/_components/Logo";
import Link from "next/link";
import { useRouter } from "next/navigation";
import TotpSetup from "./TotpSetup";
import WebAuthnSetup from "./WebAuthnSetup";

type Method = "TOTP" | "WEBAUTHN";

export default function MfaSetupPage() {
  const [activeTab, setActiveTab] = useState<Method>("TOTP");
  const [totpDone, setTotpDone] = useState(false);
  const [webAuthnDone, setWebAuthnDone] = useState(false);
  const router = useRouter();

  const canContinue = totpDone || webAuthnDone;

  return (
    <div className={style.body}>
      <div className={style.wrapper}>
        <Link href="/">
          <Logo className={style.home} />
        </Link>
        <h1 className={style.title}>Set Up MFA</h1>
        <p style={{ marginBottom: "16px", color: "var(--text-color)", textAlign: "center" }}>
          Multi-factor authentication is required. Set up at least one method to continue.
        </p>

        {/* Method tabs */}
        <div style={{ display: "flex", gap: "12px", marginBottom: "24px" }}>
          {(["TOTP", "WEBAUTHN"] as Method[]).map((tab) => (
            <button
              key={tab}
              onClick={() => setActiveTab(tab)}
              className={style.button}
              style={{
                minWidth: "150px",
                marginTop: 0,
                opacity: activeTab === tab ? 1 : 0.5,
              }}
            >
              {tab === "TOTP" ? "Authenticator App" : "Security Key"}
              {tab === "TOTP" && totpDone && " ✓"}
              {tab === "WEBAUTHN" && webAuthnDone && " ✓"}
            </button>
          ))}
        </div>

        {activeTab === "TOTP" && (
          <TotpSetup onSuccess={() => setTotpDone(true)} />
        )}
        {activeTab === "WEBAUTHN" && (
          <WebAuthnSetup onSuccess={() => setWebAuthnDone(true)} />
        )}

        {canContinue && (
          <button
            className={style.button}
            onClick={() => router.push("/")}
            style={{ marginTop: "24px" }}
          >
            Continue to App →
          </button>
        )}
      </div>
    </div>
  );
}
