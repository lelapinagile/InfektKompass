// src/app/_lib/auth.tsx
import { headers } from "next/headers";

export interface User {
  firstname: string;
  lastname: string;
  email: string;
  role: string;
  permissions: string[];
}

export async function getUserServer(): Promise<User | null> {
  const headerList = await headers();
  const userData = headerList.get('x-user-data'); 

  if (!userData) return null;

  try {
    return JSON.parse(userData) as User;
  } catch (e) {
    return null;
  }
}