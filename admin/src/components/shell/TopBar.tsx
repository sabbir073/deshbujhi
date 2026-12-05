"use client";

import Link from "next/link";
import { useState } from "react";

import { Avatar } from "@/components/ui/Avatar";
import { Badge } from "@/components/ui/Badge";
import { Icon } from "@/components/ui/Icon";
import type { Member } from "@/lib/api/client";
import { useSignOut } from "@/lib/api/hooks";
import { roleLabels } from "@/lib/roles";

/** Which server the panel talks to, so nobody edits production by mistake. */
const environment = process.env.NEXT_PUBLIC_ENVIRONMENT ?? "Development";

export function TopBar({ member }: { member: Member }) {
  const [menuOpen, setMenuOpen] = useState(false);
  const signOut = useSignOut();

  return (
    <header className="flex shrink-0 items-center justify-between gap-6 border-b border-line bg-surface px-8 py-3">
      <label className="flex h-10 w-[420px] max-w-full items-center gap-2.5 rounded-control border border-line-strong bg-surface px-3.5 text-ink-3 focus-within:border-primary">
        <Icon name="search" />
        <input
          type="search"
          aria-label="Search"
          placeholder="Search users, questions, offices…"
          className="h-full w-full bg-transparent text-sm text-ink outline-none placeholder:text-ink-3"
        />
      </label>

      <div className="flex items-center gap-4">
        <Badge tone={environment === "Production" ? "success" : "gold"}>{environment}</Badge>
        <Link href="/reports" aria-label="Reports" className="inline-flex size-8 items-center justify-center rounded-control text-ink-2 hover:bg-canvas">
          <Icon name="notifications" size={20} />
        </Link>

        <div className="relative">
          <button
            type="button"
            aria-haspopup="menu"
            aria-expanded={menuOpen}
            onClick={() => setMenuOpen((open) => !open)}
            className="flex items-center gap-2.5 rounded-control py-0.5 pr-1 text-left"
          >
            <Avatar name={member.name} tone="gold" />
            <span className="flex flex-col">
              <span className="text-[13px] leading-[18px] font-semibold text-ink">{member.name}</span>
              <span className="text-xs leading-4 text-ink-3">{member.note || roleLabels[member.role]}</span>
            </span>
          </button>

          {menuOpen && (
            <>
              <button type="button" aria-label="Close menu" className="fixed inset-0 z-10 cursor-default" onClick={() => setMenuOpen(false)} />
              <div role="menu" className="absolute right-0 z-20 mt-2 w-60 rounded-card border border-line bg-surface p-2 shadow-lg">
                <p className="truncate px-3 py-2 text-xs text-ink-3">{member.email}</p>
                <button
                  type="button"
                  role="menuitem"
                  disabled={signOut.isPending}
                  onClick={() => signOut.mutate()}
                  className="w-full rounded-control px-3 py-2 text-left text-sm font-semibold text-danger-strong hover:bg-danger-soft"
                >
                  Sign out
                </button>
              </div>
            </>
          )}
        </div>
      </div>
    </header>
  );
}
