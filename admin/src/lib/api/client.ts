import createClient from "openapi-fetch";

import type { components, paths } from "./schema";

export type Schemas = components["schemas"];
export type Member = Schemas["Member"];
export type Role = Schemas["Role"];
export type Permission = Schemas["Permission"];
export type Session = Schemas["Session"];
export type AppSettings = Schemas["AppSettings"];
export type AuditEntry = Schemas["AuditEntry"];
export type Overview = Schemas["Overview"];

/**
 * The API under the panel's own address. The session lives in an HttpOnly cookie,
 * and the header shows the API that the request came from the panel's own script.
 */
export const api = createClient<paths>({
  baseUrl: "/",
  credentials: "same-origin",
  headers: { "X-Admin-Request": "1" },
});

/** A refusal of the API, with the stable code the panel turns into words. */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly code: string,
    readonly detail: string,
  ) {
    super(code);
    this.name = "ApiError";
  }
}

type Result<T> = { data?: T; error?: unknown; response: Response };

/** Gives the body of a successful answer, or throws the refusal as an ApiError. */
export async function unwrap<T>(call: Promise<Result<T>>): Promise<T> {
  let result: Result<T>;
  try {
    result = await call;
  } catch {
    throw new ApiError(0, "offline", "");
  }
  if (result.response.ok) return result.data as T;

  const problem = (result.error ?? {}) as Partial<Schemas["Problem"]>;
  throw new ApiError(result.response.status, problem.code ?? "internal_error", problem.detail ?? "");
}
