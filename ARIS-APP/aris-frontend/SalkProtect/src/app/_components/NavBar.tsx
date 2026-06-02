"use client";
import React from "react";
import style from "@/styles/loggedin.module.css";
import { useRouter, usePathname } from "next/navigation";
import { useUser } from "@/app/_context/UserContext";

interface NavbarProps {
  backUrl?: string;
}

export default function Navbar({ backUrl }: NavbarProps) {
  const router = useRouter();
  const pathname = usePathname();
  const { user, isLoading, logout } = useUser();

  const initials =
    user?.firstName && user?.lastName
      ? `${user.firstName[0]}${user.lastName[0]}`.toUpperCase()
      : "??";

  return (
    <header className={style.header}>
      <div className={style.headerLeft}>
        <button onClick={() => router.push("/")} className={style.brandBtn}>
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img src="/logo_no_text.svg" alt="Logo" className={style.brandLogo} />
          <span className={style.navTitle}>SALK Infekt Kompass</span>
        </button>
        {backUrl && (
          <button onClick={() => router.push(backUrl)} className={style.homeLink}>
            ← Back
          </button>
        )}
      </div>

      <nav className={style.navLinks}>
        <button
          onClick={() => router.push("/entity")}
          className={`${style.navLink} ${pathname?.startsWith("/entity") ? style.navLinkActive : ""}`}
        >
          Entities
        </button>
        <button
          onClick={() => router.push("/anti_infectives")}
          className={`${style.navLink} ${pathname?.startsWith("/anti_infectives") ? style.navLinkActive : ""}`}
        >
          Anti-Infectives
        </button>
        {user?.permissions?.includes("REPORT_ACCESS") && (
          <button
            onClick={() => router.push("/reports")}
            className={`${style.navLink} ${pathname?.startsWith("/reports") ? style.navLinkActive : ""}`}
          >
            Reports
          </button>
        )}
        {user?.permissions?.includes("ADMIN_ACCESS") && (
          <button
            onClick={() => router.push("/admin")}
            className={`${style.navLink} ${pathname?.startsWith("/admin") ? style.navLinkActive : ""}`}
          >
            Administration
          </button>
        )}
      </nav>

      <div className={style.userSection}>
        <button
          onClick={() => router.push("/settings")}
          className={`${style.navLink} ${pathname?.startsWith("/settings") ? style.navLinkActive : ""}`}
        >
          Settings
        </button>
        {!isLoading && user && (
          <>
            <div className={style.avatar}>{initials}</div>
            <span className={style.userSectionName}>
              {user.firstName} {user.lastName}
            </span>
          </>
        )}
        <button onClick={logout} className={style.logoutBtn}>
          Log out
        </button>
      </div>
    </header>
  );
}
