import { useCsrf } from "@/app/api/CsrfContext";
import { useCallback } from "react";

// Deduplicates concurrent calls: all callers that arrive while a fetch is
// in-flight share the same promise instead of each firing a separate request.
let _csrfInflight: Promise<{ csrfToken: string; csrfHeader: string }> | null = null;

export async function fetchCsrfToken(
  setCsrf: (token: string, headerName: string) => void,
) {
  if (!_csrfInflight) {
    _csrfInflight = fetch(`/api/auth/csrf`, { credentials: "include" })
      .then((res) => res.json())
      .then((data) => {
        setCsrf(data.token, data.headerName);
        return { csrfToken: data.token as string, csrfHeader: data.headerName as string };
      })
      .finally(() => {
        _csrfInflight = null;
      });
  }
  return _csrfInflight;
}

export function useFetchWithCsrf(basePath: string = "") {
  const { token, headerName, setCsrf } = useCsrf();

  return useCallback(
    async function fetchWithCsrf(
      url: string,
      options: RequestInit = {},
      extraHeaders: Record<string, string> = {},
    ) {
      let csrfToken = token;
      let csrfHeader = headerName;

      // Fetch CSRF token if missing
      if (!csrfToken || !csrfHeader) {
        const csrfData = await fetchCsrfToken(setCsrf);
        csrfToken = csrfData.csrfToken;
        csrfHeader = csrfData.csrfHeader;
      }

      const headers: Record<string, string> = {
        "Content-Type": "application/json",
        [csrfHeader!]: csrfToken!,
        ...extraHeaders,
        ...(options.headers as Record<string, string>),
      };

      const fullUrl = `${basePath}${url}`;

      return fetch(fullUrl, { ...options, headers, credentials: "include" });
    },
    [token, headerName, setCsrf, basePath],
  );
}

/** Extracts a human-readable error message from a non-ok API response. */
export async function getApiError(
  res: Response,
  fallback = "An error occurred",
): Promise<string> {
  try {
    const body = await res.json();
    return body.message || body.error || fallback;
  } catch {
    return fallback;
  }
}
