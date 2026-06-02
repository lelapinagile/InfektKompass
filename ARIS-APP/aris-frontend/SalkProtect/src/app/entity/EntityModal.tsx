"use client";

import { useState, useEffect } from "react";
import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";
import SystemsView, { System } from "@/app/_components/Entities/MobileEntity";
import Navbar from "@/app/_components/NavBar";
import style from "@/styles/mobileEntity.module.css";
import { usePageTransition } from "@/app/_lib/usePageTransition";

export type { System };

export default function EntityModal() {
  const csrfFetch = useFetchWithCsrf();
  const { isLeaving, handleLinkClickCapture } = usePageTransition(200);
  const [allSystems, setAllSystems] = useState<System[]>([]);
  const [isMobile, setIsMobile] = useState(false);
  const alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ".split("");

  // Handle Resize
  useEffect(() => {
    const handleResize = () => setIsMobile(window.innerWidth < 768);
    window.addEventListener("resize", handleResize);
    handleResize();
    return () => window.removeEventListener("resize", handleResize);
  }, []);

  // Fetch Data ONCE
  // eslint-disable-next-line react-hooks/exhaustive-deps
  useEffect(() => {
    const fetchSystems = async () => {
      try {
        const response = await csrfFetch("/api/systems", { method: "GET" });
        if (!response.ok) throw new Error("Fetch failed");
        const data: System[] = await response.json();
        const sorted = data.sort((a, b) => a.name.localeCompare(b.name));
        setAllSystems(sorted);
      } catch (err) {
        console.error(err);
      }
    };
    fetchSystems();
  }, []);

  return (
    <div
      className={`${style.pageEnter} ${isLeaving ? style.pageLeave : ""}`}
      onClickCapture={handleLinkClickCapture}
    >
      <Navbar />
      <SystemsView
        allSystems={allSystems}
        alphabet={alphabet}
        isMobile={isMobile}
      />
    </div>
  );
}
