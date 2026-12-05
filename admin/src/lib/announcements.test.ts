import { describe, expect, it } from "vitest";

import {
  buttonChoice,
  buttonLabel,
  buttons,
  emptyDraft,
  extras,
  fromDhakaField,
  isComplete,
  sendTime,
  toDhakaField,
  toDraft,
  toInput,
  waitsForItsTime,
} from "./announcements";

// Noon in Dhaka on Friday 4 December 2026.
const now = new Date("2026-12-04T06:00:00Z");

describe("the button of a message", () => {
  it("is offered with what it does", () => {
    expect(buttons.map(buttonChoice)).toEqual([
      "No button",
      "এখনই খেলুন → opens the current level",
      "ইভেন্ট দেখুন → opens the event quiz",
      "রিমাইন্ডার চালু করুন → turns the daily reminder on",
    ]);
  });

  it("falls back to OK in the preview when the message has none", () => {
    expect(buttonLabel("play")).toBe("এখনই খেলুন");
    expect(buttonLabel("none")).toBe("ঠিক আছে");
  });
});

describe("the send time", () => {
  it("is read and written on the Dhaka clock", () => {
    expect(toDhakaField("2026-12-05T13:00:00Z")).toBe("2026-12-05T19:00");
    expect(fromDhakaField("2026-12-05T19:00")).toBe("2026-12-05T13:00:00.000Z");
    expect(fromDhakaField("")).toBeUndefined();
  });

  it("is said the way people say it", () => {
    expect(sendTime("2026-12-05T13:00:00Z")).toBe("৫ ডিসেম্বর, সন্ধ্যা ৭টা");
    expect(sendTime("2026-12-05T03:05:00Z")).toBe("৫ ডিসেম্বর, সকাল ৯:০৫");
  });

  it("decides whether a message waits", () => {
    expect(waitsForItsTime({ ...emptyDraft, sendAt: "2026-12-05T19:00" }, now)).toBe(true);
    expect(waitsForItsTime({ ...emptyDraft, sendAt: "2026-12-04T11:00" }, now)).toBe(false);
    expect(waitsForItsTime(emptyDraft, now)).toBe(false);
  });
});

describe("the composer", () => {
  const draft = { ...emptyDraft, title: " ৩টি নতুন লেভেল! ", body: "ভূমি ও সম্পত্তি", sendAt: "2026-12-05T19:00" };

  it("needs a title and a text", () => {
    expect(isComplete(emptyDraft)).toBe(false);
    expect(isComplete({ ...emptyDraft, title: "ক", body: "  " })).toBe(false);
    expect(isComplete(draft)).toBe(true);
  });

  it("sends what was written, trimmed", () => {
    expect(toInput(draft, false)).toEqual({
      title_bn: "৩টি নতুন লেভেল!",
      body_bn: "ভূমি ও সম্পত্তি",
      button: "play",
      audience: "all",
      send_at: "2026-12-05T13:00:00.000Z",
      popup: true,
      push: true,
      pinned: false,
      draft: false,
    });
    expect(toInput(emptyDraft, true).send_at).toBeUndefined();
  });

  it("opens a saved message again and drops a time that has passed", () => {
    const saved = {
      id: "1",
      title_bn: "ক",
      body_bn: "খ",
      button: "event",
      audience: "guests",
      send_at: "2026-12-05T13:00:00Z",
      popup: false,
      push: false,
      pinned: true,
      status: "scheduled",
      written_by: "Editor S",
      readers: 0,
    } as const;
    expect(toDraft(saved, now)).toEqual({
      title: "ক",
      body: "খ",
      button: "event",
      audience: "guests",
      sendAt: "2026-12-05T19:00",
      popup: false,
      push: false,
      pinned: true,
    });
    expect(toDraft({ ...saved, send_at: "2026-12-01T13:00:00Z" }, now).sendAt).toBe("");
  });
});

describe("extras", () => {
  it("names what a message also does", () => {
    expect(extras({ popup: true, push: true, pinned: true })).toBe("Pop-up · Push · Pinned");
    expect(extras({ popup: false, push: false, pinned: false })).toBe("—");
  });
});
