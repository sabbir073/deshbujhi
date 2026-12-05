"use client";

import { useEffect } from "react";

import { reportError, startErrorReports } from "@/lib/errorReports";

/** What a member sees when the whole panel fails to draw. The fault goes to the error tracker. */
export default function GlobalError({ error, reset }: { error: Error & { digest?: string }; reset: () => void }) {
  useEffect(() => {
    startErrorReports();
    reportError(error);
  }, [error]);

  return (
    <html lang="en">
      <body style={{ fontFamily: "system-ui, sans-serif", padding: 48, color: "#1b1640" }}>
        <h1 style={{ fontSize: 24 }}>Something went wrong</h1>
        <p style={{ color: "#5e5a7a" }}>The page could not be shown. The fault was noted. Try again, or reload the page.</p>
        <button
          type="button"
          onClick={reset}
          style={{ marginTop: 16, padding: "10px 20px", borderRadius: 12, border: 0, background: "#5b3df5", color: "#fff", fontWeight: 600, cursor: "pointer" }}
        >
          Try again
        </button>
      </body>
    </html>
  );
}
