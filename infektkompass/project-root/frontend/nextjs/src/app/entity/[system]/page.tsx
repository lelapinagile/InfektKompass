import { Suspense } from "react";
import Name from "./Name";
import { cookies } from "next/headers";

const BACKEND = process.env.BACKEND_INTERNAL_URL ?? "http://localhost:8080";

async function fetchSystemName(
  system: string,
  cookieHeader: string,
): Promise<string | null> {
  try {
    const res = await fetch(`${BACKEND}/api/systems/${system}`, {
      headers: { Cookie: cookieHeader },
      cache: "no-store",
    });
    if (!res.ok) return null;
    const data = await res.json();
    return (data.name as string) || null;
  } catch {
    return null;
  }
}

export async function generateMetadata({
  params,
}: {
  params: Promise<{ system: string }>;
}) {
  const { system } = await params;
  const cookieStore = await cookies();
  const cookieHeader = cookieStore
    .getAll()
    .map((c) => `${c.name}=${c.value}`)
    .join("; ");
  const systemName = await fetchSystemName(system, cookieHeader);

  return {
    title: `Salk Infekt Kompass | ${systemName ?? `System ${system}`}`,
  };
}

export default async function Page({ params }: { params: Promise<{ system: string }> }) {
  const awaitedParams = await params;
  const system = awaitedParams.system;

  return (
    <Suspense>
      <Name system={system} />
    </Suspense>
  );
}
