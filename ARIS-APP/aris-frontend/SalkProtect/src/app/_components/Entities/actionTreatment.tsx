"use client";

import { FormEvent, useEffect, useRef, useState } from "react";
import useSWR from "swr";
import style from "@/styles/entity.module.css";
import shared from "@/styles/antiInfectives.shared.module.css";
import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";
import { useSWRFetcher } from "@/app/api/useSWRFetcher";
import { EntityDetail, Treatment } from "@/app/_types/entities";
import { PagedResponse } from "@/app/_types/pagination";

interface AntiInfectiveOption {
  id: number;
  activeIngredient: string;
}

interface MedDoseInput {
  id?: number;
  antiInfectivesId: number | null;
  dose: string;
  rank: number;
  comment: string;
  search: string;
  dropdownOpen: boolean;
}

interface MedFieldErrors {
  antiInfective?: string;
  dose?: string;
}

interface FieldErrors {
  rank?: string;
  meds: MedFieldErrors[];
}

interface AddProps {
  mode: "add";
  typeId: number;
  eventTypeId: number | null | undefined;
  nextRank: number;
  onClose: () => void;
  onSaved: () => void;
}

interface EditProps {
  mode: "edit";
  treatment: Treatment;
  onClose: () => void;
  onSaved: () => void;
}

type Props = AddProps | EditProps;

const emptyMed = (rank = 1): MedDoseInput => ({
  antiInfectivesId: null,
  dose: "",
  rank,
  comment: "",
  search: "",
  dropdownOpen: false,
});

