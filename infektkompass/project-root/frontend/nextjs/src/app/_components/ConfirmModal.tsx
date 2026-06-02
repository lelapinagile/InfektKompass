"use client";

import style from "@/styles/entity.module.css";
import shared from "@/styles/antiInfectives.shared.module.css";

interface Props {
  message: string;
  onConfirm: () => void;
  onCancel: () => void;
  confirmLabel?: string;
  isLoading?: boolean;
}

export default function ConfirmModal({
  message,
  onConfirm,
  onCancel,
  confirmLabel = "Delete",
  isLoading = false,
}: Props) {
  return (
    <div
      className={`${shared.variables} ${style.modalOverlay}`}
      onClick={onCancel}
    >
      <div
        className={style.modalBox}
        style={{ maxWidth: "420px" }}
        onClick={(e) => e.stopPropagation()}
      >
        <div className={style.modalHeader}>
          <h2 className={style.modalTitle}>Confirm</h2>
          <button className={style.modalClose} onClick={onCancel} type="button">
            &times;
          </button>
        </div>

        <div className={style.modalContent}>
          <p style={{ margin: 0, lineHeight: 1.6 }}>{message}</p>
        </div>

        <div className={style.modalFooter}>
          <button
            type="button"
            className={style.modalCancelBtn}
            onClick={onCancel}
            disabled={isLoading}
          >
            Cancel
          </button>
          <button
            type="button"
            className={style.modalSubmitBtn}
            style={{ background: "var(--danger)", borderColor: "var(--danger)" }}
            onClick={onConfirm}
            disabled={isLoading}
          >
            {isLoading ? "Deleting…" : confirmLabel}
          </button>
        </div>
      </div>
    </div>
  );
}
