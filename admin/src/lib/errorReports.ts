import * as Sentry from "@sentry/browser";

// The address of the "admin" project in our own error tracker (GlitchTip). Not a secret.
const dsn = process.env.NEXT_PUBLIC_SENTRY_DSN ?? "";

let started = false;

/**
 * Sends the faults of the panel to our error tracker, so they can be fixed.
 * Without an address nothing is sent. Safe to call more than once.
 */
export function startErrorReports() {
  if (started || dsn === "") return;
  started = true;
  Sentry.init({
    dsn,
    environment: (process.env.NEXT_PUBLIC_ENVIRONMENT ?? "development").toLowerCase(),
    // A report says what broke, never who was signed in or what they typed.
    dataCollection: { userInfo: false, cookies: false, httpHeaders: false, httpBodies: [], urlQueryParams: false },
    // Faults only: no performance traces and no recordings of the screen.
    tracesSampleRate: 0,
  });
}

/** Reports a fault that was caught and shown to the member instead of breaking the page. */
export function reportError(error: unknown) {
  if (started) Sentry.captureException(error);
}
