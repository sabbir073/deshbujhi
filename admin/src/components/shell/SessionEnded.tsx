"use client";

import Link from "next/link";

import { useSessionEnded } from "@/lib/sessionEnded";

/** Says that the session is over, without taking the page and what was typed on it away. */
export function SessionEnded() {
  if (!useSessionEnded()) return null;
  return (
    <p role="alert" className="border-b border-line bg-danger-soft px-8 py-2.5 text-sm text-danger-strong">
      Your session has ended. What you typed is still here.{" "}
      <Link href="/sign-in" target="_blank" className="font-semibold underline">
        Sign in again in a new tab
      </Link>
      , then come back and save.
    </p>
  );
}
