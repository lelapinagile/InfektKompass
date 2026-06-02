// Thin sessionStorage wrapper for MFA state passed between login → MFA verify pages.
// Written by LoginForm after mfaPending:true, read by MfaVerifyForm, cleared after success.

export interface MfaState {
  mfaMethods: string[];
}

const KEY = "mfa_pending";

export function setMfaState(state: MfaState): void {
  if (typeof window === "undefined") return;
  sessionStorage.setItem(KEY, JSON.stringify(state));
}

export function getMfaState(): MfaState | null {
  if (typeof window === "undefined") return null;
  const raw = sessionStorage.getItem(KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw) as MfaState;
  } catch {
    return null;
  }
}

export function clearMfaState(): void {
  if (typeof window === "undefined") return;
  sessionStorage.removeItem(KEY);
}
