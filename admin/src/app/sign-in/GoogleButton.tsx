"use client";

import Script from "next/script";
import { useEffect, useRef, useState } from "react";

/** The OAuth client of the project. The same one the API checks tokens against. */
const clientId = process.env.NEXT_PUBLIC_GOOGLE_CLIENT_ID ?? "";

type GoogleAccounts = {
  id: {
    initialize(options: { client_id: string; callback: (answer: { credential?: string }) => void }): void;
    renderButton(parent: HTMLElement, options: Record<string, string | number>): void;
  };
};

declare global {
  interface Window {
    google?: { accounts: GoogleAccounts };
  }
}

type Props = { onToken: (idToken: string) => void; disabled: boolean };

/**
 * "Continue with Google", drawn as in the design.
 * Google only hands out a token through a button it draws itself, so its own button
 * lies invisible on top of ours and takes the click.
 */
export function GoogleButton({ onToken, disabled }: Props) {
  const slot = useRef<HTMLDivElement>(null);
  const [scriptReady, setScriptReady] = useState(false);

  // The newest callback, without drawing Google's button again each time it changes.
  const latestOnToken = useRef(onToken);
  useEffect(() => {
    latestOnToken.current = onToken;
  }, [onToken]);

  useEffect(() => {
    if (!scriptReady || !clientId || !slot.current || !window.google) return;
    window.google.accounts.id.initialize({
      client_id: clientId,
      callback: (answer) => {
        if (answer.credential) latestOnToken.current(answer.credential);
      },
    });
    window.google.accounts.id.renderButton(slot.current, { type: "standard", size: "large", width: 360 });
  }, [scriptReady]);

  return (
    <div className="relative h-10 w-full">
      {clientId && (
        <Script src="https://accounts.google.com/gsi/client" strategy="afterInteractive" onReady={() => setScriptReady(true)} />
      )}
      <div
        aria-hidden
        className="flex h-10 w-full items-center justify-center rounded-control border border-line-strong bg-surface text-sm font-semibold text-brand"
      >
        Continue with Google
      </div>
      {!disabled && <div ref={slot} className="absolute inset-0 overflow-hidden opacity-[0.01]" />}
    </div>
  );
}

export const googleSignInIsSetUp = clientId !== "";
