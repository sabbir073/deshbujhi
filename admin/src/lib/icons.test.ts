import { existsSync, readdirSync, readFileSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, it } from "vitest";

import { themes } from "./events";

const src = join(__dirname, "..");
const pictures = join(src, "..", "public");

function sourceFiles(folder: string): string[] {
  return readdirSync(folder, { withFileTypes: true }).flatMap((entry) => {
    const path = join(folder, entry.name);
    if (entry.isDirectory()) return sourceFiles(path);
    return /(?<!\.test)\.tsx?$/.test(entry.name) ? [path] : [];
  });
}

describe("icons", () => {
  // A missing file shows as nothing at all, so nobody notices it on the page.
  it("has a file for every icon the panel names", () => {
    const names = new Set<string>();
    for (const file of sourceFiles(src)) {
      const text = readFileSync(file, "utf8");
      for (const [, name] of text.matchAll(/(?:\bicon=|\bicon: |<Icon name=)"([a-z0-9_]+)"/g)) names.add(name!);
    }
    expect(names.size).toBeGreaterThan(20);
    expect([...names].filter((name) => !existsSync(join(pictures, "icons", `${name}.svg`)))).toEqual([]);
  });
});

describe("the looks of a special day", () => {
  it("each have a colour of their own", () => {
    for (const theme of themes) expect(theme.accent).toMatch(/^#[0-9a-f]{6}$/);
  });
});
