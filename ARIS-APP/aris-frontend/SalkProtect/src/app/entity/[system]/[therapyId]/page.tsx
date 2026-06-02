import EntityDetail from "./EntityDetail";
import { cookies } from "next/headers";

const BACKEND = process.env.BACKEND_INTERNAL_URL ?? "http://localhost:8080";

async function fetchTypeName(
  therapyId: string,
  cookieHeader: string,
): Promise<string | null> {
  try {
    const res = await fetch(`${BACKEND}/api/types/${therapyId}`, {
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
  params: Promise<{ system: string; therapyId: string }>;
}) {
  const { system, therapyId } = await params;
  const cookieStore = await cookies();
  const cookieHeader = cookieStore
    .getAll()
    .map((c) => `${c.name}=${c.value}`)
    .join("; ");

  const [typeName, systemName] = await Promise.all([
    fetchTypeName(therapyId, cookieHeader),
    fetchSystemName(system, cookieHeader),
  ]);

  const entityLabel = typeName ?? `Entity ${therapyId}`;
  const systemLabel = systemName ?? `System ${system}`;

  return {
    title: `Salk Infekt Kompass | ${entityLabel} (${systemLabel})`,
  };
}

export default async function Page({
  params,
}: {
  params: Promise<{ system: string; therapyId: string }>;
}) {
  const { system, therapyId } = await params;
  return <EntityDetail system={system} therapyId={therapyId} />;
}
