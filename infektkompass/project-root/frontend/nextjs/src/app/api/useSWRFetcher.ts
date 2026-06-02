import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";

export function useSWRFetcher() {
  const csrfFetch = useFetchWithCsrf("");
  return async (args: string | [string, unknown?, string?]) => {
    if (typeof args === "string") {
      const res = await csrfFetch(args);
      if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        throw new Error(err.message || err.error || "Fetch failed");
      }
      return res.json();
    }

    if (Array.isArray(args)) {
      const [url, body, method = "POST"] = args as [string, unknown?, string?];
      const res = await csrfFetch(url, {
        method: method,
        headers: { "Content-Type": "application/json" },
        body: body ? JSON.stringify(body) : undefined,
      });

      if (!res.ok) {
        const err = await res.json().catch(() => ({}));
        throw new Error(err.message || err.error || `${method} request failed at ${url}`);
      }
      return res.json();
    }

    return null;
  };
}
