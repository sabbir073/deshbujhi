import { describe, expect, it, vi } from "vitest";

import { holdUnsaved, mayDiscard, mayLeave } from "./leaveGuard";

describe("leaving a form", () => {
  it("asks only while a form has unsaved changes", () => {
    const ask = vi.fn(() => false);
    expect(mayLeave(ask)).toBe(true);
    const first = holdUnsaved();
    const second = holdUnsaved();
    expect(mayLeave(ask)).toBe(false);
    expect(ask).toHaveBeenCalledTimes(1);
    first();
    expect(mayLeave(() => true)).toBe(true);
    expect(mayLeave(ask)).toBe(false);
    second();
    expect(mayLeave(ask)).toBe(true);
  });

  it("asks before one changed window is closed", () => {
    expect(mayDiscard(false, () => false)).toBe(true);
    expect(mayDiscard(true, () => false)).toBe(false);
    expect(mayDiscard(true, () => true)).toBe(true);
  });
});
