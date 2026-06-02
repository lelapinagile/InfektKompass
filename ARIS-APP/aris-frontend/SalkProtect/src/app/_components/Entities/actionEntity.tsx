"use client";

import { FormEvent, useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import useSWR from "swr";
import style from "@/styles/entity.module.css";
import shared from "@/styles/antiInfectives.shared.module.css";
import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";
import { useSWRFetcher } from "@/app/api/useSWRFetcher";
import { EntityDetail, SystemOption } from "@/app/_types/entities";
import { PagedResponse } from "@/app/_types/pagination";
import AddPathogenModal from "./AddPathogenModal";

// ── Local types ───────────────────────────────────────────────────────────────

interface PathogenOption {
  id: number;
  name: string;
}

// ── Props (discriminated union) ───────────────────────────────────────────────

interface AddEntityProps {
  mode: "add-entity";
  eventTypeId: 1 | 2;
  selectedSystemId: number | null;
  onClose: () => void;
  onSaved: () => void;
}

interface EditEntityProps {
  mode: "edit-entity";
  entity: EntityDetail;
  onClose: () => void;
  onSaved: () => void;
}

interface AddSubtypeProps {
  mode: "add-subtype";
  parent: EntityDetail;
  onClose: () => void;
  onSaved: () => void;
}

interface EditSubtypeProps {
  mode: "edit-subtype";
  entity: EntityDetail;
  onClose: () => void;
  onSaved: () => void;
}

type Props =
  | AddEntityProps
  | EditEntityProps
  | AddSubtypeProps
  | EditSubtypeProps;

// ── Helpers ───────────────────────────────────────────────────────────────────

const isSubtype = (mode: Props["mode"]) =>
  mode === "add-subtype" || mode === "edit-subtype";

const isEdit = (mode: Props["mode"]) =>
  mode === "edit-entity" || mode === "edit-subtype";

const showEventTypeSelect = (mode: Props["mode"]) => mode === "edit-entity";


// ── Component ─────────────────────────────────────────────────────────────────

export default function ActionEntity(props: Props) {
  const { mode, onClose, onSaved } = props;
  const router = useRouter();
  const csrfFetch = useFetchWithCsrf();
  const fetcher = useSWRFetcher();

  // Derive the entity being edited (edit modes) or null
  const entity =
    mode === "edit-entity" || mode === "edit-subtype" ? props.entity : null;
  const parent = mode === "add-subtype" ? props.parent : null;

  // ── Basic fields ──────────────────────────────────────────────────────────
  const [name, setName] = useState(entity?.name ?? "");
  const [comment, setComment] = useState(entity?.comment ?? "");
  const [duration, setDuration] = useState(entity?.duration ?? "");
  const [diagnosis, setDiagnosis] = useState(entity?.diagnosis ?? "");
  const [eventTypeId, setEventTypeId] = useState<number>(
    entity?.eventTypeId ?? (mode === "add-entity" ? props.eventTypeId : 1),
  );
  const [error, setError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isClosing, setIsClosing] = useState(false);

  // ── Systems ─────────────────────────────────────────────────────────────────
  const [selectedSystems, setSelectedSystems] = useState<number[]>(
    entity?.systemIds ?? parent?.systemIds ?? [],
  );

  const { data: allSystems } = useSWR<SystemOption[]>("/api/systems", fetcher);
  const systems = allSystems ?? [];

  // For subtypes in edit mode, fetch parent to restrict available systems
  const { data: parentEntity } = useSWR<EntityDetail>(
    mode === "edit-subtype" && entity?.superdivisionId
      ? `/api/types/${entity.superdivisionId}`
      : null,
    fetcher,
  );

  const availableSystems = (() => {
    if (isSubtype(mode)) {
      const parentSystemIds =
        mode === "add-subtype"
          ? (parent?.systemIds ?? [])
          : (parentEntity?.systemIds ?? entity?.systemIds ?? []);
      return systems.filter((s) => parentSystemIds.includes(s.id));
    }
    return [...systems].sort((a, b) => a.name.localeCompare(b.name));
  })();

  // Lock background scroll while modal is open
  useEffect(() => {
    document.body.style.overflow = "hidden";
    return () => {
      document.body.style.overflow = "";
    };
  }, []);

  // Pre-select current system for add-entity mode
  useEffect(() => {
    if (
      mode === "add-entity" &&
      props.selectedSystemId !== null &&
      selectedSystems.length === 0
    ) {
      setSelectedSystems([props.selectedSystemId]);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const toggleSystem = (id: number) =>
    setSelectedSystems((prev) =>
      prev.includes(id) ? prev.filter((s) => s !== id) : [...prev, id],
    );

  const closeWithAnimation = () => {
    if (isClosing) return;
    setIsClosing(true);
    window.setTimeout(() => {
      onClose();
    }, 220);
  };

  // ── Pathogens ───────────────────────────────────────────────────────────────
  const [selectedPathogens, setSelectedPathogens] = useState<PathogenOption[]>(
    [],
  );
  const [pathogenSearch, setPathogenSearch] = useState("");
  const [debouncedPathogenSearch, setDebouncedPathogenSearch] = useState("");
  const [pathogenDropdownOpen, setPathogenDropdownOpen] = useState(false);
  const pathogenComboboxRef = useRef<HTMLDivElement>(null);
  const [addPathogenOpen, setAddPathogenOpen] = useState(false);

  // Fetch pathogen names for pre-existing IDs (edit modes)
  useEffect(() => {
    if (mode !== "edit-subtype" && mode !== "edit-entity") return;
    entity?.commonPathogenIds?.forEach(async (id) => {
      try {
        const res = await csrfFetch(`/api/common_pathogens/${id}`);
        if (res.ok) {
          const p: PathogenOption = await res.json();
          setSelectedPathogens((prev) =>
            prev.some((x) => x.id === id) ? prev : [...prev, p],
          );
        } else {
          setSelectedPathogens((prev) =>
            prev.some((x) => x.id === id)
              ? prev
              : [...prev, { id, name: `Pathogen #${id}` }],
          );
        }
      } catch {
        setSelectedPathogens((prev) =>
          prev.some((x) => x.id === id)
            ? prev
            : [...prev, { id, name: `Pathogen #${id}` }],
        );
      }
    });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    const t = setTimeout(() => setDebouncedPathogenSearch(pathogenSearch), 300);
    return () => clearTimeout(t);
  }, [pathogenSearch]);

  const { data: pathogenPage, mutate: mutatePathogens } = useSWR<
    PagedResponse<PathogenOption>
  >(
    [
      "/api/common_pathogens/search/page",
      {
        page: 0,
        size: 20,
        sortBy: "name",
        ascending: true,
        name: debouncedPathogenSearch || undefined,
      },
    ],
    fetcher,
  );
  const pathogensToShow = (pathogenPage?.content ?? []).filter(
    (p) => !selectedPathogens.some((s) => s.id === p.id),
  );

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

  const togglePathogen = (p: PathogenOption) => {
    setSelectedPathogens((prev) =>
      prev.some((x) => x.id === p.id)
        ? prev.filter((x) => x.id !== p.id)
        : [...prev, p],
    );
    setPathogenSearch("");
  };

  // ── Submit ──────────────────────────────────────────────────────────────────
  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!name.trim()) {
      setError("Name is required.");
      return;
    }
    if (selectedSystems.length === 0) {
      setError("Please select at least one system.");
      return;
    }

    setError("");
    setIsSubmitting(true);

    try {
      let res: Response;

      if (mode === "add-entity") {
        res = await csrfFetch("/api/types/full", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            name: name.trim(),
            comment: comment.trim() || undefined,
            duration: duration.trim() || undefined,
            diagnosis: diagnosis.trim() || undefined,
            eventTypeId: props.eventTypeId,
            systemIds: selectedSystems,
            parentTypeId: null,
            commonPathogens: selectedPathogens.map((p) => ({ id: p.id })),
          }),
        });
      } else if (mode === "edit-entity") {
        const existingTreatments = (entity!.treatments ?? []).map((t) => ({
          id: t.id,
          rank: t.rank,
          comment: t.comment,
          medDoses: (t.medDoses ?? []).map((m) => ({
            id: m.id,
            antiInfectivesId: m.antiInfectiveId,
            dose: m.dose,
            rank: m.rank,
            comment: m.comment,
          })),
        }));
        res = await csrfFetch(`/api/types/${entity!.id}/full`, {
          method: "PUT",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            name: name.trim(),
            comment: comment.trim() || undefined,
            duration: duration.trim() || undefined,
            diagnosis: diagnosis.trim() || undefined,
            eventTypeId,
            parentTypeId: entity!.superdivisionId ?? null,
            systemIds: selectedSystems,
            commonPathogens: selectedPathogens.map((p) => ({ id: p.id })),
            treatments: existingTreatments,
          }),
        });
      } else if (mode === "edit-subtype") {
        // Preserve existing treatments unchanged
        const existingTreatments = (entity!.treatments ?? []).map((t) => ({
          id: t.id,
          rank: t.rank,
          comment: t.comment,
          medDoses: (t.medDoses ?? []).map((m) => ({
            id: m.id,
            antiInfectivesId: m.antiInfectiveId,
            dose: m.dose,
            rank: m.rank,
            comment: m.comment,
          })),
        }));
        res = await csrfFetch(`/api/types/${entity!.id}/full`, {
          method: "PUT",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            name: name.trim(),
            comment: comment.trim() || undefined,
            duration: duration.trim() || undefined,
            diagnosis: diagnosis.trim() || undefined,
            eventTypeId: entity!.eventTypeId ?? null,
            parentTypeId: entity!.superdivisionId ?? null,
            systemIds: selectedSystems,
            commonPathogens: selectedPathogens.map((p) => ({ id: p.id })),
            treatments: existingTreatments,
          }),
        });
      } else {
        // add-subtype
        res = await csrfFetch("/api/types/full", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            name: name.trim(),
            comment: comment.trim() || undefined,
            duration: duration.trim() || undefined,
            diagnosis: diagnosis.trim() || undefined,
            eventTypeId: parent!.eventTypeId ?? null,
            parentTypeId: parent!.id,
            systemIds: selectedSystems,
            commonPathogens: selectedPathogens.map((p) => ({ id: p.id })),
            treatments: [],
          }),
        });
      }

      if (!res!.ok) {
        const err = await res!.json().catch(() => ({}));
        throw new Error(err.message || err.error || `Failed to ${isEdit(mode) ? "update" : "create"} entity.`);
      }

      // For add-entity: navigate if user selected a different system
      if (mode === "add-entity" && props.selectedSystemId !== null) {
        const currentSystemIncluded = selectedSystems.includes(
          props.selectedSystemId,
        );
        if (!currentSystemIncluded && selectedSystems.length > 0) {
          router.push(
            `/entity/${selectedSystems[0]}?type=${props.eventTypeId}`,
          );
        }
      }

      onSaved();
      closeWithAnimation();
    } catch (err) {
      setError(err instanceof Error ? err.message : String(err));
      setIsSubmitting(false);
    }
  };

  // ── Title ───────────────────────────────────────────────────────────────────
  const title = (() => {
    switch (mode) {
      case "add-entity":
        return `Add ${props.eventTypeId === 1 ? "Prophylaxis" : "Therapy"}`;
      case "edit-entity":
        return "Edit Entity";
      case "add-subtype":
        return "Add Sub-type";
      case "edit-subtype":
        return "Edit Sub-type";
    }
  })();

  const subtitle = (() => {
    if (mode === "add-subtype") return `under \u201c${parent!.name}\u201d`;
    if (mode === "edit-subtype") return `\u201c${entity!.name}\u201d`;
    return null;
  })();

  // ── Render ──────────────────────────────────────────────────────────────────
  return (
    <>
      <div
        className={`${shared.variables} ${style.modalOverlay} ${isClosing ? style.modalOverlayLeave : ""}`}
        onClick={closeWithAnimation}
      >
        <div
          className={`${style.modalBox} ${isClosing ? style.modalBoxLeave : ""}`}
          onClick={(e) => e.stopPropagation()}
        >
          {/* Header */}
          <div className={style.modalHeader}>
            <h2 className={style.modalTitle}>
              {title}{" "}
              {subtitle && (
                <span className={style.modalTitleSubtitle}>{subtitle}</span>
              )}
            </h2>
            <button
              className={style.modalClose}
              onClick={closeWithAnimation}
              type="button"
            >
              &times;
            </button>
          </div>

          {/* Content */}
          <div className={style.modalContent}>
            <form id="actionEntityForm" onSubmit={handleSubmit} noValidate>
              <div className={style.modalFormGrid}>
                {/* Name */}
                <div className={`${shared.formGroup} ${style.formGroupFull}`}>
                  <label className={shared.label}>Name *</label>
                  <input
                    className={shared.input}
                    placeholder={
                      isSubtype(mode)
                        ? "e.g. Atypical Pneumonia"
                        : "e.g. Penicillin prophylaxis"
                    }
                    value={name}
                    onChange={(e) => {
                      setName(e.target.value);
                      setError("");
                    }}
                  />
                </div>

                {/* Duration */}
                <div className={shared.formGroup}>
                  <label className={shared.label}>Duration</label>
                  <input
                    className={shared.input}
                    placeholder="e.g. 7-10 days"
                    value={duration}
                    onChange={(e) => setDuration(e.target.value)}
                  />
                </div>

                {/* Event type (edit-entity only) */}
                {showEventTypeSelect(mode) && (
                  <div className={shared.formGroup}>
                    <label className={shared.label}>Type</label>
                    <select
                      className={shared.select}
                      value={eventTypeId}
                      onChange={(e) => setEventTypeId(Number(e.target.value))}
                    >
                      <option value={1}>Prophylaxis</option>
                      <option value={2}>Therapy</option>
                    </select>
                  </div>
                )}

                {/* Diagnosis */}
                <div className={`${shared.formGroup} ${style.formGroupFull}`}>
                  <label className={shared.label}>Diagnosis</label>
                  <textarea
                    className={shared.textarea}
                    placeholder="Clinical diagnosis…"
                    value={diagnosis}
                    onChange={(e) => setDiagnosis(e.target.value)}
                  />
                </div>

                {/* Comment */}
                <div className={`${shared.formGroup} ${style.formGroupFull}`}>
                  <label className={shared.label}>Comment</label>
                  <textarea
                    className={shared.textarea}
                    placeholder="Optional notes…"
                    value={comment}
                    onChange={(e) => setComment(e.target.value)}
                  />
                </div>
              </div>

              {/* ── Pathogens ── */}
              <div className={shared.formGroup}>
                <label className={shared.label}>Common Pathogens</label>
                <div
                  ref={pathogenComboboxRef}
                  className={style.pathogenCombobox}
                >
                  {selectedPathogens.length > 0 && (
                    <div className={`${style.chips} ${style.chipsWithMargin}`}>
                      {selectedPathogens.map((p) => (
                        <button
                          key={p.id}
                          type="button"
                          className={style.chipBtn}
                          onClick={() => togglePathogen(p)}
                        >
                          {p.name} &times;
                        </button>
                      ))}
                    </div>
                  )}
                  <input
                    className={shared.input}
                    placeholder="Search pathogens…"
                    value={pathogenSearch}
                    autoComplete="off"
                    onChange={(e) => {
                      setPathogenSearch(e.target.value);
                      setPathogenDropdownOpen(true);
                    }}
                    onFocus={() => setPathogenDropdownOpen(true)}
                  />
                  {pathogenDropdownOpen && (
                    <div className={style.aiDropdown}>
                      {pathogensToShow.length === 0 ? (
                        <div className={style.aiDropdownHint}>
                          {pathogenSearch
                            ? `No results for "${pathogenSearch}"`
                            : "Type to search…"}
                        </div>
                      ) : (
                        pathogensToShow.map((p) => (
                          <button
                            key={p.id}
                            type="button"
                            className={style.aiDropdownItem}
                            onMouseDown={(e) => {
                              e.preventDefault();
                              togglePathogen(p);
                            }}
                          >
                            {p.name}
                          </button>
                        ))
                      )}

                      <button
                        type="button"
                        className={`${style.aiDropdownItem} ${style.dropdownItemBordered}`}
                        onMouseDown={() => {
                          setPathogenDropdownOpen(false);
                          setAddPathogenOpen(true);
                        }}
                      >
                        + Create new pathogen
                      </button>
                    </div>
                  )}
                </div>
              </div>

              {/* ── Systems ── */}
              <div className={shared.formGroup}>
                <label className={shared.label}>
                  Systems
                  {isSubtype(mode) && (
                    <span className={style.systemsNote}>
                      {" "}
                      (can only belong to parent&apos;s systems)
                    </span>
                  )}
                </label>
                {availableSystems.length === 0 ? (
                  <span className={style.loadingHint}>
                    {allSystems === undefined
                      ? "Loading…"
                      : "No systems available."}
                  </span>
                ) : (
                  <div className={style.checkList}>
                    {availableSystems.map((s) => (
                      <label key={s.id} className={style.checkItem}>
                        <input
                          type="checkbox"
                          checked={selectedSystems.includes(s.id)}
                          onChange={() => toggleSystem(s.id)}
                        />
                        {s.name}
                      </label>
                    ))}
                  </div>
                )}
              </div>

            </form>
          </div>

          {/* Footer */}
          <div className={style.modalFooter}>
            {error && <p className={style.errorText}>{error}</p>}
            <div className={style.modalFooterActions}>
              <button
                type="button"
                className={style.modalCancelBtn}
                onClick={onClose}
              >
                Cancel
              </button>
              <button
                type="submit"
                form="actionEntityForm"
                className={style.modalSubmitBtn}
                disabled={isSubmitting}
              >
                {isSubmitting ? "Saving…" : "Save"}
              </button>
            </div>
          </div>
        </div>
      </div>

      <AddPathogenModal
        isOpen={addPathogenOpen}
        onClose={() => setAddPathogenOpen(false)}
        mutatePathogens={mutatePathogens}
        csrfFetch={csrfFetch}
        initialName={pathogenSearch}
      />
    </>
  );
}
