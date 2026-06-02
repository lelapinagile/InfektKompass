import { Suspense } from "react";
import Name from "@/app/entity/[system]/Name";

export const metadata = {
  title: "Salk Infekt Kompass | All Systems",
};

export default function Page() {
  return (
    <Suspense>
      <Name system="all" />
    </Suspense>
  );
}
