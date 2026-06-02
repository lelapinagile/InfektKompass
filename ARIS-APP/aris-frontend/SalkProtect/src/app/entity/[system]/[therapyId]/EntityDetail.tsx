"use client";

import style from "@/styles/entity.module.css";
import shared from "@/styles/antiInfectives.shared.module.css";
import Link from "next/link";
import { useState } from "react";
import { useRouter } from "next/navigation";
import useSWR from "swr";
import Navbar from "@/app/_components/NavBar";
import { useSWRFetcher } from "@/app/api/useSWRFetcher";
import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";
import { useUser } from "@/app/_context/UserContext";
import {
  EntityDetail,
  EntityTree,
  ChildType,
  Treatment,
  SystemOption,
} from "@/app/_types/entities";
import ActionEntity from "@/app/_components/Entities/actionEntity";
import ActionTreatment from "@/app/_components/Entities/actionTreatment";
import ConfirmModal from "@/app/_components/ConfirmModal";
import { usePageTransition } from "@/app/_lib/usePageTransition";

type ConfirmConfig = { message: string; action: () => Promise<void> };

interface Props {
  system: string;
  therapyId: string;
}

interface PathogenOption {
  id: number;
  name: string;
}

function PathogenChip({ id, name }: { id: number; name?: string }) {
  return <span className={style.chip}>{name ?? `Pathogen #${id}`}</span>;
}

function AntiInfectiveLink({
  antiInfectiveId,
  activeIngredient,
  sourceEntity,
}: {
  antiInfectiveId: number;
  activeIngredient?: string;
  sourceEntity?: {
    system: string;
    systemName: string;
    therapyId: string;
    entityName: string;
  };
}) {
  return (
    <Link
      href={
        sourceEntity
          ? {
              pathname: `/anti_infectives/${antiInfectiveId}`,
              query: {
                fromSystem: sourceEntity.system,
                fromSystemName: sourceEntity.systemName,
                fromTherapyId: sourceEntity.therapyId,
                fromEntityName: sourceEntity.entityName,
              },
            }
          : `/anti_infectives/${antiInfectiveId}`
      }
      className={shared.btnGhost}
      onClick={(e) => e.stopPropagation()}
    >
      {activeIngredient ?? `#${antiInfectiveId}`}
    </Link>
  );
}

// ─── Individual expandable treatment card ────────────────────────────────────
function TreatmentCard({
  t,
  onEdit,
  onDelete,
  canEditTreatment,
  canDeleteTreatment,
  sourceEntity,
  antiInfectivesMap,
}: {
  t: Treatment;
  onEdit: (t: Treatment) => void;
  onDelete?: (t: Treatment) => void;
  canEditTreatment?: boolean;
  canDeleteTreatment?: boolean;
  sourceEntity?: {
    system: string;
    systemName: string;
    therapyId: string;
    entityName: string;
  };
  antiInfectivesMap: Record<number, string>;
}) {
  const [open, setOpen] = useState(false);
  return (
    <div className={style.treatmentCard}>
      <div
        className={style.treatmentHeader}
        style={{ cursor: "pointer" }}
        onClick={() => setOpen((o) => !o)}
      >
        <span className={style.subtypeToggleArrow}>{open ? "▼" : "▶"}</span>
        <span className={style.rankBadge}>#{t.rank}</span>
        {t.comment && (
          <span className={style.treatmentComment}>{t.comment}</span>
        )}
        <div
          className={style.treatmentActions}
          onClick={(e) => e.stopPropagation()}
        >
          {canEditTreatment && (
            <button className={style.editBtn} onClick={() => onEdit(t)}>
              ✎ Edit
            </button>
          )}
          {canDeleteTreatment && onDelete && (
            <button className={style.removeMedBtn} onClick={() => onDelete(t)}>
              ✕ Delete
            </button>
          )}
        </div>
      </div>

      {open &&
        (t.medDoses.length === 0 ? (
          <p className={style.emptyHint}>No medications.</p>
        ) : (
          <div className={style.medDoseWrapper}>
            <table className={style.medDoseTable}>
              <thead>
                <tr>
                  <th>Rank</th>
                  <th>Dose</th>
                  <th>Anti-infective</th>
                  <th>Comment</th>
                </tr>
              </thead>
              <tbody>
                {[...(t.medDoses ?? [])]
                  .sort((a, b) => a.rank - b.rank)
                  .map((m) => (
                    <tr key={m.id}>
                      <td>{m.rank}</td>
                      <td>
                        <strong>{m.dose}</strong>
                      </td>
                      <td>
                        <AntiInfectiveLink
                          antiInfectiveId={m.antiInfectiveId}
                          activeIngredient={antiInfectivesMap[m.antiInfectiveId]}
                          sourceEntity={sourceEntity}
                        />
                      </td>
                      <td className={style.tableCommentCell}>
                        {m.comment ?? "—"}
                      </td>
                    </tr>
                  ))}
              </tbody>
            </table>
          </div>
        ))}
    </div>
  );
}

