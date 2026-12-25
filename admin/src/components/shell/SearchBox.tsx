"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import type { FormEvent } from "react";

import { Icon } from "@/components/ui/Icon";
import { mayLeave } from "@/lib/leaveGuard";
import { searchAddress, searchPlaces } from "@/lib/search";

/** The search of the top bar. Enter looks among the users, the list below it among the rest. */
export function SearchBox() {
  const router = useRouter();
  const [typed, setTyped] = useState("");
  const [open, setOpen] = useState(false);
  const words = typed.trim();

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const button = (event.nativeEvent as SubmitEvent).submitter;
    const place = searchPlaces.find((item) => item.path === button?.getAttribute("value")) ?? searchPlaces[0]!;
    if (words === "" || !mayLeave()) return;
    router.push(searchAddress(place.path, words));
    setTyped("");
    setOpen(false);
  }

  return (
    <form
      role="search"
      onSubmit={submit}
      onBlur={(event) => !event.currentTarget.contains(event.relatedTarget) && setOpen(false)}
      onKeyDown={(event) => event.key === "Escape" && setOpen(false)}
      className="relative w-[420px] min-w-0"
    >
      <label className="flex h-10 w-full items-center gap-2.5 rounded-control border border-line-strong bg-surface px-3.5 text-ink-3 focus-within:border-primary">
        <Icon name="search" />
        <input
          type="search"
          aria-label="Search users, questions and offices"
          placeholder="Search users, questions, offices…"
          maxLength={100}
          value={typed}
          onFocus={() => setOpen(true)}
          onChange={(event) => {
            setTyped(event.target.value);
            setOpen(true);
          }}
          className="h-full w-full min-w-0 bg-transparent text-sm text-ink outline-none placeholder:text-ink-3"
        />
      </label>
      {open && words !== "" && (
        // Without this the box loses the focus, and the list closes, before the click counts.
        <div onMouseDown={(event) => event.preventDefault()} className="absolute inset-x-0 z-20 mt-2 flex flex-col rounded-card border border-line bg-surface p-2 shadow-lg">
          {searchPlaces.map((place) => (
            <button
              key={place.path}
              type="submit"
              value={place.path}
              className="flex items-center gap-2.5 rounded-control px-3 py-2 text-left text-sm text-ink hover:bg-primary-soft"
            >
              <Icon name={place.icon} className="shrink-0 text-ink-3" />
              <span className="truncate">
                {place.label}: <span className="font-semibold">{words}</span>
              </span>
            </button>
          ))}
        </div>
      )}
    </form>
  );
}
