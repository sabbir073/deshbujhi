import { describe, expect, it } from "vitest";

import { searchAddress } from "./search";

describe("searchAddress", () => {
  it("carries any words to the page unharmed", () => {
    const address = searchAddress("/questions", " জন্ম & নিবন্ধন #1 ");
    expect(address.startsWith("/questions?search=")).toBe(true);
    expect(new URLSearchParams(address.split("?")[1]).get("search")).toBe("জন্ম & নিবন্ধন #1");
  });
});