// ─── Shared treatment list renderer ──────────────────────────────────────────
function TreatmentList({
  treatments,
  onEdit,
  onDelete,
  canEditTreatment,
  canDeleteTreatment,
  sourceEntity,
  antiInfectivesMap,
}: {
  treatments: Treatment[];
  onEdit: (t: Treatment) => void;
  onDelete?: (t: Treatment) => void;
  canEditTreatment?: boolean;
  canDeleteTreatment?: boolean;
  sourceEntity?: {
    system: string;
    systemName: string;
    therapyId: string;
    entityName: string;
  };
  antiInfectivesMap: Record<number, string>;
}) {
  if (treatments.length === 0)
    return <p className={style.emptyHint}>No treatments defined.</p>;

  return (
    <>
      {[...treatments]
        .sort((a, b) => a.rank - b.rank)
        .map((t) => (
          <TreatmentCard
            key={t.id}
            t={t}
            onEdit={onEdit}
            onDelete={onDelete}
            canEditTreatment={canEditTreatment}
            canDeleteTreatment={canDeleteTreatment}
            sourceEntity={sourceEntity}
            antiInfectivesMap={antiInfectivesMap}
          />
        ))}
    </>
  );
}

// ─── Recursive tree node (full tree, no lazy loading) ────────────────────────
function TreeNode({
  node,
  selectedId,
  onSelect,
  depth,
}: {
  node: ChildType;
  selectedId: number;
  onSelect: (id: number) => void;
  depth: number;
}) {
  const isSelected = node.id === selectedId;
  const hasChildren = node.childTypes.length > 0;
  const [expanded, setExpanded] = useState(true);
  return (
    <li className={style.treeItem}>
      <button
        className={`${style.treeNodeBtn} ${isSelected ? style.treeNodeSelected : ""}`}
        style={{ paddingLeft: `${0.75 + depth * 1.25}rem` }}
        onClick={() => onSelect(node.id)}
      >
        {hasChildren && (
          <span
            className={style.subtypeToggleArrow}
            style={{ transform: expanded ? "rotate(90deg)" : "none", transition: "transform 0.15s" }}
            onClick={(e) => { e.stopPropagation(); setExpanded((v) => !v); }}
          >▶</span>
        )}
        <span>{node.name}</span>
      </button>
      {hasChildren && expanded && (
        <ul className={style.treeList}>
          {node.childTypes.map((child) => (
            <TreeNode
              key={child.id}
              node={child}
              selectedId={selectedId}
              onSelect={onSelect}
              depth={depth + 1}
            />
          ))}
        </ul>
      )}
    </li>
  );
}

