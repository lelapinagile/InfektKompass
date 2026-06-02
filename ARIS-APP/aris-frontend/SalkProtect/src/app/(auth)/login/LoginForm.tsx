"use client";

import { useState, ChangeEvent, FormEvent } from "react";
import style from "@/app/(auth)/auth.module.css";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useCsrf } from "@/app/api/CsrfContext";
import { useFetchWithCsrf } from "@/app/api/fetchWithCsrf";
import { fetchCsrfToken } from "@/app/api/fetchWithCsrf";
import Logo from "@/app/_components/Logo";
import { setMfaState } from "@/app/auth/_mfaState";

export default function LogInForm() {
  const { setCsrf } = useCsrf();
  const csrfFetch = useFetchWithCsrf("/api/auth");

  const [email, setEmail] = useState<string>("");
  const [password, setPassword] = useState<string>("");
  const [remember, setRemember] = useState<boolean>(true);
  const [errors, setErrors] = useState<string>("");
  const [errorField, setErrorField] = useState<"email" | "password" | "">("");
  const [shake, setShake] = useState<boolean>(false);

  const triggerShake = () => {
    setShake(true);
    setTimeout(() => setShake(false), 500);
  };

  const router = useRouter();

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    if (!email) {
      setErrors("Please enter an email");
      setErrorField("email");
      triggerShake();
      return;
    }

    const emailRegex: RegExp = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!emailRegex.test(email)) {
      setErrors("Please enter a valid email");
      setErrorField("email");
      triggerShake();
      return;
    }

    if (!password) {
      setErrors("Please enter a password");
      setErrorField("password");
      triggerShake();
      return;
    }

    if (password.length < 6) {
      setErrors("Your password must be at least 6 characters");
      setErrorField("password");
      triggerShake();
      return;
    }

    console.log("Submit successful");

    const loginJSON = {
      email: email,
      password: password,
      rememberMe: remember,
    };

    console.log("Your final json", loginJSON);

    try {
      const response = await csrfFetch(
        "/login",
        {
          method: "POST",
          body: JSON.stringify(loginJSON),
        },
        {},
      );

      if (!response.ok) {
        const err = await response.json().catch(() => ({}));
        throw new Error(err.message || err.error || "Login failed");
      }

      await fetchCsrfToken(setCsrf);

      const data = await response.json();
      console.log("Login successful", data);

      if (data.mfaPending) {
        setMfaState({ mfaMethods: data.mfaMethods ?? [] });
        router.push("/auth/mfa");
      } else if (data.mfaSetupRequired) {
        router.push("/auth/mfa/setup");
      } else if (data.requiresPasswordChange) {
        router.push("/auth/change-password");
      } else {
        router.push("/");
      }
    } catch (error) {
      triggerShake();
      console.error("Error logging in: ", error);
      setErrors("Login failed. Please check your credentials.");
    }
  };

  const handleEmailChange = (event: ChangeEvent<HTMLInputElement>) => {
    setEmail(event.target.value);
    if (errorField === "email") {
      setErrors("");
      setErrorField("");
    } else if (errorField === "") {
      setErrors("");
    }
  };

  const handlePasswordChange = (event: ChangeEvent<HTMLInputElement>) => {
    setPassword(event.target.value);
    if (errorField === "password") {
      setErrors("");
      setErrorField("");
    } else if (errorField === "") {
      setErrors("");
    }
  };

  return (
    <div className={style.body}>
      <div className={style.wrapper}>
        <Link href="/">
          <Logo className={style.home}></Logo>
        </Link>
        <h1 className={style.title}>Log in</h1>
        <form className={style.form} onSubmit={handleSubmit} noValidate>
          <div
            className={`${style.field} ${
              errorField === "email" ? style.incorrect : ""
            }`}
          >
            <label htmlFor="email" className={style.label}>
              <span className={style.graphic}>@</span>
            </label>
            <input
              type="email"
              id="email"
              placeholder="email"
              onChange={handleEmailChange}
              autoComplete="off"
              className={style.input}
            />
          </div>

          <div
            className={`${style.field} ${
              errorField === "password" ? style.incorrect : ""
            }`}
          >
            <label htmlFor="password" className={style.label}>
              <span className={style.graphic}>*</span>
            </label>
            <input
              type="password"
              id="password"
              placeholder="password"
              onChange={handlePasswordChange}
              className={style.input}
            />
          </div>

          <div className={style.checkbox}>
            <input
              type="checkbox"
              id="remember"
              checked={remember}
              onChange={(e) => setRemember(e.target.checked)}
            ></input>
            <label htmlFor="remember" className={style.rememberLabel}>
              Stay logged in
            </label>
          </div>

          <button
            type="submit"
            className={`${style.button} ${shake ? style.shake : ""}`}
          >
            Log in
          </button>
        </form>

        <p className={style.errorMessage}>{errors || "\u00A0"}</p>
      </div>
    </div>
  );
}
