"use client";

import useSWR from "swr";
import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";
import shared from "@/styles/admin.shared.module.css";
import ProfileSection from "./ProfileSection";
import TotpSection from "./TotpSection";
import WebAuthnSection from "./WebAuthnSection";
import NavBar from "@/app/_components/NavBar";

interface Credential {
  id: number;
  credentialId: string;
  signCount: number;
  deviceName: string;
  createdAt: string;
}

export default function SettingsPage() {
  const fetchWithCsrf = useFetchWithCsrf();

  const credFetcher = (url: string) =>
    fetchWithCsrf(url).then((r) => {
      if (!r.ok) throw new Error("Failed to load credentials");
      return r.json() as Promise<Credential[]>;
    });

  const { data: credentials, mutate: refreshCreds } = useSWR<Credential[]>(
    "/api/auth/mfa/webauthn/credentials",
    credFetcher
  );

  return (
    <div className={shared.body}>
      <NavBar />
      <div style={{ maxWidth: 720, margin: "0 auto" }}>
        <h1 style={{ marginBottom: "28px", color: "var(--gray-text)" }}>Account Settings</h1>
        <ProfileSection />
        <TotpSection />
        <WebAuthnSection
          credentials={credentials}
          onRefresh={() => refreshCreds()}
        />
      </div>
    </div>
  );
}
