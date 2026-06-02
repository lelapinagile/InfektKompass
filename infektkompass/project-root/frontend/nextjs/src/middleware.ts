// src/middleware.ts
import { NextResponse } from 'next/server';
import type { NextRequest } from 'next/server';
import { authMiddleware } from './middleware/auth';

export async function middleware(request: NextRequest) {
  // Only execute auth logic for protected routes defined in matcher
  return authMiddleware(request);
}

export const config = {
  matcher: [
    /* Add your protected route patterns here. */
    '/',
    '/admin/:path*',
    '/settings/:path*',
    '/reports/:path*',
    // '/entity/:path*',        <-- Uncomment to enable protection
    // '/anti_infectives/:path*', <-- Uncomment to enable protection
  ],
};