"use client";

import style from "@/styles/antiInfectiveDetail.module.css";
import shared from "@/styles/antiInfectives.shared.module.css";
import Link from "next/link";
import { useParams, useSearchParams } from "next/navigation";
import { useState, useEffect } from "react";
import useSWR from "swr";
import { useSWRFetcher } from "@/app/api/useSWRFetcher";
import { useFetchWithCsrf, getApiError } from "@/app/api/fetchWithCsrf";
import { useUser } from "@/app/_context/UserContext";
import { AntiInfective, AntiInfectiveDTO } from "@/app/_types/anti-infectives";
import DrugForm from "@/app/_components/anti-infectives/DrugForm";
import { usePageTransition } from "@/app/_lib/usePageTransition";

export default function AntiInfectiveDetails() {
  const { id } = useParams();
  const searchParams = useSearchParams();
  const { isLeaving, navigateWithTransition, handleLinkClickCapture } =
    usePageTransition(200);
  const fetchWithCsrf = useFetchWithCsrf();
  const fetcher = useSWRFetcher();
  const { hasPermission } = useUser();
  const canUpdate = hasPermission("ANTI_INFECTIVES_UPDATE");
  const canDelete = hasPermission("ANTI_INFECTIVES_DELETE");

  const [isEditing, setIsEditing] = useState(false);

  const fromSystem = searchParams.get("fromSystem");
  const fromSystemName = searchParams.get("fromSystemName");
  const fromTherapyId = searchParams.get("fromTherapyId");
  const fromEntityName = searchParams.get("fromEntityName");
  const hasEntityContext = Boolean(fromSystem && fromTherapyId);
  const backHref = hasEntityContext
    ? `/entity/${fromSystem}/${fromTherapyId}`
    : "/anti_infectives";

  const {
    data: drug,
    error,
    isLoading,
    mutate,
  } = useSWR<AntiInfective>(id ? `/api/anti_infectives/${id}` : null, fetcher);

  useEffect(() => {
    if (error) {
      console.error("Failed to fetch drug details", error);
    }
  }, [error]);

  const handleUpdate = async (formData: AntiInfectiveDTO) => {
    try {
      const res = await fetchWithCsrf(`/api/anti_infectives/${id}/full`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(formData),
      });

      if (!res.ok) {
        throw new Error(await getApiError(res, "Update failed"));
      }

      await mutate();
      setIsEditing(false);
    } catch (e) {
      console.error("Error updating drug:", e);
      throw e;
    }
  };

  const handleDelete = async () => {
    try {
      const res = await fetchWithCsrf(`/api/anti_infectives/${id}`, {
        method: "DELETE",
      });

      if (!res.ok) {
        throw new Error(await getApiError(res, "Delete failed"));
      }

      navigateWithTransition(backHref);
    } catch (e) {
      console.error("Error deleting drug:", e);
      throw e;
    }
  };

  if (isLoading)
    return (
      <div
        className={`${shared.variables} ${shared.container} ${style.pageEnter}`}
      >
        Loading details...
      </div>
    );
  if (error || !drug)
    return (
      <div
        className={`${shared.variables} ${shared.container} ${style.pageEnter}`}
      >
        Drug not found.
      </div>
    );

  return (
    <div
      className={`${shared.variables} ${style.detailContainer} ${style.pageEnter} ${isLeaving ? style.pageLeave : ""}`}
      onClickCapture={handleLinkClickCapture}
    >
      <nav className={style.breadcrumb}>
        <Link href="/" className={shared.btnGhost}>
          Home
        </Link>
        {" / "}
        {hasEntityContext ? (
          <>
            <Link href={`/entity/${fromSystem}`} className={shared.btnGhost}>
              {fromSystemName ?? `System ${fromSystem}`}
            </Link>
            {" / "}
            <Link href={backHref} className={shared.btnGhost}>
              {fromEntityName ?? `Entity ${fromTherapyId}`}
            </Link>
            {" / "}
          </>
        ) : (
          <>
            <Link href="/anti_infectives" className={shared.btnGhost}>
              Anti-Infectives
            </Link>
            {" / "}
          </>
        )}
        <span className={style.breadcrumbCurrent}>
          {drug.activeIngredient || String(id)}
        </span>
      </nav>

      <div className={style.backButton}>
        <Link
          className={`${shared.btn} ${shared.btnSecondary}`}
          href={backHref}
        >
          {hasEntityContext ? "\u2190 Back to Entity" : "\u2190 Back to List"}
        </Link>
      </div>

      <div className={style.headerRow}>
        <h1 className={style.bigTitle}>{drug.activeIngredient || "Unknown"}</h1>
        {canUpdate && (
          <button
            className={`${shared.btn} ${shared.btnPrimary}`}
            onClick={() => setIsEditing(true)}
          >
            Edit Drug
          </button>
        )}
      </div>

      <div className={style.preparationList}>
        {drug.unitDoses && drug.unitDoses.length > 0 ? (
          drug.unitDoses.map((dose, index) => (
            <div key={dose.id || index} className={shared.card}>
              <div className={style.prepHeader}>
                <div className={style.titleGroup}>
                  <h3 className={style.prepName}>
                    {dose.name || "Unnamed Preparation"}
                  </h3>
                  {dose.categoryRestrictor && (
                    <span
                      className={style.restrictorBadge}
                      style={{
                        backgroundColor:
                          dose.categoryRestrictor.color || "#e2e8f0",
                        color: "#fff",
                        textShadow: "0 1px 2px rgba(0,0,0,0.2)",
                      }}
                    >
                      {dose.categoryRestrictor.name}
                    </span>
                  )}
                </div>
                <div className={style.routesContainer}>
                  {dose.routes?.map((route) => (
                    <span key={route.id} className={style.routeBadge}>
                      {route.name}
                    </span>
                  ))}
                </div>
              </div>
              <div className={style.dosageGrid}>
                <div className={style.dosageItem}>
                  <span className={style.label}>Standard Dose</span>
                  <span className={style.value}>{dose.adultDose || "-"}</span>
                </div>
                <div className={style.dosageItem}>
                  <span className={style.label}>High Dose</span>
                  <span className={style.value}>{dose.highDose || "-"}</span>
                </div>

                {dose.comment && (
                  <div className={style.notesItem}>
                    <span className={style.label}>Notes</span>
                    <p style={{ margin: 0 }}>{dose.comment}</p>
                  </div>
                )}
              </div>
            </div>
          ))
        ) : (
          <div className={style.noData}>No preparations added yet.</div>
        )}
      </div>

      {isEditing && (
        <DrugForm
          initialValues={drug}
          onSubmit={handleUpdate}
          onDelete={canDelete ? handleDelete : undefined}
          onClose={() => setIsEditing(false)}
        />
      )}
    </div>
  );
}