// ─── Detail panel for the selected tree node ─────────────────────────────────
function NodeDetailPanel({
  nodeId,
  rootId,
  system,
  systemsMap,
  pathogensMap,
  antiInfectivesMap,
  onTreeRefresh,
  onNodeDeleted,
}: {
  nodeId: number;
  rootId: number;
  system: string;
  systemsMap: Record<number, string>;
  pathogensMap: Record<number, string>;
  antiInfectivesMap: Record<number, string>;
  onTreeRefresh: () => void;
  onNodeDeleted: () => void;
}) {
  const fetcher = useSWRFetcher();
  const csrfFetch = useFetchWithCsrf();
  const { hasPermission } = useUser();
  const canEditType = hasPermission("TYPE_UPDATE");
  const canDeleteType = hasPermission("TYPE_DELETE");
  const canCreateTreatment = hasPermission("TREATMENT_CREATE");
  const canEditTreatment = hasPermission("TREATMENT_UPDATE");
  const canDeleteTreatment = hasPermission("TREATMENT_DELETE");

  const [addTreatment, setAddTreatment] = useState(false);
  const [editTreatment, setEditTreatment] = useState<Treatment | null>(null);
  const [editNode, setEditNode] = useState(false);
  const [confirmConfig, setConfirmConfig] = useState<ConfirmConfig | null>(
    null,
  );
  const [isConfirmLoading, setIsConfirmLoading] = useState(false);

  const { data, mutate } = useSWR<EntityDetail>(
    `/api/types/${nodeId}`,
    fetcher,
  );

  const isRoot = nodeId === rootId;

  const currentSystemName =
    system === "all"
      ? "All Systems"
      : (systemsMap[parseInt(system)] ?? `System ${system}`);

  const sourceEntity = {
    system,
    systemName: currentSystemName,
    therapyId: String(rootId),
    entityName: data?.name ?? String(nodeId),
  };

  const handleDeleteTreatment = (t: Treatment) => {
    setConfirmConfig({
      message: `Delete treatment #${t.rank}${t.comment ? ` "${t.comment}"` : ""}? This cannot be undone.`,
      action: async () => {
        await csrfFetch(`/api/treatments/${t.id}`, { method: "DELETE" });
        mutate();
      },
    });
  };

  const handleDeleteNode = () => {
    setConfirmConfig({
      message: `Delete "${data?.name ?? nodeId}"? This will permanently remove this entry and cannot be undone.`,
      action: async () => {
        await csrfFetch(`/api/types/${nodeId}`, { method: "DELETE" });
        onTreeRefresh();
        onNodeDeleted();
      },
    });
  };

  const eventTypeLabel =
    data?.eventTypeId === 1
      ? "Prophylaxis"
      : data?.eventTypeId === 2
        ? "Therapy"
        : data?.eventTypeId != null
          ? `Type ${data.eventTypeId}`
          : null;

  return (
    <div className={style.nodeDetailPanel}>
      {!data ? (
        <p className={style.emptyHint}>Loading…</p>
      ) : (
        <>
          {/* Sub-type header with edit/delete (non-root only) */}
          {!isRoot && (canEditType || canDeleteType) && (
            <div className={style.nodePanelHeader}>
              <h3 className={style.nodePanelTitle}>{data.name}</h3>
              <div className={style.headerActions}>
                {canEditType && (
                  <button
                    className={style.editBtn}
                    onClick={() => setEditNode(true)}
                  >
                    ✎ Edit
                  </button>
                )}
                {canDeleteType && (
                  <button
                    className={`${shared.btn} ${shared.btnDanger}`}
                    onClick={handleDeleteNode}
                  >
                    Delete
                  </button>
                )}
              </div>
            </div>
          )}

          {/* General section */}
          <div className={style.detailSection}>
            <h2 className={style.detailSectionTitle}>General</h2>

            {eventTypeLabel && (
              <div className={style.detailRow}>
                <span className={style.detailKey}>Type</span>
                <span className={style.detailValue}>{eventTypeLabel}</span>
              </div>
            )}
            {data.duration && (
              <div className={style.detailRow}>
                <span className={style.detailKey}>Duration</span>
                <span className={style.detailValue}>{data.duration}</span>
              </div>
            )}
            {data.diagnosis && (
              <div className={style.detailRow}>
                <span className={style.detailKey}>Diagnosis</span>
                <span className={style.detailValue}>{data.diagnosis}</span>
              </div>
            )}
            {data.comment && (
              <div className={style.detailRow}>
                <span className={style.detailKey}>Comment</span>
                <span className={style.detailValue}>{data.comment}</span>
              </div>
            )}
            {(data.commonPathogenIds ?? []).length > 0 && (
              <div className={style.detailRow}>
                <span className={style.detailKey}>Pathogens</span>
                <span className={style.detailValue}>
                  <div className={style.chips}>
                    {data.commonPathogenIds.map((id) => (
                      <PathogenChip key={id} id={id} name={pathogensMap[id]} />
                    ))}
                  </div>
                </span>
              </div>
            )}
            {(data.systemIds ?? []).length > 0 && (
              <div className={style.detailRow}>
                <span className={style.detailKey}>Systems</span>
                <span className={style.detailValue}>
                  <div className={style.chips}>
                    {data.systemIds.map((id) => (
                      <Link
                        key={id}
                        href={`/entity/${id}${data.eventTypeId != null ? `?type=${data.eventTypeId}` : ""}`}
                        className={style.chip}
                        style={{ textDecoration: "none" }}
                      >
                        {systemsMap[id] ?? `System #${id}`}
                      </Link>
                    ))}
                  </div>
                </span>
              </div>
            )}
          </div>

          {/* Treatments section */}
          <div className={style.detailSection}>
            <div className={style.sectionHeader}>
              <h2 className={style.sectionHeaderTitle}>
                Treatments ({(data.treatments ?? []).length})
              </h2>
              {canCreateTreatment && (
                <button
                  className={style.addBtn}
                  onClick={() => setAddTreatment(true)}
                >
                  + Add Treatment
                </button>
              )}
            </div>
            <TreatmentList
              treatments={data.treatments ?? []}
              onEdit={setEditTreatment}
              onDelete={handleDeleteTreatment}
              canEditTreatment={canEditTreatment}
              canDeleteTreatment={canDeleteTreatment}
              sourceEntity={sourceEntity}
              antiInfectivesMap={antiInfectivesMap}
            />
          </div>
        </>
      )}

      {/* Modals */}
      {addTreatment && data && (
        <ActionTreatment
          mode="add"
          typeId={data.id}
          eventTypeId={data.eventTypeId}
          nextRank={(data.treatments ?? []).length + 1}
          onClose={() => setAddTreatment(false)}
          onSaved={() => mutate()}
        />
      )}
      {editTreatment && (
        <ActionTreatment
          mode="edit"
          treatment={editTreatment}
          onClose={() => setEditTreatment(null)}
          onSaved={() => mutate()}
        />
      )}
      {editNode && data && (
        <ActionEntity
          mode="edit-subtype"
          entity={data}
          onClose={() => setEditNode(false)}
          onSaved={() => mutate()}
        />
      )}
      {confirmConfig && (
        <ConfirmModal
          message={confirmConfig.message}
          onConfirm={async () => {
            setIsConfirmLoading(true);
            await confirmConfig.action();
            setIsConfirmLoading(false);
            setConfirmConfig(null);
          }}
          onCancel={() => setConfirmConfig(null)}
          isLoading={isConfirmLoading}
        />
      )}
    </div>
  );
}

