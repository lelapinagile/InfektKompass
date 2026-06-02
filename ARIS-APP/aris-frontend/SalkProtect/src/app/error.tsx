"use client";

import Link from "next/link";
import Logo from "@/app/_components/Logo";
import style from "@/styles/error.module.css";

export default function Error({
  reset,
}: {
  error: Error & { digest?: string };
  reset: () => void;
}) {
  return (
    <div className={style.page}>
      <div className={style.card}>
        <div className={style.logo}>
          <Logo />
        </div>
        <p className={style.code}>500</p>
        <h1 className={style.title}>Something went wrong</h1>
        <p className={style.message}>
          An unexpected error occurred. You can try again or return to the home
          page.
        </p>
        <div className={style.actions}>
          <button onClick={reset} className={style.primaryBtn}>
            Try again
          </button>
          <Link href="/" className={style.secondaryBtn}>
            Back to home
          </Link>
        </div>
      </div>
    </div>
  );
}
