"use client";

import { useState, useEffect, FormEvent } from "react";
import useSWR from "swr";
import {
  AntiInfectiveDTO,
  UnitDose,
  Route,
  CategoryRestrictor,
  AntiInfective,
} from "@/app/_types/anti-infectives";
import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";
import style from "@/styles/drugForm.module.css";
import shared from "@/styles/antiInfectives.shared.module.css";

interface Props {
  initialValues?: AntiInfective | AntiInfectiveDTO;
  onSubmit: (data: AntiInfectiveDTO) => Promise<void>;
  onClose: () => void;
  onDelete?: () => Promise<void>;
}

export default function DrugForm({
  initialValues,
  onSubmit,
  onClose,
  onDelete,
}: Props) {
  const fetchWithCsrf = useFetchWithCsrf();

  const [activeIngredient, setActiveIngredient] = useState(
    initialValues?.activeIngredient || "",
  );
  const [unitDoses, setUnitDoses] = useState<UnitDose[]>(() => {
    if (initialValues?.unitDoses && initialValues.unitDoses.length > 0) {
      return initialValues.unitDoses.map((d) => {
        let safeRestrictorId = 0;
        if (d.categoryRestrictor) {
          safeRestrictorId = d.categoryRestrictor.id;
        } else if (typeof d.categoryRestrictorId === "number") {
          safeRestrictorId = d.categoryRestrictorId;
        }
        return {
          ...d,
          categoryRestrictorId: safeRestrictorId,
          routes: d.routes || [],
          routeIds: d.routes?.map((r) => r.id) || d.routeIds || [],
        };
      });
    }
    return [
      {
        name: "",
        adultDose: "",
        highDose: "",
        comment: "",
        routes: [],
        categoryRestrictorId: 0,
      },
    ];
  });
  const [collapsedDoses, setCollapsedDoses] = useState<boolean[]>(() => {
    if (initialValues?.unitDoses && initialValues.unitDoses.length > 0) {
      return initialValues.unitDoses.map(() => true);
    }
    return [false];
  });
  const [errorMsg, setErrorMsg] = useState<string>("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isClosing, setIsClosing] = useState(false);

  const { data: availableRoutes } = useSWR<Route[]>(
    "/api/routes",
    async (url: string) => (await fetchWithCsrf(url)).json(),
  );

  const { data: restrictors } = useSWR<CategoryRestrictor[]>(
    "/api/categoryrestrictors",
    async (url: string) => (await fetchWithCsrf(url)).json(),
  );

  // Effect to ensure valid CategoryRestrictor is selected when data loads
  useEffect(() => {
    if (restrictors && restrictors.length > 0) {
      const firstId = restrictors[0].id;

      setUnitDoses((prevDoses) =>
        prevDoses.map((dose) => {
          // If the dose has ID 0 (unselected/null), default it to the first available restrictor
          if (!dose.categoryRestrictorId || dose.categoryRestrictorId === 0) {
            return { ...dose, categoryRestrictorId: firstId };
          }
          return dose;
        }),
      );
    }
  }, [restrictors]);

  useEffect(() => {
    document.body.style.overflowY = "hidden";
    return () => {
      document.body.style.overflowY = "unset";
    };
  }, []);

  const closeWithAnimation = () => {
    if (isClosing) return;
    setIsClosing(true);
    window.setTimeout(() => {
      onClose();
    }, 220);
  };

  const handleAddDose = () => {
    const defaultRestrictorId =
      restrictors && restrictors.length > 0 ? restrictors[0].id : 0;

    setUnitDoses([
      {
        name: "",
        adultDose: "",
        highDose: "",
        comment: "",
        routes: [],
        categoryRestrictorId: defaultRestrictorId,
      },
      ...unitDoses,
    ]);
    setCollapsedDoses([false, ...collapsedDoses]);
  };

  const handleRemoveDose = (index: number) => {
    setUnitDoses(unitDoses.filter((_, i) => i !== index));
    setCollapsedDoses(collapsedDoses.filter((_, i) => i !== index));
  };

  const toggleCollapse = (index: number) => {
    setCollapsedDoses((prev) => prev.map((c, i) => (i === index ? !c : c)));
  };

  const updateDose = (index: number, fields: Partial<UnitDose>) => {
    const updated = [...unitDoses];
    updated[index] = { ...updated[index], ...fields };
    setUnitDoses(updated);
  };

  const toggleRouteForDose = (doseIndex: number, route: Route) => {
    const currentRoutes = unitDoses[doseIndex].routes || [];
    const exists = currentRoutes.find((r) => r.id === route.id);

    let newRoutes;
    if (exists) {
      newRoutes = currentRoutes.filter((r) => r.id !== route.id);
    } else {
      newRoutes = [...currentRoutes, route];
    }
    updateDose(doseIndex, { routes: newRoutes });
  };

  const getRestrictorColor = (id?: number | null) => {
    if (!id || id === 0) return "var(--border-color)";
    const r = restrictors?.find((res) => res.id === id);
    return r?.color || "var(--border-color)";
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();

    if (!activeIngredient.trim()) {
      setErrorMsg("Active ingredient name is required");
      return;
    }

    if (isSubmitting) return;
    setIsSubmitting(true);

    try {
      const formattedDoses = unitDoses.map((d) => ({
        ...d,
        categoryRestrictorId: d.categoryRestrictorId,
        routeIds: d.routes?.map((r) => r.id) || [],
      }));

      await onSubmit({
        activeIngredient,
        unitDoses: formattedDoses,
      });
    } catch (err: unknown) {
      setErrorMsg(
        (err instanceof Error ? err.message : null) || "An error occurred",
      );
      setIsSubmitting(false);
    }
  };

  const handleDelete = async () => {
    if (!onDelete) return;
    if (!confirm("Delete this Anti-Infective?")) return;

    setIsSubmitting(true);
    try {
      await onDelete();
    } catch (err: unknown) {
      setErrorMsg(
        (err instanceof Error ? err.message : null) || "Delete failed",
      );
      setIsSubmitting(false);
    }
  };

  return (
    <div
      className={`${shared.variables} ${style.overlay} ${isClosing ? style.overlayLeaving : ""}`}
      onClick={closeWithAnimation}
    >
      <div
        className={`${style.modal} ${isClosing ? style.modalLeaving : ""}`}
        onClick={(e) => e.stopPropagation()}
      >
        <div className={style.header}>
          <h2 className={style.title}>
            {initialValues ? "Edit Anti-Infective" : "Add New Anti-Infective"}
          </h2>
          <button
            type="button"
            className={style.closeButton}
            onClick={closeWithAnimation}
          >
            &times;
          </button>
        </div>

        <div className={style.content}>
          <form id="drugForm" onSubmit={handleSubmit}>
            <div className={style.formSection}>
              <div className={`${shared.formGroup} ${style.fullWidth}`}>
                <label className={shared.label}>Active Ingredient</label>
                <input
                  type="text"
                  className={shared.input}
                  placeholder="e.g. Ceftriaxone"
                  value={activeIngredient}
                  onChange={(e) => {
                    setActiveIngredient(e.target.value);
                    setErrorMsg("");
                  }}
                />
              </div>
            </div>

            <div className={style.fullWidth}>
              <div className={style.prepHeader}>
                <h3 className={style.subTitle}>Preparations</h3>
                <button
                  type="button"
                  className={style.addPrepButton}
                  onClick={handleAddDose}
                >
                  + Add Preparation
                </button>
              </div>

              {unitDoses.map((dose, index) => {
                const currentRestId =
                  typeof dose.categoryRestrictorId === "number" &&
                  !isNaN(dose.categoryRestrictorId) &&
                  dose.categoryRestrictorId !== 0
                    ? dose.categoryRestrictorId
                    : restrictors && restrictors.length > 0
                      ? restrictors[0].id
                      : 0;

                const borderColor = getRestrictorColor(currentRestId);

                return (
                  <div key={index} className={style.prepCard}>
                    <div className={style.prepTitleRow}>
                      <button
                        type="button"
                        className={style.collapseToggle}
                        onClick={() => toggleCollapse(index)}
                      >
                        <span className={style.collapseIcon}>
                          {collapsedDoses[index] ? "▶" : "▼"}
                        </span>
                        <span
                          className={shared.label}
                          style={{ margin: 0, cursor: "pointer" }}
                        >
                          {dose.name ? dose.name : `Preparation ${index + 1}`}
                        </span>
                      </button>
                      <button
                        type="button"
                        onClick={() => handleRemoveDose(index)}
                        className={style.removeButton}
                      >
                        Remove
                      </button>
                    </div>

                    {!collapsedDoses[index] && (
                      <div className={style.formSection}>
                        {/* Name */}
                        <div className={shared.formGroup}>
                          <label className={shared.label}>
                            Preparation Name
                          </label>
                          <input
                            className={shared.input}
                            placeholder="e.g. Injection, Tablet..."
                            value={dose.name || ""}
                            onChange={(e) =>
                              updateDose(index, { name: e.target.value })
                            }
                          />
                        </div>

                        {/* Category Restrictor Dropdown */}
                        <div className={shared.formGroup}>
                          <label className={shared.label}>
                            Category Restrictor
                          </label>
                          <select
                            className={shared.select}
                            value={currentRestId}
                            onChange={(e) => {
                              const val = Number(e.target.value);
                              if (!isNaN(val)) {
                                updateDose(index, {
                                  categoryRestrictorId: val,
                                });
                              }
                            }}
                            style={{
                              border: `2px solid ${borderColor}`,
                              backgroundColor: "#fff",
                            }}
                          >
                            {restrictors?.map((r) => {
                              const rId = r.id;
                              return (
                                <option key={`rest-${rId}`} value={rId}>
                                  {r.name}
                                </option>
                              );
                            })}
                          </select>
                        </div>

                        {/* Routes */}
                        <div
                          className={`${shared.formGroup} ${style.fullWidth}`}
                        >
                          <label className={shared.label}>
                            Routes of Administration
                          </label>
                          <div className={style.tagContainer}>
                            {availableRoutes?.map((r) => {
                              const isSelected = dose.routes?.some(
                                (dr) => dr.id === r.id,
                              );
                              return (
                                <span
                                  key={`route-${r.id}`}
                                  className={`${style.tag} ${isSelected ? style.selectedTag : style.availableTag}`}
                                  onClick={() => toggleRouteForDose(index, r)}
                                >
                                  {r.name} {isSelected ? "" : "+"}
                                </span>
                              );
                            })}
                          </div>
                        </div>

                        {/* Doses */}
                        <div className={shared.formGroup}>
                          <label className={shared.label}>Adult Dose</label>
                          <textarea
                            className={shared.textarea}
                            value={dose.adultDose || ""}
                            onChange={(e) =>
                              updateDose(index, { adultDose: e.target.value })
                            }
                          />
                        </div>

                        <div className={shared.formGroup}>
                          <label className={shared.label}>High Dose</label>
                          <textarea
                            className={shared.textarea}
                            value={dose.highDose || ""}
                            onChange={(e) =>
                              updateDose(index, { highDose: e.target.value })
                            }
                          />
                        </div>

                        {/* Comments */}
                        <div
                          className={`${shared.formGroup} ${style.fullWidth}`}
                        >
                          <label className={shared.label}>
                            Clinical Comments
                          </label>
                          <textarea
                            className={shared.textarea}
                            placeholder="Additional notes..."
                            value={dose.comment || ""}
                            onChange={(e) =>
                              updateDose(index, { comment: e.target.value })
                            }
                          />
                        </div>
                      </div>
                    )}
                  </div>
                );
              })}
            </div>

            {errorMsg && (
              <div className={`${shared.formGroup} ${style.fullWidth}`}>
                <div style={{ color: "var(--danger)", fontWeight: 600 }}>
                  {errorMsg}
                </div>
              </div>
            )}
          </form>
        </div>

        <div className={style.footer}>
          <button
            type="button"
            className={`${shared.btn} ${style.cancelButton}`}
            onClick={closeWithAnimation}
          >
            Cancel
          </button>
          <div className={style.buttonGroup}>
            {onDelete && (
              <button
                type="button"
                className={`${shared.btn} ${shared.btnDanger}`}
                onClick={handleDelete}
                disabled={isSubmitting}
              >
                Delete
              </button>
            )}
            <button
              type="submit"
              form="drugForm"
              className={`${shared.btn} ${shared.btnPrimary} ${style.saveButton}`}
              disabled={isSubmitting}
            >
              {isSubmitting ? "Saving..." : "Save Changes"}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
