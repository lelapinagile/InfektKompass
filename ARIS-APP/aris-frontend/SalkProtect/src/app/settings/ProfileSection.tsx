"use client";

import { useUser } from "@/app/_context/UserContext";
import shared from "@/styles/admin.shared.module.css";

export default function ProfileSection() {
  const { user } = useUser();

  if (!user) return null;

  return (
    <section className={shared.card} style={{ padding: "28px 32px" }}>
      <h2 style={{ marginTop: 0, marginBottom: "20px", color: "var(--uk-blue)", fontSize: "1.2rem" }}>
        Profile
      </h2>
      <div style={{ display: "grid", gap: "12px" }}>
        <Row label="First Name" value={user.firstName} />
        <Row label="Last Name" value={user.lastName} />
        <Row label="Email" value={user.email} />
      </div>
    </section>
  );
}

function Row({ label, value }: { label: string; value: string }) {
  return (
    <div style={{ display: "flex", gap: "12px", alignItems: "center" }}>
      <span style={{ width: 120, color: "var(--gray-text)", fontSize: "0.9rem", flexShrink: 0 }}>
        {label}
      </span>
      <span style={{ color: "var(--gray-text)", fontWeight: 600 }}>{value}</span>
    </div>
  );
}
