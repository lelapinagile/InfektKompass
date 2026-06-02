"use client";

import React, { createContext, useContext, useState, useEffect, ReactNode } from "react";
import { useFetchWithCsrf, fetchCsrfToken } from "@/app/api/fetchWithCsrf";
import { useRouter, usePathname } from "next/navigation";
import { useCsrf } from "@/app/api/CsrfContext";

interface User {
  firstName: string;
  lastName: string;
  email: string;
  mfaVerified: boolean;
  permissions: string[];
}

interface UserContextType {
  user: User | null;
  isLoading: boolean;
  logout: () => void;
  refreshUser: () => Promise<void>;
  hasPermission: (perm: string) => boolean;
}

const UserContext = createContext<UserContextType | undefined>(undefined);

export function UserProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const fetchWithCsrf = useFetchWithCsrf();
  const { setCsrf } = useCsrf();
  const router = useRouter();
  const pathname = usePathname();

  const loadUser = async () => {
    try {
      // Fire both requests in parallel to avoid sequential round-trips.
      const [res, permRes] = await Promise.all([
        fetchWithCsrf("/api/auth/me"),
        fetchWithCsrf("/api/auth/me/permissions"),
      ]);

      const contentType = res.headers.get("content-type");

      if (res.ok && contentType && contentType.includes("application/json")) {
        const data = await res.json();

        // MFA pending: session exists but second factor not yet completed.
        // Don't redirect when already on an auth route (login or /auth/*) to
        // avoid a double-navigation glitch during the login → MFA transition.
        if (data.mfaVerified === false) {
          const isAuthRoute = pathname === "/login" || pathname.startsWith("/auth/");
          if (!isAuthRoute) {
            router.replace("/auth/mfa");
          }
          setIsLoading(false);
          return;
        }

        let permissions: string[] = data.permissions ?? [];
        if (!permissions.length && permRes.ok) {
          permissions = await permRes.json().catch(() => []);
        }

        setUser({ ...data, permissions });
      } else {
        setUser(null);
        handleRedirect();
      }
    } catch (err) {
      console.error("Failed to load user session:", err);
      setUser(null);
    } finally {
      setIsLoading(false);
    }
  };

  const handleRedirect = () => {
    const isPublicPage =
      pathname === "/" ||
      pathname === "/login" ||
      pathname.startsWith("/auth/");
    if (!isPublicPage) {
      router.replace("/login");
    }
  };

  useEffect(() => {
    loadUser();
  }, [pathname]);

  const logout = async () => {
    try {
      await fetchWithCsrf("/api/auth/logout", { method: "POST" });
    } catch (err) {
      console.error("Logout failed", err);
    } finally {
      setUser(null);
      // Refresh CSRF token — the server issues a new one after session invalidation.
      // Without this the stale token causes the next login request to be rejected.
      try {
        await fetchCsrfToken(setCsrf);
      } catch (err) {
        console.error("Failed to refresh CSRF token after logout", err);
      }
      router.push("/login");
    }
  };

  const hasPermission = (perm: string) => user?.permissions?.includes(perm) ?? false;

  return (
    <UserContext.Provider value={{ user, isLoading, logout, refreshUser: loadUser, hasPermission }}>
      {children}
    </UserContext.Provider>
  );
}

export const useUser = () => {
  const context = useContext(UserContext);
  if (context === undefined) {
    throw new Error("useUser must be used within a UserProvider");
  }
  return context;
};