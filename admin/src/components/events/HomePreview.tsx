/* eslint-disable @next/next/no-img-element -- small pictures from the Figma file and an uploaded one, served as they are */

import clsx from "clsx";
import { useState } from "react";

import { Icon } from "@/components/ui/Icon";
import { asset } from "@/lib/assets";
import type { ThemeLook } from "@/lib/events";
import { inkOn } from "@/lib/pictures";
import { cropAt, shadeOf } from "@/lib/scene";
import type { Scene } from "@/lib/scene";

type Props = {
  look: ThemeLook;
  /** Where the picture of the day is served, if it has one. */
  picture?: string | null;
  /** Where the see-through picture that stands on the scene is served, if there is one. */
  front?: string | null;
  scene: Scene;
  /** The name of the quiz on the event card. */
  title: string;
  /** The line the home screen greets the player with. */
  greeting: string;
  /** False shows the home screen in its everyday look, with only the event card on it. */
  themed: boolean;
};

/** The numbers of a made-up player, in the order of the app. */
const stats = [
  { icon: "local_fire_department_f", value: "১৩" },
  { icon: "paid_f", value: "৩৪০" },
  { icon: "bolt", value: "১,২৫০" },
  { icon: "shield_f", value: "২" },
];

/** The app makes a long name smaller until it fits. */
const LONG_NAME = 14;

/**
 * The home screen of the app while an event runs. The parts and sizes are those of
 * HomeScreen.kt and EventArt.kt, scaled to 62%.
 */
export function HomePreview({ look, picture, front, scene, title, greeting, themed }: Props) {
  // The shape of the picture, known once it has loaded.
  const [shape, setShape] = useState(1);
  const crop = cropAt(shape, scene.focus_x, scene.focus_y);
  const name = title || "ইভেন্টের নাম";
  // Without a picture the app draws its own dark sky, where the texts are always light.
  const text = themed && picture ? scene.text_on_image : "light";
  const shade = shadeOf(look.accent, picture ? scene.shade_color : "", text);
  // The app shades the top of the picture in the same way, so the text on it can be read.
  const veil = `linear-gradient(color-mix(in srgb, ${shade} ${text === "dark" ? 60 : 75}%, transparent), transparent 60%)`;
  const ink = text === "dark" ? "text-[#14103a]" : "text-white";
  return (
    <div className="flex flex-col items-center gap-2.5">
      <p className="text-[13px] leading-[18px] text-ink-2">Home during the event</p>
      <div lang="bn" className="relative flex h-[567px] w-[255px] flex-col overflow-hidden rounded-[24px] bg-canvas">
        <div
          className="absolute inset-x-0 top-0 h-[290px]"
          style={{ backgroundImage: themed ? `linear-gradient(${shade}, ${look.accent})` : "linear-gradient(#2a1b7a, #4326e8)" }}
        >
          {themed && picture && (
            <img
              src={picture}
              alt=""
              className="absolute inset-0 h-full w-full object-cover"
              style={{ objectPosition: `${crop.x * 100}% ${crop.y * 100}%` }}
              onLoad={({ currentTarget }) => setShape(currentTarget.naturalWidth / currentTarget.naturalHeight || 1)}
            />
          )}
          {themed && <div className="absolute inset-0" style={{ background: veil }} />}
          {themed && front && <img src={front} alt="" className="absolute right-[10px] bottom-[20px] h-[84px] max-w-[160px] object-contain object-right-bottom" />}
          {themed && !front && scene.mood === "festive" && <img src={asset("/icons/mascot.svg")} alt="" className="absolute right-[17px] bottom-[48px] size-[72px]" />}
        </div>

        <div className={clsx("relative flex h-[22px] shrink-0 items-center justify-between px-[15px]", ink)}>
          <span className="text-[8.7px] leading-3 font-semibold">৯:৪১</span>
          <img src={asset("/preview/system-icons-white.svg")} alt="" className={clsx(text === "dark" && "brightness-0")} />
        </div>
        <div className={clsx("relative flex shrink-0 items-center gap-2.5 px-[13px] pt-1", ink)}>
          <img src={asset("/preview/avatar-ayesha.svg")} alt="" />
          {stats.map((stat) => (
            <span key={stat.icon} className="flex items-center gap-[3px] text-[10px] leading-3 font-semibold">
              <Icon name={stat.icon} size={12} className="text-[#ffc21f]" />
              {stat.value}
            </span>
          ))}
        </div>
        <div className={clsx("relative h-[214px] shrink-0 px-[15px] pt-[9px] font-display", ink)}>
          <p className="truncate text-[11.8px] leading-4 font-bold">{themed ? greeting || "শুভ সকাল" : "লেভেল ৩ · আজ বাকি"}</p>
          <p className={clsx("font-extrabold break-words", themed && name.length > LONG_NAME ? "line-clamp-3 text-[22px] leading-[30px]" : "text-[32px] leading-[39px]")}>
            {themed ? name : "নাগরিক সেবা"}
          </p>
        </div>

        <div className="relative flex flex-1 flex-col gap-2 rounded-t-[20px] bg-canvas px-[15px] pt-[14px]">
          <div className="flex items-center gap-2 rounded-[15px] p-2.5" style={{ backgroundColor: look.accent, color: inkOn(look.accent) }}>
            <span className="flex size-[35px] shrink-0 overflow-hidden rounded-[4px] bg-white p-[3px]">
              {picture ? (
                <img src={picture} alt="" className="h-full w-full object-cover" />
              ) : (
                <span className="h-full w-full" style={{ backgroundColor: look.accent }} />
              )}
            </span>
            <span className="flex min-w-0 flex-col">
              <span className="font-display text-[13px] leading-[17px] font-bold break-words">{name}</span>
              <span className="text-[9.3px] leading-3">১০ প্রশ্ন, আজ শেষ দিন</span>
            </span>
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
