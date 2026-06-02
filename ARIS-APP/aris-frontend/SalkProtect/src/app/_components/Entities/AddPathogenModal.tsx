"use client";

import { FormEvent, useEffect, useState } from "react";
import style from "@/styles/addEntityModal.module.css";
import Close from "@/app/_components/Close";

interface AddPathogenModalProps {
  isOpen: boolean;
  onClose: () => void;
  mutatePathogens: () => void;
  csrfFetch: (url: string, options?: RequestInit) => Promise<Response>;
  initialName?: string;
}

export default function AddPathogenModal({
  isOpen,
  onClose,
  mutatePathogens,
  csrfFetch,
  initialName = "",
}: AddPathogenModalProps) {
  const [name, setName] = useState<string>("");
  const [pathogenError, setPathogenError] = useState<string>("");
  const [pathogenErrorField, setPathogenErrorField] = useState<"name" | "">("");
  const [shake, setShake] = useState<boolean>(false);

  useEffect(() => {
    if (isOpen) {
      setName(initialName);
      setPathogenError("");
      setPathogenErrorField("");
    }
  }, [isOpen, initialName]);

  const triggerShake = () => {
    setShake(true);
    setTimeout(() => setShake(false), 500);
  };

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!name) {
      console.log("the name for your pathogen is missing");
      setPathogenErrorField("name");
      setPathogenError("Please enter a name for your pathogen");

      triggerShake();
      return;
    } else {
      console.log("success: ", name);
    }

    const pathogen = {
      name: name,
    };

    console.log("the final json: ", JSON.stringify(pathogen));

    try {
      const res = await csrfFetch("/api/common_pathogens", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(pathogen),
      });

      if (!res.ok) {
        let message = "Failed to add pathogen";
        try {
          const text = await res.text();
          const json = JSON.parse(text);
          message = json.message || json.error || text || message;
        } catch {
          // keep default message
        }
        throw new Error(message);
      }

      console.log(`Adding of pathogen ${name} successful`);

      mutatePathogens();

      const data = await res.json();
      console.log("new pathogen", data);
      onClose();
      setPathogenError("");
      setPathogenErrorField("");
      setName("");
    } catch (err) {
      const message = err instanceof Error ? err.message : String(err);
      setPathogenError(message);
    }
  };

  const handleClose = () => {
    setName("");
    onClose();
  };

  if (!isOpen) return null;

  return (
    <div className={style.addNewPathogen} onClick={handleClose}>
      <div className={style.addNewContent} onClick={(e) => e.stopPropagation()}>
        <div className={style.addNewHeadingWrapper}>
          <h1 className={style.addNewHeading}>Add a new pathogen</h1>
          <button
            type="button"
            className={style.closeButton}
            onClick={handleClose}
          >
            <Close className={style.closeIcon} />
          </button>
        </div>

        <form onSubmit={handleSubmit}>
          <div
            className={`${style.inputWrapper} ${
              pathogenErrorField === "name" ? style.incorrect : ""
            }`}
          >
            <label htmlFor="name" className={style.label}>
              Pathogen Name
            </label>
            <input
              type="text"
              id="name"
              placeholder="Name"
              className={style.input}
              value={name}
              onChange={(e) => {
                setName(e.target.value);
                setPathogenErrorField("");
                setPathogenError("");
              }}
            />
          </div>

          {/* <div
            className={`${style.inputWrapper} ${
              errorField === "comment" ? style.incorrect : ""
            }`}
          >
            <label htmlFor="comment" className={style.label}>
              <Name className={style.labelIcon} />
            </label>
            <textarea
              id="comment"
              placeholder="Comment"
              className={style.textarea}
              value={comment}
              onChange={(e) => {
                setComment(e.target.value);
              }}
            ></textarea>
          </div> */}

          <button
            type="submit"
            className={`${style.submitButton} ${shake && pathogenErrorField === "name" ? style.shake : ""}`}
          >
            Submit
          </button>
          <p className={style.errorMessage}>
            {pathogenError || "\u00A0"}
          </p>
        </form>
      </div>
    </div>
  );
}
