"use client";

import { useSyncExternalStore } from "react";

import { ApiError } from "./api/client";

// The session can end while a form is open. The page then stays, so nothing typed is lost,
// and a line at the top says how to go on.
let ended = false;
const listeners = new Set<() => void>();

export function setSessionEnded(next: boolean) {
  if (ended === next) return;
  ended = next;
  listeners.forEach((listener) => listener());
}

/** True for the refusal of a request whose session is over. A wrong code is a 401 too, but not this one. */
export function isSessionOver(error: unknown): boolean {
  return error instanceof ApiError && error.status === 401 && error.code === "unauthorized";
}

export function useSessionEnded(): boolean {
  return useSyncExternalStore(
    (listener) => {
      listeners.add(listener);
      return () => listeners.delete(listener);
    },
    () => ended,
    () => false,
  );
}
