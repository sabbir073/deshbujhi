"use client";

import { asset } from "@/lib/assets";
import clsx from "clsx";
import Link from "next/link";
import { usePathname } from "next/navigation";

import { Icon } from "@/components/ui/Icon";
import { useCounts } from "@/lib/api/hooks";
import { bn } from "@/lib/format";

import { isActive, navItems } from "./nav";

export function Sidebar() {
  const pathname = usePathname();
  const { data: counts } = useCounts();

  return (
    <aside className="flex w-[244px] shrink-0 flex-col gap-4 overflow-y-auto border-r border-line bg-surface px-3.5 py-5">
      <Link href="/" className="flex items-center gap-2.5 px-2.5">
        {/* eslint-disable-next-line @next/next/no-img-element -- a small local drawing; the image optimiser adds nothing */}
        <img src={asset("/icons/mascot.svg")} alt="" width={32} height={32} />
        <span className="flex flex-col">
          <span className="font-display text-xl leading-6 font-bold text-ink">দেশ বুঝি</span>
          <span className="text-xs leading-4 font-semibold text-brand">Admin</span>
        </span>
      </Link>

      <nav aria-label="Pages" className="flex flex-col gap-0.5">
        {navItems.map((item) => {
          const active = isActive(item, pathname);
          const count = item.count ? (counts?.[item.count] ?? 0) : 0;
          return (
            <Link
              key={item.href}
              href={item.href}
              aria-current={active ? "page" : undefined}
              className={clsx(
                "flex h-[38px] items-center gap-2.5 rounded-control px-2.5 text-sm",
                active ? "bg-primary-soft font-semibold text-brand" : "text-ink-2 hover:bg-canvas",
              )}
            >
              <Icon name={item.icon} />
              <span className="flex-1">{item.label}</span>
              {count > 0 && (
                <span
                  className={clsx(
                    "inline-flex h-[21px] min-w-6 items-center justify-center rounded-full px-2 text-[11px] font-semibold",
                    item.count === "open_reports" ? "bg-danger-soft text-danger-strong" : "bg-gold-soft text-gold-strong",
                  )}
                >
                  {bn(count)}
                </span>
              )}
            </Link>
          );
        })}
      </nav>
    </aside>
  );
}
