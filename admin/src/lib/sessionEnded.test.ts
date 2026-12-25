import { describe, expect, it } from "vitest";

import { ApiError } from "./api/client";
import { isSessionOver } from "./sessionEnded";

describe("isSessionOver", () => {
  it("knows an ended session from other refusals", () => {
    expect(isSessionOver(new ApiError(401, "unauthorized", ""))).toBe(true);
    expect(isSessionOver(new ApiError(401, "wrong_code", ""))).toBe(false);
    expect(isSessionOver(new ApiError(403, "not_allowed", ""))).toBe(false);
    expect(isSessionOver(new Error("x"))).toBe(false);
  });
});
