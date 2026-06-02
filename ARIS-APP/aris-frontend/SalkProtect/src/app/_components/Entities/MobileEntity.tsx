"use client";

import style from "@/styles/mobileEntity.module.css";
import { useState } from "react";
import Arrow from "@/app/_components/Arrow";
import Link from "next/link";
import { usePageTransition } from "@/app/_lib/usePageTransition";

export interface System {
  id: number;
  name: string;
  comment: string;
}

interface Props {
  allSystems: System[];
  alphabet: string[];
  isMobile: boolean;
}

// ─── Mobile: A-Z accordion, all collapsed by default ────────────
function MobileView({ allSystems, alphabet }: Omit<Props, "isMobile">) {
  const [activeLetter, setActiveLetter] = useState<string>("");

  const toggleLetter = (letter: string) => {
    setActiveLetter(activeLetter === letter ? "" : letter);
  };

  return (
    <div className={style.letterGridMobile}>
      {alphabet.map((letter) => {
        const systemsForThisLetter = allSystems.filter((s) =>
          s.name.toUpperCase().startsWith(letter),
        );
        const hasItems = systemsForThisLetter.length > 0;
        const isActive = activeLetter === letter;

        return (
          <div key={letter} className={style.letterSection}>
            <button
              className={`${style.letterButton} ${isActive ? style.active : ""} ${!hasItems ? style.empty : ""}`}
              onClick={() => hasItems && toggleLetter(letter)}
              disabled={!hasItems}
            >
              <span className={style.letterLabel}>{letter}</span>
              {hasItems && (
                <>
                  <span className={style.count}>
                    {systemsForThisLetter.length}
                  </span>
                  <Arrow
                    className={`${style.arrow} ${isActive ? style.activeArrow : ""}`}
                  />
                </>
              )}
            </button>
            {isActive && (
              <div className={style.systemsDropdown}>
                {systemsForThisLetter.map((system) => (
                  <Link
                    key={system.id}
                    href={`/entity/${system.id}`}
                    className={style.systemCard}
                  >
                    <strong>{system.name}</strong>
                    {system.comment && <p>{system.comment}</p>}
                  </Link>
                ))}
              </div>
            )}
          </div>
        );
      })}
    </div>
  );
}

// ─── Desktop: newspaper layout, all letters visible, all expanded ─
function DesktopView({ allSystems, alphabet }: Omit<Props, "isMobile">) {
  return (
    <div className={style.newspaperGrid}>
      {alphabet.map((letter) => {
        const systemsForThisLetter = allSystems.filter((s) =>
          s.name.toUpperCase().startsWith(letter),
        );
        const hasItems = systemsForThisLetter.length > 0;

        return (
          <div
            key={letter}
            className={`${style.newspaperSection} ${!hasItems ? style.newspaperEmpty : ""}`}
          >
            <div className={style.newspaperLetterHeader}>{letter}</div>
            {hasItems ? (
              <div className={style.systemsDropdown}>
                {systemsForThisLetter.map((system) => (
                  <Link
                    key={system.id}
                    href={`/entity/${system.id}`}
                    className={style.systemCard}
                  >
                    <strong>{system.name}</strong>
                    {system.comment && <p>{system.comment}</p>}
                  </Link>
                ))}
              </div>
            ) : (
              <div className={style.emptyLabel}>No systems</div>
            )}
          </div>
        );
      })}
    </div>
  );
}

// ─── Unified export ──────────────────────────────────────────────
export default function SystemsView({ allSystems, alphabet, isMobile }: Props) {
  const { handleLinkClickCapture } = usePageTransition(200);
  return (
    <div className={style.page} onClickCapture={handleLinkClickCapture}>
      <h2 className={style.heading}>Systems</h2>
      <Link href="/entity/all" className={style.allSystemsLink}>
        Search All Systems
      </Link>
      {isMobile ? (
        <MobileView allSystems={allSystems} alphabet={alphabet} />
      ) : (
        <DesktopView allSystems={allSystems} alphabet={alphabet} />
      )}
    </div>
  );
}
