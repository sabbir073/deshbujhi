/* eslint-disable @next/next/no-img-element -- small pictures from the Figma file, served as they are */

import { asset } from "@/lib/assets";
import type { CSSProperties } from "react";

import type { ThemeLook } from "@/lib/events";

type Props = {
  look: ThemeLook;
  /** The name of the quiz on the event card. */
  title: string;
  /** The line the home screen greets the player with. */
  greeting: string;
  /** False shows the home screen in its everyday colours, with only the event card on it. */
  themed: boolean;
};

/**
 * The home screen of the app while an event runs, at the size of the Figma preview.
 * The sizes are the app's own, scaled to 62%.
 */
export function HomePreview({ look, title, greeting, themed }: Props) {
  const top: CSSProperties = { backgroundImage: `linear-gradient(${look.calm ? 180 : 144}deg, ${look.from} 14%, ${look.to} 86%)` };
  return (
    <div className="flex flex-col items-center gap-2.5">
      <p className="text-[13px] leading-[18px] text-ink-2">Home during the event</p>
      <div lang="bn" className="relative flex h-[567px] w-[255px] flex-col overflow-hidden rounded-[24px] bg-canvas">
        {themed && (
          <>
            <div className="absolute inset-x-0 top-0 h-[186px] rounded-b-[22px]" style={top} />
            {look.disc && <div className="absolute top-[25px] left-[167px] size-[93px] rounded-full" style={{ backgroundColor: look.disc }} />}
          </>
        )}

        <div className={`relative flex h-[22px] shrink-0 items-center justify-between px-[15px] ${themed ? "text-white" : "text-ink"}`}>
          <span className="text-[8.7px] leading-3 font-semibold">৯:৪১</span>
          <img src={asset("/preview/system-icons-white.svg")} alt="" className={themed ? undefined : "invert"} />
        </div>

        <div className="relative flex flex-1 flex-col gap-2.5 px-[15px] pt-[5px]">
          <div className="flex items-center gap-[7px]">
            <img src={asset("/preview/avatar-ayesha.svg")} alt="" />
            <div className="flex min-w-0 flex-col">
              <span className={`truncate text-[8px] leading-3 ${themed ? "text-white/85" : "text-ink-2"}`}>{greeting || "শুভ সকাল"}</span>
              <span className={`font-display text-[11px] leading-4 font-bold ${themed ? "text-white" : "text-ink"}`}>আয়েশা</span>
            </div>
          </div>
          <img src={asset("/preview/home-pills.png")} alt="" width={146} height={22} />

          <div className="flex items-center gap-[5px] rounded-[17px] bg-surface p-[11px] shadow-[0_5px_15px_rgba(42,27,122,0.1)]">
            <div className="flex min-w-0 flex-1 flex-col items-start gap-1">
              <span
                className="rounded-full px-1.5 py-0.5 text-[7.4px] leading-[10px] font-semibold"
                style={{ backgroundColor: look.chip, color: look.chipText }}
              >
                আজ শেষ দিন
              </span>
              <span className="max-w-full font-display text-[13.6px] leading-[19px] font-bold break-words text-ink">{title || "ইভেন্টের নাম"}</span>
              <span className="text-[8px] leading-3 text-ink-2">সীমিত ব্যাজ জিতুন</span>
              <span className="flex h-[27px] w-[74px] items-center justify-center rounded-[9px] bg-success text-[8.7px] leading-3 font-semibold text-white shadow-[0_2.5px_0_var(--color-success-strong)]">
                খেলুন
              </span>
            </div>
            <img src={asset(`/events/mascot_${look.value}.svg`)} alt="" className="size-[74px] shrink-0" />
          </div>

          <img src={asset("/preview/home-continue.png")} alt="" width={226} height={52} />
        </div>

        <img src={asset("/preview/phone-nav.png")} alt="" width={255} height={50} className="relative block shrink-0" />
        <div className="relative flex h-[15px] shrink-0 items-center justify-center bg-surface">
          <span className="h-[2.5px] w-[67px] rounded-full bg-ink" />
        </div>
      </div>
    </div>
  );
}
