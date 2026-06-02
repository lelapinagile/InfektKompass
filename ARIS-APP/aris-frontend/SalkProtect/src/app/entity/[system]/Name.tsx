"use client";

import style from "@/styles/entity.module.css";
import shared from "@/styles/antiInfectives.shared.module.css";
import Link from "next/link";
import { useState, useEffect, useRef, ChangeEvent } from "react";
import { useSearchParams, useRouter } from "next/navigation";
import useSWR from "swr";
import Navbar from "@/app/_components/NavBar";
import { useSWRFetcher } from "@/app/api/useSWRFetcher";
import { useUser } from "@/app/_context/UserContext";
import ActionEntity from "@/app/_components/Entities/actionEntity";
import Pagination from "@/app/_components/Pagination";
import { usePageTransition } from "@/app/_lib/usePageTransition";
import {
  TypeSummary,
  TypeSummaryPagedResponse,
  SystemOption,
  TypePageRequest,
} from "@/app/_types/entities";
import { PagedResponse } from "@/app/_types/pagination";

interface PathogenOption {
  id: number;
  name: string;
}

interface SystemProps {
  system: string; // numeric id string OR "all"
}

// ─── Component ────────────────────────────────────────────────────────────────
export default function Name({ system }: SystemProps) {
  const searchParams = useSearchParams();
  const router = useRouter();
  const { isLeaving, navigateWithTransition, handleLinkClickCapture } =
    usePageTransition(200);

  const [eventTypeId, setEventTypeId] = useState<1 | 2>(() =>
    searchParams.get("type") === "1" ? 1 : 2,
  );

  // Name search
  const [searchTerm, setSearchTerm] = useState("");
  const [debouncedSearch, setDebouncedSearch] = useState("");

  // Pathogen filter
  const [pathogenSearch, setPathogenSearch] = useState("");
  const [debouncedPathogenSearch, setDebouncedPathogenSearch] = useState("");
  const [selectedPathogen, setSelectedPathogen] =
    useState<PathogenOption | null>(null);
  const [pathogenDropdownOpen, setPathogenDropdownOpen] = useState(false);
  const pathogenComboboxRef = useRef<HTMLDivElement>(null);

  // Filters
  const [includeSubtypes, setIncludeSubtypes] = useState(false);
  const [useOrLogic, setUseOrLogic] = useState(false);

  // Pagination
  const [page, setPage] = useState(0);
  const [pageSize, setPageSize] = useState(20);

  // Add-entity modal
  const [openAddNew, setOpenAddNew] = useState(false);

  const fetcher = useSWRFetcher();
  const { hasPermission } = useUser();
  const canCreate = hasPermission("TYPE_CREATE");

  // ─── Systems list for dropdown ──────────────────────────────────────────────
  const { data: allSystemsRaw } = useSWR<SystemOption[]>(
    "/api/systems",
    fetcher,
    { keepPreviousData: true, dedupingInterval: 600_000 },
  );
  const allSystems = [...(allSystemsRaw ?? [])].sort((a, b) =>
    a.name.localeCompare(b.name),
  );

  // ─── Debounce search ────────────────────────────────────────────────────────
  useEffect(() => {
    const t = setTimeout(() => {
      setDebouncedSearch(searchTerm);
      setPage(0);
    }, 500);
    return () => clearTimeout(t);
  }, [searchTerm]);

  useEffect(() => {
    const t = setTimeout(() => setDebouncedPathogenSearch(pathogenSearch), 300);
    return () => clearTimeout(t);
  }, [pathogenSearch]);

  // Reset page on filter changes
  useEffect(() => {
    setPage(0);
  }, [eventTypeId, selectedPathogen, includeSubtypes]);

  // ─── Pathogen dropdown: close on outside click ──────────────────────────────
  useEffect(() => {
    const handler = (e: MouseEvent) => {
      if (
        pathogenComboboxRef.current &&
        !pathogenComboboxRef.current.contains(e.target as Node)
      )
        setPathogenDropdownOpen(false);
    };
    document.addEventListener("mousedown", handler);
    return () => document.removeEventListener("mousedown", handler);
  }, []);

  // ─── Pathogen search results ────────────────────────────────────────────────
  const { data: pathogenPage } = useSWR<PagedResponse<PathogenOption>>(
    pathogenDropdownOpen
      ? [
          "/api/common_pathogens/search/page",
          {
            page: 0,
            size: 20,
            sortBy: "name",
            ascending: true,
            name: debouncedPathogenSearch || undefined,
          },
        ]
      : null,
    fetcher,
  );
  const pathogensToShow = pathogenPage?.content ?? [];

  // ─── SWR fetch ──────────────────────────────────────────────────────────────
  const bothActive = !!debouncedSearch && !!selectedPathogen;
  const searchBody: TypePageRequest = {
    page,
    size: pageSize,
    sortBy: "name",
    ascending: true,
    useOrLogic: bothActive && useOrLogic,
    name: debouncedSearch,
    eventTypeId: Number(eventTypeId),
    systemId: system === "all" ? null : Number(system),
    superdivisionId: null,
    diagnosis: "",
    duration: "",
    isRoot: includeSubtypes ? null : true,
    commonPathogenId: selectedPathogen?.id ?? null,
  };

  const { data, error, isLoading, mutate } = useSWR<TypeSummaryPagedResponse>(
    ["/api/types/search/page/names", searchBody],
    fetcher,
  );

  const entities: TypeSummary[] = data?.content ?? [];
  const totalPages = data?.totalPages ?? 1;
  const pageNumber = data?.pageNumber ?? 0;
  const isLastPage = data?.last ?? pageNumber >= totalPages - 1;

  // ─── Handlers ───────────────────────────────────────────────────────────────
  const handleSystemChange = (e: ChangeEvent<HTMLSelectElement>) => {
    if (e.target.value === "all") {
      navigateWithTransition(`/entity/all?type=${eventTypeId}`);
    } else {
      navigateWithTransition(`/entity/${e.target.value}?type=${eventTypeId}`);
    }
  };

  const handleNextPage = () => {
    if (!isLastPage) {
      setPage((p) => p + 1);
      window.scrollTo({ top: 0, behavior: "smooth" });
    }
  };
  const handlePrevPage = () => {
    setPage((p) => Math.max(0, p - 1));
    window.scrollTo({ top: 0, behavior: "smooth" });
  };
  const handlePageSizeChange = (size: number) => {
    setPageSize(size);
    setPage(0);
    window.scrollTo({ top: 0, behavior: "smooth" });
  };

  const currentSystemName =
    system === "all"
      ? "All Systems"
      : (allSystems.find((s) => String(s.id) === String(system))?.name ??
        `System ${system}`);

  const entityHref = (entity: TypeSummary) =>
    system === "all"
      ? `/entity/all/${entity.id}`
      : `/entity/${system}/${entity.id}`;

  // ─── Render ─────────────────────────────────────────────────────────────────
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
        <Link href="/entity" className={shared.btnGhost}>
          Systems
        </Link>
        {" / "}
        <span className={style.breadcrumbCurrent}>{currentSystemName}</span>
      </nav>

      {/* Page header */}
      <div className={shared.pageHeader}>
        <h1 className={shared.pageTitle}>{currentSystemName}</h1>
        {canCreate && (
          <button
            className={`${shared.btn} ${shared.btnPrimary}`}
            onClick={() => setOpenAddNew(true)}
          >
            + Add Entity
          </button>
        )}
      </div>

      <div className={style.toolbar}>
        {/* Row 1: name search + AND/OR toggle + pathogen combobox */}
        <div className={style.searchRow}>
          <div className={style.searchWrapper}>
            <input
              className={shared.input}
              placeholder="Search by name…"
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
            />
          </div>

          {bothActive && (
            <button
              className={`${style.logicToggle} ${useOrLogic ? style.logicToggleOr : style.logicToggleAnd}`}
              onClick={() => setUseOrLogic((v) => !v)}
              title="Switch between AND / OR filter logic"
            >
              {useOrLogic ? "OR" : "AND"}
            </button>
          )}

          {/* Pathogen combobox */}
          <div className={style.pathogenFilter} ref={pathogenComboboxRef}>
            {selectedPathogen ? (
              <div className={style.selectedPathogenChip}>
                <span>{selectedPathogen.name}</span>
                <button
                  className={style.chipClearBtn}
                  onClick={() => setSelectedPathogen(null)}
                  aria-label="Clear pathogen filter"
                >
                  ×
                </button>
              </div>
            ) : (
              <input
                className={shared.input}
                placeholder="Filter by pathogen…"
                value={pathogenSearch}
                onChange={(e) => {
                  setPathogenSearch(e.target.value);
                  setPathogenDropdownOpen(true);
                }}
                onFocus={() => setPathogenDropdownOpen(true)}
              />
            )}
            {pathogenDropdownOpen && !selectedPathogen && (
              <div className={style.aiDropdown}>
                {pathogensToShow.length === 0 ? (
                  <div className={style.aiDropdownHint}>
                    No pathogens found.
                  </div>
                ) : (
                  pathogensToShow.map((p) => (
                    <button
                      key={p.id}
                      className={style.aiDropdownItem}
                      onMouseDown={() => {
                        setSelectedPathogen(p);
                        setPathogenSearch("");
                        setPathogenDropdownOpen(false);
                      }}
                    >
                      {p.name}
                    </button>
                  ))
                )}
              </div>
            )}
          </div>
        </div>

        {/* Row 2: system dropdown + event type dropdown + include sub-types */}
        <div className={style.filterRow}>
          <select
            className={`${shared.select} ${style.dropdownSelect}`}
            value={system}
            onChange={handleSystemChange}
          >
            <option value="all">All Systems</option>
            {allSystems.map((s) => (
              <option key={s.id} value={s.id}>
                {s.name}
              </option>
            ))}
          </select>

          <select
            className={`${shared.select} ${style.dropdownSelect}`}
            value={eventTypeId}
            onChange={(e) => {
              const next = Number(e.target.value) as 1 | 2;
              setEventTypeId(next);
              router.replace(
                system === "all"
                  ? `/entity/all?type=${next}`
                  : `/entity/${system}?type=${next}`,
                { scroll: false },
              );
            }}
          >
            <option value={1}>Prophylaxis</option>
            <option value={2}>Therapy</option>
          </select>

          <label className={style.toggleLabel}>
            <input
              type="checkbox"
              checked={includeSubtypes}
              onChange={(e) => setIncludeSubtypes(e.target.checked)}
              className={style.toggleCheckbox}
            />
            Include sub-types
          </label>
        </div>
      </div>

      {/* Entity list */}
      <div className={style.content}>
        {isLoading ? (
          <div className={style.noResults}>Loading…</div>
        ) : error ? (
          <div className={style.noResults}>Failed to load data.</div>
        ) : entities.length === 0 ? (
          <div className={style.noResults}>
            {page === 0 ? "No entries found." : "No more entries on this page."}
          </div>
        ) : (
          <div className={style.grid}>
            {entities.map((entity) => (
              <Link
                key={entity.id}
                href={entityHref(entity)}
                className={`${shared.card} ${style.entityCard}`}
              >
                <div className={style.entityCardHeader}>
                  <h3 className={style.entityName}>{entity.name}</h3>
                </div>
                <div className={style.entityCardFooter}>
                  View Details &rarr;
                </div>
              </Link>
            ))}
          </div>
        )}

        <Pagination
          page={page}
          totalPages={totalPages}
          isLast={isLastPage}
          isLoading={isLoading}
          pageSize={pageSize}
          onPrev={handlePrevPage}
          onNext={handleNextPage}
          onPageSizeChange={handlePageSizeChange}
          pageSizeOptions={[10, 20, 50, 100]}
        />
      </div>

      {openAddNew && (
        <ActionEntity
          mode="add-entity"
          eventTypeId={eventTypeId}
          selectedSystemId={system === "all" ? null : Number(system)}
          onClose={() => setOpenAddNew(false)}
          onSaved={() => mutate()}
        />
      )}
    </div>
  );
}
