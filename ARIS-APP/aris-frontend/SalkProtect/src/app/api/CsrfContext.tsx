"use client";

import { createContext, useContext, useEffect, useState, ReactNode } from "react";
import { fetchCsrfToken } from "@/app/api/fetchWithCsrf"; 

interface CsrfContextType {
  token: string;
  headerName: string;
  setCsrf: (token: string, headerName: string) => void;
}

const CsrfContext = createContext<CsrfContextType>({
  token: "",
  headerName: "",
  setCsrf: () => {}, // no-op
});

export const CsrfProvider = ({ children }: { children: ReactNode }) => {
  const [csrf, setCsrfState] = useState<{ token: string; headerName: string }>({
    token: "",
    headerName: "",
  });

  const setCsrf = (token: string, headerName: string) => {
    setCsrfState({ token, headerName });
  };

  useEffect(() => {
    (async () => {
      try {
        const { csrfToken, csrfHeader } = await fetchCsrfToken(setCsrf);
        setCsrf(csrfToken, csrfHeader);
      } catch (err) {
        console.error("Failed to fetch CSRF token:", err);
      }
    })();
  }, []);

  return (
    <CsrfContext.Provider value={{ ...csrf, setCsrf }}>
      {children}
    </CsrfContext.Provider>
  );
};

export const useCsrf = () => useContext(CsrfContext);
