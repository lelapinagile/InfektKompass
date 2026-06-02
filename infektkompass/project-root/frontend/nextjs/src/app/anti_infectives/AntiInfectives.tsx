"use client";

import style from "@/styles/antiInfectives.module.css";
import shared from "@/styles/antiInfectives.shared.module.css";
import Link from "next/link";
import { useState, useEffect } from "react";
import useSWR from "swr";
import Navbar from "@/app/_components/NavBar";
import { useFetchWithCsrf, getApiError } from "@/app/api/fetchWithCsrf";
import { useSWRFetcher } from "@/app/api/useSWRFetcher";
import { useUser } from "@/app/_context/UserContext";
import { AntiInfective, AntiInfectiveDTO } from "@/app/_types/anti-infectives";
import {
  PagedResponse,
  AntiInfectivesPageRequest,
} from "@/app/_types/pagination";
import DrugForm from "@/app/_components/anti-infectives/DrugForm";
import Pagination from "@/app/_components/Pagination";
import { usePageTransition } from "@/app/_lib/usePageTransition";

export default function AntiInfectivesPage() {
  const { isLeaving, handleLinkClickCapture } = usePageTransition(200);
  const { hasPermission } = useUser();
  const canCreate = hasPermission("ANTI_INFECTIVES_CREATE");
  const [isAdding, setIsAdding] = useState(false);
  const [searchTerm, setSearchTerm] = useState("");
  const [debouncedSearch, setDebouncedSearch] = useState("");

  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(20);

  const csrfFetch = useFetchWithCsrf();
  const fetcher = useSWRFetcher();

  // Debounce search input and reset to page 0 on new search
  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedSearch(searchTerm);
      setPage(0);
    }, 500);
    return () => clearTimeout(timer);
  }, [searchTerm]);

  const searchBody: AntiInfectivesPageRequest = {
    page,
    size: pageSize,
    activeIngredient: debouncedSearch,
    ascending: true,
    sortBy: "activeIngredient",
  };

  const { data, error, isLoading, mutate } = useSWR<
    PagedResponse<AntiInfective>
  >(["/api/anti_infectives/search/page", searchBody], fetcher);

  const drugs = data?.content || [];
  const totalPages = data?.totalPages || 1;
  const isLastPage = data?.last ?? true;

  const handleAddDrug = async (formData: AntiInfectiveDTO) => {
    try {
      const res = await csrfFetch("/api/anti_infectives/full", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(formData),
      });

      if (!res.ok) {
        throw new Error(await getApiError(res, "Failed to add drug"));
      }

      await mutate();
      setIsAdding(false);
    } catch (err) {
      console.error("Error adding drug:", err);
      throw err;
    }
  };

  // Pagination Handlers
  const handleNextPage = () => {
    if (!isLastPage) {
      setPage((prev) => prev + 1);
      window.scrollTo({ top: 0, behavior: "smooth" });
    }
  };

  const handlePrevPage = () => {
    setPage((prev) => Math.max(0, prev - 1));
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  return (
    <div
      className={`${shared.variables} ${shared.container} ${style.pageEnter} ${isLeaving ? style.pageLeave : ""}`}
      onClickCapture={handleLinkClickCapture}
    >
      <Navbar />

      <nav className={style.breadcrumb}>
        <Link href="/" className={shared.btnGhost}>
          Home
        </Link>
        {" / "}
        <span className={style.breadcrumbCurrent}>Anti-Infectives</span>
      </nav>

      <div className={shared.pageHeader}>
        <h1 className={shared.pageTitle}>Anti-Infectives</h1>
        {canCreate && (
          <button
            className={`${shared.btn} ${shared.btnPrimary}`}
            onClick={() => setIsAdding(true)}
          >
            + Add New Drug
          </button>
        )}
      </div>

      <div className={style.searchBar}>
        <input
          className={shared.input}
          placeholder="Search by active ingredient..."
          value={searchTerm}
          onChange={(e) => setSearchTerm(e.target.value)}
        />
      </div>

      <div className={style.content}>
        {isLoading ? (
          <div className={style.noResults}>Loading anti-infectives...</div>
        ) : error ? (
          <div className={style.noResults}>Failed to load data.</div>
        ) : drugs.length === 0 ? (
          <div className={style.noResults}>
            {page === 0 ? "No anti-infectives found." : "No more results."}
          </div>
        ) : (
          <div className={style.grid}>
            {drugs.map((drug) => (
              <Link
                key={drug.id}
                href={`/anti_infectives/${drug.id}`}
                className={`${shared.card} ${style.drugCard}`}
              >
                <div className={style.cardHeader}>
                  <h3 className={style.drugName}>
                    {drug.activeIngredient || "Unknown"}
                  </h3>
                </div>

                <div className={style.prepSummary}>
                  {drug.unitDoses && drug.unitDoses.length > 0 ? (
                    <div className={style.doseList}>
                      {drug.unitDoses.map((d, idx) => (
                        <div key={idx} className={style.doseItem}>
                          <span
                            className={style.indicatorDot}
                            style={{
                              backgroundColor:
                                d.categoryRestrictor?.color || "#cbd5e0",
                            }}
                            title={d.categoryRestrictor?.name || "Unrestricted"}
                          ></span>
                          <span className={style.doseName}>
                            {d.name || "Unnamed"}
                          </span>
                        </div>
                      ))}
                    </div>
                  ) : (
                    <span className={style.emptyText}>
                      No preparations defined
                    </span>
                  )}
                </div>

                <div className={style.cardFooter}>View Details &rarr;</div>
              </Link>
            ))}
          </div>
        )}

        {/* Pagination Toolbar */}
        <Pagination
          page={page}
          totalPages={totalPages}
          totalElements={data?.totalElements}
          pageSize={pageSize}
          isLoading={isLoading}
          isLast={isLastPage}
          onPrev={handlePrevPage}
          onNext={handleNextPage}
          onPageSizeChange={(s) => {
            setPageSize(s);
            setPage(0);
          }}
          pageSizeOptions={[10, 20, 50, 100]}
        />
      </div>

      {isAdding && (
        <DrugForm onClose={() => setIsAdding(false)} onSubmit={handleAddDrug} />
      )}
    </div>
  );
}