// ─── Main component ───────────────────────────────────────────────────────────
export default function EntityDetailPage({ system, therapyId }: Props) {
  const { isLeaving, navigateWithTransition, handleLinkClickCapture } =
    usePageTransition(200);
  const fetcher = useSWRFetcher();
  const csrfFetch = useFetchWithCsrf();
  const router = useRouter();
  const { hasPermission } = useUser();
  const canEditType = hasPermission("TYPE_UPDATE");
  const canDeleteType = hasPermission("TYPE_DELETE");
  const canCreateType = hasPermission("TYPE_CREATE");

  // Selected node is the entity in the URL — no separate state needed
  const selectedNodeId = parseInt(therapyId);

  // Sidebar open/closed
  const [sidebarOpen, setSidebarOpen] = useState(true);

  // Root-level modal state
  const [editEntity, setEditEntity] = useState(false);
  const [addSubtype, setAddSubtype] = useState(false);
  const [confirmConfig, setConfirmConfig] = useState<ConfirmConfig | null>(
    null,
  );
  const [isConfirmLoading, setIsConfirmLoading] = useState(false);

  // Root entity data (header, breadcrumb, tree root)
  const { data, error, isLoading, mutate } = useSWR<EntityDetail>(
    `/api/types/${therapyId}`,
    fetcher,
  );

  // Full tree rooted at the ancestor root, regardless of which node therapyId is
  const { data: rootChildren, mutate: mutateChildren } = useSWR<EntityTree>(
    `/api/types/${therapyId}/root-tree`,
    fetcher,
  );

  // ── Lookup maps ────────────────────────────────────────────────────────────
  const referenceSwrOptions = {
    keepPreviousData: true,
    dedupingInterval: 600_000,
  };
  const { data: allSystems } = useSWR<SystemOption[]>("/api/systems", fetcher, referenceSwrOptions);
  const systemsMap: Record<number, string> = Object.fromEntries(
    (allSystems ?? []).map((s) => [s.id, s.name]),
  );
  const { data: allPathogens } = useSWR<PathogenOption[]>("/api/common_pathogens", fetcher, referenceSwrOptions);
  const pathogensMap: Record<number, string> = Object.fromEntries(
    (allPathogens ?? []).map((p) => [p.id, p.name]),
  );
  const { data: allAntiInfectives } = useSWR<{ id: number; activeIngredient: string }[]>("/api/anti_infectives", fetcher, referenceSwrOptions);
  const antiInfectivesMap: Record<number, string> = Object.fromEntries(
    (allAntiInfectives ?? []).map((a) => [a.id, a.activeIngredient]),
  );

  const currentSystemName =
    system === "all"
      ? "All Systems"
      : (systemsMap[parseInt(system)] ?? `System ${system}`);

  const handleDeleteRoot = () => {
    setConfirmConfig({
      message: `Delete "${data?.name ?? therapyId}"? This will permanently remove this entry and cannot be undone.`,
      action: async () => {
        await csrfFetch(`/api/types/${therapyId}`, { method: "DELETE" });
        navigateWithTransition(
          `/entity/${system}${data?.eventTypeId != null ? `?type=${data.eventTypeId}` : ""}`,
        );
      },
    });
  };

  const handleSelectNode = (id: number) => {
    router.replace(`/entity/${system}/${id}`, { scroll: false });
  };

  const handleNodeDeleted = () => {
    const rootEntityId = treeRoot?.id;
    if (rootEntityId && rootEntityId !== selectedNodeId) {
      router.replace(`/entity/${system}/${rootEntityId}`, { scroll: false });
    } else {
      navigateWithTransition(`/entity/${system}`);
    }
  };

  // rootChildren is already the full tree from the ancestor root
  const treeRoot = rootChildren ?? null;

  return (
    <>
      <div
        className={`${shared.variables} ${shared.container} ${style.pageEnter} ${isLeaving ? style.pageLeave : ""}`}
        onClickCapture={handleLinkClickCapture}
      >
        <Navbar />

        {/* Breadcrumb */}
        <nav className={style.breadcrumb}>
          <Link href="/" className={shared.btnGhost}>
            Home
          </Link>
          {" / "}
          <Link href={`/entity/${system}`} className={shared.btnGhost}>
            {currentSystemName}
          </Link>
          {" / "}
          <span className={style.breadcrumbCurrent}>
            {data?.name ?? therapyId}
          </span>
        </nav>
        <Link
          href={`/entity/${system}`}
          className={`${shared.btn} ${shared.btnSecondary}`}
          style={{ alignSelf: "flex-start" }}
        >
          &larr; Back
        </Link>

        {isLoading && (
          <div className={style.noResults}>Loading entity details…</div>
        )}
        {error && (
          <div className={style.noResults}>Failed to load entity details.</div>
        )}

        {data && (
          <>
            {/* Page header — always shows root entity */}
            <div className={shared.pageHeader}>
              <h1 className={shared.pageTitle}>{data.name || therapyId}</h1>
              <div className={style.headerActions}>
                {canEditType && (
                  <button
                    className={`${shared.btn} ${shared.btnSecondary}`}
                    onClick={() => setEditEntity(true)}
                  >
                    ✎ Edit
                  </button>
                )}
                {canDeleteType && (
                  <button
                    className={`${shared.btn} ${shared.btnDanger}`}
                    onClick={handleDeleteRoot}
                  >
                    Delete
                  </button>
                )}
              </div>
            </div>

            {/* Tree + detail split layout */}
            <div className={style.treeEntityLayout}>
              {/* Sidebar */}
              <aside
                className={`${style.treeSidebar} ${sidebarOpen ? style.treeSidebarOpen : style.treeSidebarClosed}`}
              >
                <div className={style.treeSidebarHeader}>
                  <span className={style.treeSidebarLabel}>Structure</span>
                  <button
                    className={style.treeToggleBtn}
                    onClick={() => setSidebarOpen((o) => !o)}
                    aria-label={sidebarOpen ? "Collapse tree" : "Expand tree"}
                    title={sidebarOpen ? "Collapse tree" : "Expand tree"}
                  >
                    {sidebarOpen ? "▼" : "▲"}
                  </button>
                </div>

                {sidebarOpen && (
                  <div className={style.treePanelContent}>
                    {!treeRoot ? (
                      <p className={style.emptyHint}>Loading…</p>
                    ) : (
                      <ul className={style.treeList}>
                        <TreeNode
                          node={treeRoot as ChildType}
                          selectedId={selectedNodeId}
                          onSelect={handleSelectNode}
                          depth={0}
                        />
                      </ul>
                    )}
                    {canCreateType && (
                      <div className={style.treeAddSubtypeRow}>
                        <button
                          className={style.addBtn}
                          onClick={() => setAddSubtype(true)}
                          disabled={!data}
                        >
                          + Add Sub-type
                        </button>
                      </div>
                    )}
                  </div>
                )}
              </aside>

              {/* Detail panel */}
              <NodeDetailPanel
                nodeId={selectedNodeId}
                rootId={selectedNodeId}
                system={system}
                systemsMap={systemsMap}
                pathogensMap={pathogensMap}
                antiInfectivesMap={antiInfectivesMap}
                onTreeRefresh={() => mutateChildren()}
                onNodeDeleted={handleNodeDeleted}
              />
            </div>
          </>
        )}
      </div>

      {/* Root-level modals */}
      {editEntity && data && (
        <ActionEntity
          mode="edit-entity"
          entity={data}
          onClose={() => setEditEntity(false)}
          onSaved={() => mutate()}
        />
      )}
      {addSubtype && data && (
        <ActionEntity
          mode="add-subtype"
          parent={data}
          onClose={() => setAddSubtype(false)}
          onSaved={() => {
            mutateChildren();
            // Also refresh the selected node's detail (child count)
          }}
        />
      )}
      {confirmConfig && (
        <ConfirmModal
          message={confirmConfig.message}
          onConfirm={async () => {
            setIsConfirmLoading(true);
            await confirmConfig.action();
            setIsConfirmLoading(false);
            setConfirmConfig(null);
          }}
          onCancel={() => setConfirmConfig(null)}
          isLoading={isConfirmLoading}
        />
      )}
    </>
  );
}
