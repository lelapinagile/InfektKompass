"use client";
import React from "react";
import style from "@/styles/loggedin.module.css";
import { useRouter } from "next/navigation";

interface SearchResult {
  id: string;
  title: string;
  category: string;
  description: string;
}

interface ResultCardProps {
  item: SearchResult;
  filterMode: "therapy" | "antiinfectives";
}

export default function ResultCard({ item, filterMode }: ResultCardProps) {
  const router = useRouter();
  const path = filterMode === "antiinfectives" ? "anti_infectives" : "infections";

  return (
    <div className={style.card}>
      <span className={style.cardCategory}>{item.category}</span>
      <h3>{item.title}</h3>
      <p>{item.description}</p>
      <button
        className={style.cardBtn}
        onClick={() => router.push(`/${path}/${item.id}`)}
      >
        Details
      </button>
    </div>
  );
}