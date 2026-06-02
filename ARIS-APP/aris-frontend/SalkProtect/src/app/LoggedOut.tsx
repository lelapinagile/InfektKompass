"use client";

import style from "@/styles/loggedout.module.css";
import Link from "next/link";
import Logo from "@/app/_components/Logo";

export default function LoggedOut() {
  return (
    <div className={style.body}>
      <div className={style.card}>
        <Logo className={style.logo} />
        <h1 className={style.heading}>Welcome</h1>
        <div className={style.actions}>
          <Link href="/login" className={style.link} tabIndex={-1}>
            <button className={style.login}>Login</button>
          </Link>
        </div>
      </div>
    </div>
  );
}
