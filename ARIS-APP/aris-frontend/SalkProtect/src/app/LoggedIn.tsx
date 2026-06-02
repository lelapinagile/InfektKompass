"use client";
import { useState } from "react";
import style from "@/styles/loggedin.module.css";
import shared from "@/styles/antiInfectives.shared.module.css";
import { useRouter } from "next/navigation";

import Navbar from "@/app/_components/NavBar";

export default function LoggedIn() {
  const router = useRouter();
  const [isLeaving, setIsLeaving] = useState(false);

  const handleNavigate = (path: string) => {
    if (isLeaving) return;
    setIsLeaving(true);
    window.setTimeout(() => {
      router.push(path);
    }, 180);
  };

  return (
    <div
      className={`${shared.variables} ${style.container} ${isLeaving ? style.pageExit : style.pageEnter}`}
    >
      <Navbar />

      <main className={style.main}>
        <div className={style.homeContent}>
          <div className={style.homeBrand}>
            {/* eslint-disable-next-line @next/next/no-img-element */}
            <img src="/logo_no_text.svg" alt="SALK Infekt Kompass" className={style.homeLogo} />
            <h1 className={style.homeTitle}>SALK Infekt Kompass</h1>
          </div>
        <div className={style.homeGrid}>
          <button
            type="button"
            className={style.homeCard}
            onClick={() => handleNavigate("/entity")}
          >
            <h2 className={style.homeCardTitle}>Entities</h2>
            <p className={style.homeCardDesc}>
              Browse and manage clinical decision trees for prophylaxis and
              therapy.
            </p>
          </button>

          <button
            type="button"
            className={style.homeCard}
            onClick={() => handleNavigate("/anti_infectives")}
          >
            <h2 className={style.homeCardTitle}>Anti-Infectives</h2>
            <p className={style.homeCardDesc}>
              Manage active ingredients, preparations, routes, and dosing data.
            </p>
          </button>
        </div>
        </div>
      </main>
    </div>
  );
}