export default function ActionTreatment(props: Props) {
  const { mode, onClose, onSaved } = props;
  const csrfFetch = useFetchWithCsrf();
  const fetcher = useSWRFetcher();

  const initialMeds: MedDoseInput[] =
    mode === "edit"
      ? [...(props.treatment.medDoses ?? [])]
          .sort((a, b) => a.rank - b.rank)
          .map((m) => ({
            id: m.id,
            antiInfectivesId: m.antiInfectiveId,
            dose: m.dose,
            rank: m.rank,
            comment: m.comment ?? "",
            search: `#${m.antiInfectiveId}`,
            dropdownOpen: false,
          }))
      : [emptyMed()];

  const [rank, setRank] = useState(
    mode === "edit" ? String(props.treatment.rank) : String(props.nextRank),
  );
  const [comment, setComment] = useState(
    mode === "edit" ? (props.treatment.comment ?? "") : "",
  );
  const [medDoses, setMedDoses] = useState<MedDoseInput[]>(initialMeds);
  const [fieldErrors, setFieldErrors] = useState<FieldErrors>({
    meds: initialMeds.map(() => ({})),
  });
  const [apiError, setApiError] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isClosing, setIsClosing] = useState(false);

  const rowRefs = useRef<(HTMLDivElement | null)[]>([]);

  const closeWithAnimation = () => {
    if (isClosing) return;
    setIsClosing(true);
    window.setTimeout(() => {
      onClose();
    }, 220);
  };

  useEffect(() => {
    document.body.style.overflow = "hidden";
    return () => {
      document.body.style.overflow = "";
    };
  }, []);

  // Fetch parent type so we can PUT the full entity on edit
  const { data: parentType } = useSWR<EntityDetail>(
    mode === "edit" ? `/api/types/${props.treatment.typeId}` : null,
    fetcher,
  );

  // Fetch display names for pre-existing anti-infectives (edit mode only)
  useEffect(() => {
    if (mode !== "edit") return;
    props.treatment.medDoses?.forEach(async (m, i) => {
      try {
        const res = await csrfFetch(
          `/api/anti_infectives/${m.antiInfectiveId}`,
        );
        if (res.ok) {
          const ai: AntiInfectiveOption = await res.json();
          setMedDoses((prev) =>
            prev.map((d, di) =>
              di === i ? { ...d, search: ai.activeIngredient } : d,
            ),
          );
        }
      } catch {
        // keep "#id" placeholder
      }
    });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // Debounce per-row searches for the active dropdown
  const [debouncedSearches, setDebouncedSearches] = useState<string[]>(
    initialMeds.map(() => ""),
  );
  useEffect(() => {
    const timers = medDoses.map((d, i) =>
      setTimeout(() => {
        setDebouncedSearches((prev) => {
          const next = [...prev];
          next[i] = d.search;
          return next;
        });
      }, 300),
    );
    return () => timers.forEach(clearTimeout);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [medDoses.map((d) => d.search).join("|")]);

  const activeRowIndex = medDoses.findIndex((d) => d.dropdownOpen);
  const activeSearch =
    activeRowIndex >= 0 ? (debouncedSearches[activeRowIndex] ?? "") : "";

  const { data: aiPage } = useSWR<PagedResponse<AntiInfectiveOption>>(
    activeRowIndex >= 0
      ? [
          "/api/anti_infectives/search/page",
          {
            page: 0,
            size: 15,
            sortBy: "activeIngredient",
            ascending: true,
            activeIngredient: activeSearch,
          },
        ]
      : null,
    fetcher,
  );
  const aiOptions = aiPage?.content ?? [];

  // Click-outside closes dropdowns
  useEffect(() => {
    const handler = (e: MouseEvent) => {
      setMedDoses((prev) =>
        prev.map((d, i) => {
          const ref = rowRefs.current[i];
          if (ref && !ref.contains(e.target as Node))
            return { ...d, dropdownOpen: false };
          return d;
        }),
      );
    };
    document.addEventListener("mousedown", handler);
    return () => document.removeEventListener("mousedown", handler);
  }, []);

  const addMedDose = () => {
    setMedDoses((prev) => [emptyMed(1), ...prev]);
    setDebouncedSearches((prev) => ["", ...prev]);
    setFieldErrors((prev) => ({ ...prev, meds: [{}, ...prev.meds] }));
  };

  const removeMedDose = (index: number) => {
    setMedDoses((prev) =>
      prev.filter((_, i) => i !== index).map((d, i) => ({ ...d, rank: i + 1 })),
    );
    setDebouncedSearches((prev) => prev.filter((_, i) => i !== index));
    setFieldErrors((prev) => ({
      ...prev,
      meds: prev.meds.filter((_, i) => i !== index),
    }));
  };

  const updateMedDose = (index: number, fields: Partial<MedDoseInput>) =>
    setMedDoses((prev) =>
      prev.map((d, i) => (i === index ? { ...d, ...fields } : d)),
    );

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();

    const rankNum = parseInt(rank);
    const newErrors: FieldErrors = { meds: medDoses.map(() => ({})) };
    let hasError = false;

    if (isNaN(rankNum) || rankNum < 1) {
      newErrors.rank = "Must be a positive number.";
      hasError = true;
    } else if (mode === "add" && rankNum > props.nextRank) {
      newErrors.rank = `Rank must be between 1 and ${props.nextRank} — no gaps allowed.`;
      hasError = true;
    }
    for (let i = 0; i < medDoses.length; i++) {
      if (!medDoses[i].antiInfectivesId) {
        newErrors.meds[i].antiInfective = "Please select an anti-infective.";
        hasError = true;
      }
      if (!medDoses[i].dose.trim()) {
        newErrors.meds[i].dose = "Please enter a dose.";
        hasError = true;
      }
    }
    if (hasError) {
      setFieldErrors(newErrors);
      return;
    }

    const medRanksSorted = [...medDoses.map((d) => d.rank)].sort(
      (a, b) => a - b,
    );
    if (medRanksSorted.some((r, i) => r !== i + 1)) {
      setApiError(
        "Medication ranks must be consecutive with no gaps (1, 2, 3…).",
      );
      return;
    }

    setApiError("");
    setIsSubmitting(true);
    try {
      let res: Response;
      if (mode === "edit") {
        if (!parentType) {
          setApiError("Parent type data not loaded yet, please try again.");
          setIsSubmitting(false);
          return;
        }
        const updatedTreatments = (parentType.treatments ?? []).map((t) =>
          t.id === props.treatment.id
            ? {
                id: t.id,
                rank: rankNum,
                comment: comment.trim() || undefined,
                medDoses: medDoses.map((d) => ({
                  ...(d.id !== undefined ? { id: d.id } : {}),
                  antiInfectivesId: d.antiInfectivesId,
                  dose: d.dose.trim(),
                  rank: d.rank,
                  comment: d.comment.trim() || undefined,
                })),
              }
            : {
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
              },
        );
        res = await csrfFetch(`/api/types/${props.treatment.typeId}/full`, {
          method: "PUT",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            name: parentType.name,
            comment: parentType.comment,
            duration: parentType.duration,
            eventTypeId: parentType.eventTypeId ?? null,
            parentTypeId: parentType.superdivisionId ?? null,
            systemIds: parentType.systemIds,
            commonPathogens: (parentType.commonPathogenIds ?? []).map((id) => ({
              id,
            })),
            treatments: updatedTreatments,
          }),
        });
      } else {
        res = await csrfFetch("/api/treatments/full", {
          method: "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({
            typeId: props.typeId,
            eventTypeId: props.eventTypeId ?? undefined,
            rank: rankNum,
            comment: comment.trim() || undefined,
            medDoses: medDoses.map((d) => ({
              antiInfectivesId: d.antiInfectivesId,
              dose: d.dose.trim(),
              rank: d.rank,
              comment: d.comment.trim() || undefined,
            })),
          }),
        });
      }
      if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        throw new Error(err.message || err.error || `Failed to ${mode === "edit" ? "update" : "create"} treatment.`);
      }
      onSaved();
      closeWithAnimation();
    } catch (err) {
      setApiError(err instanceof Error ? err.message : String(err));
      setIsSubmitting(false);
    }
  };

  return (
    <div
      className={`${shared.variables} ${style.modalOverlay} ${isClosing ? style.modalOverlayLeave : ""}`}
      onClick={closeWithAnimation}
    >
      <div
        className={`${style.modalBox} ${isClosing ? style.modalBoxLeave : ""}`}
        onClick={(e) => e.stopPropagation()}
      >
        <div className={style.modalHeader}>
          <h2 className={style.modalTitle}>
            {mode === "edit" ? "Edit Treatment" : "Add Treatment"}
          </h2>
          <button
            className={style.modalClose}
            onClick={closeWithAnimation}
            type="button"
          >
            &times;
          </button>
        </div>

        <div className={style.modalContent}>
          <form id="treatmentModalForm" onSubmit={handleSubmit} noValidate>
            {/* Rank + Comment */}
            <div className={style.modalFormGrid}>
              <div className={shared.formGroup}>
                <label className={shared.label}>Rank</label>
                <input
                  type="number"
                  min={1}
                  max={mode === "add" ? props.nextRank : undefined}
                  className={shared.input}
                  style={
                    fieldErrors.rank ? { borderColor: "var(--danger)" } : {}
                  }
                  value={rank}
                  onChange={(e) => {
                    setRank(e.target.value);
                    setFieldErrors((prev) => ({ ...prev, rank: undefined }));
                  }}
                />
                {fieldErrors.rank && (
                  <span className={style.fieldErrorText}>
                    {fieldErrors.rank}
                  </span>
                )}
              </div>
              <div className={shared.formGroup}>
                <label className={shared.label}>Comment</label>
                <input
                  className={shared.input}
                  placeholder="e.g. First-line therapy"
                  value={comment}
                  onChange={(e) => setComment(e.target.value)}
                />
              </div>
            </div>

            {/* Medications */}
            <div className={style.medSection}>
              <div className={style.medSectionHeader}>
                <h3 className={style.medSectionTitle}>Medications</h3>
                <button
                  type="button"
                  className={style.addMedBtn}
                  onClick={addMedDose}
                >
                  + Add Medication
                </button>
              </div>

              {medDoses.map((d, i) => (
                <div key={i} className={style.medRow}>
                  <div className={style.medRowHeader}>
                    <div className={style.medRankInline}>
                      <span className={style.medRankInlineLabel}>Rank</span>
                      <input
                        type="number"
                        min={1}
                        max={medDoses.length}
                        className={`${shared.input} ${style.rankInput}`}
                        value={d.rank}
                        onChange={(e) =>
                          updateMedDose(i, {
                            rank: parseInt(e.target.value) || 1,
                          })
                        }
                      />
                    </div>
                    {medDoses.length > 1 && (
                      <button
                        type="button"
                        className={style.removeMedBtn}
                        onClick={() => removeMedDose(i)}
                      >
                        Remove
                      </button>
                    )}
                  </div>

                  <div className={style.medRowGrid}>
                    {/* Anti-infective combobox */}
                    <div
                      className={`${shared.formGroup} ${style.formGroupFull} ${style.pathogenCombobox}`}
                      ref={(el) => {
                        rowRefs.current[i] = el;
                      }}
                    >
                      <label className={shared.label}>Anti-infective</label>
                      <input
                        className={shared.input}
                        style={
                          fieldErrors.meds[i]?.antiInfective
                            ? { borderColor: "var(--danger)" }
                            : {}
                        }
                        placeholder="Search anti-infectives…"
                        value={d.search}
                        autoComplete="off"
                        onChange={(e) => {
                          updateMedDose(i, {
                            search: e.target.value,
                            antiInfectivesId: null,
                            dropdownOpen: true,
                          });
                          setFieldErrors((prev) => {
                            const meds = [...prev.meds];
                            meds[i] = { ...meds[i], antiInfective: undefined };
                            return { ...prev, meds };
                          });
                        }}
                        onFocus={() => updateMedDose(i, { dropdownOpen: true })}
                      />
                      {fieldErrors.meds[i]?.antiInfective && (
                        <span className={style.fieldErrorText}>
                          {fieldErrors.meds[i].antiInfective}
                        </span>
                      )}
                      {d.dropdownOpen && (
                        <div className={style.aiDropdown}>
                          {aiOptions.length === 0 ? (
                            <div className={style.aiDropdownHint}>
                              {d.search
                                ? `No results for "${d.search}"`
                                : "Type to search…"}
                            </div>
                          ) : (
                            aiOptions.map((ai) => (
                              <button
                                key={ai.id}
                                type="button"
                                className={style.aiDropdownItem}
                                onMouseDown={(e) => {
                                  e.preventDefault();
                                  updateMedDose(i, {
                                    antiInfectivesId: ai.id,
                                    search: ai.activeIngredient,
                                    dropdownOpen: false,
                                  });
                                  setFieldErrors((prev) => {
                                    const meds = [...prev.meds];
                                    meds[i] = {
                                      ...meds[i],
                                      antiInfective: undefined,
                                    };
                                    return { ...prev, meds };
                                  });
                                }}
                              >
                                {ai.activeIngredient}
                              </button>
                            ))
                          )}
                        </div>
                      )}
                    </div>

                    {/* Dose */}
                    <div className={shared.formGroup}>
                      <label className={shared.label}>Dose</label>
                      <input
                        className={shared.input}
                        style={
                          fieldErrors.meds[i]?.dose
                            ? { borderColor: "var(--danger)" }
                            : {}
                        }
                        placeholder="e.g. 500mg"
                        value={d.dose}
                        onChange={(e) => {
                          updateMedDose(i, { dose: e.target.value });
                          setFieldErrors((prev) => {
                            const meds = [...prev.meds];
                            meds[i] = { ...meds[i], dose: undefined };
                            return { ...prev, meds };
                          });
                        }}
                      />
                      {fieldErrors.meds[i]?.dose && (
                        <span className={style.fieldErrorText}>
                          {fieldErrors.meds[i].dose}
                        </span>
                      )}
                    </div>

                    {/* Comment */}
                    <div className={shared.formGroup}>
                      <label className={shared.label}>Comment</label>
                      <input
                        className={shared.input}
                        placeholder="e.g. Twice daily"
                        value={d.comment}
                        onChange={(e) =>
                          updateMedDose(i, { comment: e.target.value })
                        }
                      />
                    </div>
                  </div>
                </div>
              ))}
            </div>

            {apiError && <p className={style.errorText}>{apiError}</p>}
          </form>
        </div>

        <div className={style.modalFooter}>
          <button
            type="button"
            className={style.modalCancelBtn}
            onClick={onClose}
          >
            Cancel
          </button>
          <button
            type="submit"
            form="treatmentModalForm"
            className={style.modalSubmitBtn}
            disabled={isSubmitting}
          >
            {isSubmitting ? "Saving…" : "Save"}
          </button>
        </div>
      </div>
    </div>
  );
}
