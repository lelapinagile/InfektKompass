"use client";

import { useRouter } from "next/navigation";
import type { MouseEvent as ReactMouseEvent } from "react";
import { useCallback, useEffect, useRef, useState } from "react";

export function usePageTransition(durationMs = 300) {
  const router = useRouter();
  const [isLeaving, setIsLeaving] = useState(false);
  const timeoutRef = useRef<number | null>(null);

  useEffect(() => {
    return () => {
      if (timeoutRef.current !== null) {
        window.clearTimeout(timeoutRef.current);
      }
    };
  }, []);

  const navigateWithTransition = useCallback(
    (href: string, replace = false) => {
      if (isLeaving) return;
      setIsLeaving(true);
      timeoutRef.current = window.setTimeout(() => {
        if (replace) {
          router.replace(href);
        } else {
          router.push(href);
        }
      }, durationMs);
    },
    [durationMs, isLeaving, router],
  );

  const handleLinkClickCapture = useCallback(
    (e: ReactMouseEvent<HTMLElement>) => {
      if (e.defaultPrevented || isLeaving) return;
      if (e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;

      const target = e.target as HTMLElement;
      const anchor = target.closest("a[href]") as HTMLAnchorElement | null;
      if (!anchor) return;
      if (anchor.target === "_blank") return;

      const href = anchor.getAttribute("href");
      if (!href || !href.startsWith("/")) return;

      e.preventDefault();
      navigateWithTransition(href);
    },
    [isLeaving, navigateWithTransition],
  );

  return {
    isLeaving,
    navigateWithTransition,
    handleLinkClickCapture,
  };
}
