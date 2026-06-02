"use client";
import React from "react";
import style from "@/styles/loggedin.module.css";
import Search from "@/app/_components/Search";
import Filter from "@/app/_components/Filter";

type FilterMode = "therapy" | "antiinfectives";

interface SearchSectionProps {
  searchTerm: string;
  setSearchTerm: (term: string) => void;
  showHistory: boolean;
  setShowHistory: (show: boolean) => void;
  history: string[];
  setHistory: React.Dispatch<React.SetStateAction<string[]>>;
  handleSearch: (isNewSearch?: boolean, mode?: FilterMode, term?: string) => void;
  searchWrapperRef: React.RefObject<HTMLDivElement | null>;
  inputRef: React.RefObject<HTMLInputElement | null>;
}

export default function SearchSection({
  searchTerm,
  setSearchTerm,
  showHistory,
  setShowHistory,
  history,
  setHistory,
  handleSearch,
  searchWrapperRef,
  inputRef,
}: SearchSectionProps) {
  return (
    <div className={style.searchRow}>
      <div className={style.searchWrapper} ref={searchWrapperRef}>
        <input
          ref={inputRef}
          type="text"
          className={style.searchInput}
          value={searchTerm}
          placeholder="Search infections or active ingredients..."
          onChange={(e) => {
            setSearchTerm(e.target.value);
            if (history.length > 0) setShowHistory(true);
          }}
          onClick={() => history.length > 0 && setShowHistory(true)}
          onFocus={() => history.length > 0 && setShowHistory(true)}
          onKeyDown={(e) => e.key === "Enter" && handleSearch(true)}
        />
        {showHistory && history.length > 0 && (
          <div className={style.suggestions}>
            {history.map((h) => (
              <div
                key={h}
                className={style.suggestionItem}
                onClick={() => {
                  setSearchTerm(h);
                  handleSearch(true, undefined, h);
                }}
              >
                <span>{h}</span>
                <button
                  className={style.deleteBtn}
                  onClick={(e) => {
                    e.stopPropagation();
                    setHistory((prev) => prev.filter((x) => x !== h));
                  }}
                >
                  ✕
                </button>
              </div>
            ))}
          </div>
        )}
      </div>
      <div className={style.buttonGroup}>
        <button className={style.iconButton} onClick={() => handleSearch(true)}>
          <Search className={style.icon} />
        </button>
        <button className={style.iconButton}>
          <Filter className={style.icon} />
        </button>
      </div>
    </div>
  );
}