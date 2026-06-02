"use client";

import { Suspense } from "react";
import { useSearchParams } from "next/navigation";
import MagicLinkForm from "./MagicLinkForm";

function MagicPageContent() {
  const params = useSearchParams();
  const token = params.get("token") ?? "";
  return <MagicLinkForm token={token} />;
}

export default function MagicLinkPage() {
  return (
    <Suspense fallback={null}>
      <MagicPageContent />
    </Suspense>
  );
}
