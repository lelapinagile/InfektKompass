import Link from "next/link";
import Logo from "@/app/_components/Logo";
import style from "@/styles/not-found.module.css";

export default function NotFound() {
  return (
    <div className={style.page}>
      <div className={style.card}>
        <div className={style.logo}>
          <Logo />
        </div>
        <p className={style.code}>404</p>
        <h1 className={style.title}>Page not found</h1>
        <p className={style.message}>
          The page you&apos;re looking for doesn&apos;t exist or has been moved.
        </p>
        <Link href="/" className={style.button}>
          Back to home
        </Link>
      </div>
    </div>
  );
}
