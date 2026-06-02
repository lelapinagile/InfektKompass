"use client";

import shared from "@/styles/admin.shared.module.css";

interface PaginationProps {
  /** 0-based current page index */
  page: number;
  totalPages: number;
  totalElements?: number;
  pageSize?: number;
  isLoading?: boolean;
  isLast: boolean;
  onPrev: () => void;
  onNext: () => void;
  onPageSizeChange?: (size: number) => void;
  pageSizeOptions?: number[];
}

export default function Pagination({
  page,
  totalPages,
  totalElements,
  pageSize,
  isLoading = false,
  isLast,
  onPrev,
  onNext,
  onPageSizeChange,
  pageSizeOptions = [10, 20, 50],
}: PaginationProps) {
  if (totalPages <= 1 && !onPageSizeChange) return null;

  return (
    <div className={shared.paginationBar}>
      {onPageSizeChange && pageSize !== undefined && (
        <div className={shared.paginationGroup}>
          <span className={shared.paginationLabel}>Rows per page:</span>
          <select
            className={shared.paginationSelect}
            value={pageSize}
            onChange={(e) => onPageSizeChange(Number(e.target.value))}
            disabled={isLoading}
          >
            {pageSizeOptions.map((s) => (
              <option key={s} value={s}>{s}</option>
            ))}
          </select>
        </div>
      )}

      <div className={shared.paginationGroup}>
        <button
          className={`${shared.btn} ${shared.neutralBtn}`}
          onClick={onPrev}
          disabled={page === 0 || isLoading}
        >
          ← Prev
        </button>

        <span className={shared.paginationInfo}>
          Page <strong>{page + 1}</strong> / <strong>{totalPages || 1}</strong>
          {totalElements !== undefined && (
            <span className={shared.paginationTotal}> ({totalElements} total)</span>
          )}
        </span>

        <button
          className={`${shared.btn} ${shared.neutralBtn}`}
          onClick={onNext}
          disabled={isLast || isLoading}
        >
          Next →
        </button>
      </div>
    </div>
  );
}
