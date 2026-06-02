// Pfad: src/middleware/auth.ts
import { NextResponse, type NextRequest } from 'next/server';

const ROUTE_PERMISSIONS: Record<string, string> = {
  '/admin': 'ADMIN_ACCESS',
  '/entity': 'ENTITY_READ',
  '/anti_infectives': 'MED_READ',
  '/reports': 'REPORT_ACCESS',
  '/settings': '',   // authenticated users only, no special permission required
};

export async function authMiddleware(request: NextRequest) {
  const { pathname } = request.nextUrl;
  const session = request.cookies.get("ID");
  const rememberMe = request.cookies.get("remember-me");
  const backendUrl = process.env.BACKEND_INTERNAL_URL || "http://localhost:8080";
  
  // Prüfen, ob die aktuelle Route geschützt ist
  const isProtectedRoute = Object.keys(ROUTE_PERMISSIONS).some(route => pathname.startsWith(route));

  // 1. Gar keine Cookies vorhanden
  if (!session && !rememberMe) {
    if (isProtectedRoute) {
      return NextResponse.redirect(new URL("/login", request.url));
    }
    return NextResponse.next();
  }

  try {
    const cookieHeader = [
      session ? `ID=${session.value}` : '',
      rememberMe ? `remember-me=${rememberMe.value}` : ''
    ].filter(Boolean).join('; ');

    // Forward the original protocol so the backend sets Secure on cookies consistently.
    // Without this, the rotated remember-me cookie is set without Secure (internal HTTP),
    // causing a stale Secure cookie and a new non-Secure cookie to coexist in the browser.
    // On the next auto-login the backend receives both, picks the old Secure one, detects a
    // series mismatch, and wipes all tokens.
    const proto = request.headers.get('x-forwarded-proto') ?? request.nextUrl.protocol.replace(':', '');
    const backendHeaders = { 'Accept': 'application/json', 'X-Forwarded-Proto': proto };

    // 2. Erster Versuch: User-Daten laden
    let userRes = await fetch(`${backendUrl}/api/auth/me`, {
      headers: { ...backendHeaders, 'Cookie': cookieHeader },
      cache: "no-store",
    });

    // FALLBACK: Wenn Session abgelaufen (401) -> Versuch nur mit Remember-Me
    if (userRes.status === 401 && rememberMe) {
        userRes = await fetch(`${backendUrl}/api/auth/me`, {
            headers: { ...backendHeaders, 'Cookie': `remember-me=${rememberMe.value}` },
            cache: "no-store",
        });
    }

    // 3. Wenn die Authentifizierung fehlschlägt
    if (!userRes.ok) {
        if (isProtectedRoute) {
            const response = NextResponse.redirect(new URL("/login", request.url));
            response.cookies.delete("ID");
            response.cookies.delete("remember-me");
            return response;
        }
        // Auf öffentlichen Seiten: Einfach Cookies löschen und als Gast fortfahren
        const response = NextResponse.next();
        if (session) response.cookies.delete("ID");
        if (rememberMe) response.cookies.delete("remember-me");
        return response;
    }

    // 4. Erfolg: Daten verarbeiten
    const userData = await userRes.json();

    // MFA-pending: user authenticated but second factor not yet completed.
    // Redirect to /auth/mfa regardless of which route was requested.
    if (userData.mfaVerified === false) {
        return NextResponse.redirect(new URL("/auth/mfa", request.url));
    }

    const response = NextResponse.next();

    // Neue Cookies vom Backend (Session-Rotation) an den Browser weitergeben
    const setCookieHeaders = userRes.headers.getSetCookie();
    let currentAuthCookies = cookieHeader;
    let newSessionId: string | null = null;
    let newRememberMeValue: string | null = null;

    if (setCookieHeaders.length > 0) {
        setCookieHeaders.forEach(cookieStr => {
            const parts = cookieStr.split(';').map(p => p.trim());
            // Use indexOf to avoid truncating base64 values that contain '=' padding
            const eqIdx = parts[0].indexOf('=');
            const name = parts[0].substring(0, eqIdx).trim();
            const value = parts[0].substring(eqIdx + 1).trim();

            const maxAgePart = parts.find(p => p.toLowerCase().startsWith('max-age='));
            const maxAge = maxAgePart ? parseInt(maxAgePart.substring(maxAgePart.indexOf('=') + 1), 10) : undefined;
            const isSecure = parts.some(p => p.toLowerCase() === 'secure');

            response.cookies.set(name, value, {
                path: '/',
                httpOnly: true,
                sameSite: 'lax',
                ...(isSecure && { secure: true }),
                ...(maxAge !== undefined && !isNaN(maxAge) && { maxAge }),
            });
            if (name === 'ID') newSessionId = value;
            if (name === 'remember-me') newRememberMeValue = value;
        });

        // Build currentAuthCookies using the fresh session/remember-me values so the
        // permissions fetch uses the rotated token, not the old one from the request.
        const sessionPart = newSessionId ? `ID=${newSessionId}` : (session ? `ID=${session.value}` : '');
        const rememberPart = newRememberMeValue
            ? `remember-me=${newRememberMeValue}`
            : (rememberMe ? `remember-me=${rememberMe.value}` : '');
        currentAuthCookies = [sessionPart, rememberPart].filter(Boolean).join('; ');
    }

    // 5. Berechtigungen prüfen
    const permRes = await fetch(`${backendUrl}/api/auth/me/permissions`, {
      headers: { ...backendHeaders, 'Cookie': currentAuthCookies },
      cache: "no-store",
    });

    if (permRes.ok) {
        const permissions = await permRes.json();
        const requiredPermission = Object.entries(ROUTE_PERMISSIONS).find(([route]) => pathname.startsWith(route))?.[1];
        
        if (requiredPermission && !permissions.includes(requiredPermission)) {
            return NextResponse.redirect(new URL("/", request.url)); 
        }
        // Daten für Server-Komponenten bereitstellen
        response.headers.set('x-user-data', JSON.stringify({ ...userData, permissions }));
    }

    return response;

  } catch (err) {
    console.error("Middleware Error:", err);
    return isProtectedRoute ? NextResponse.redirect(new URL("/login", request.url)) : NextResponse.next();
  }
}