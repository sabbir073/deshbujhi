import { asset } from "@/lib/assets";
/* eslint-disable @next/next/no-img-element -- small pictures from the Figma file, served as they are */

type Notification = { when: string; title: string; body?: string };

// Two automatic pushes the player may already have, so the new one is seen among the others.
const earlier: Notification[] = [
  { when: "১ ঘণ্টা আগে", title: "আজকের চ্যালেঞ্জ তৈরি ⚡", body: "৮,২১০ জন খেলেছে। আপনি কি সেরা ১০%-এ আসবেন?" },
  { when: "গতকাল", title: "বিজয় দিবস কুইজ আসছে", body: "১৬ ডিসেম্বর বিশেষ ব্যাজ জেতার সুযোগ।" },
];

function Card({ when, title, body }: Notification) {
  return (
    <div className="flex w-full items-start gap-[7px] rounded-[15px] bg-white/[0.94] p-[9px]">
      <div className="flex size-[25px] shrink-0 items-center justify-center rounded-[7px] bg-[linear-gradient(135deg,#6a4bff_14%,#2a1b7a_86%)]">
        <img src={asset("/icons/mascot.svg")} alt="" className="size-[19px]" />
      </div>
      <div className="flex min-w-0 flex-1 flex-col gap-px">
        <p className="text-[8.7px] leading-3 font-semibold text-ink-2">
          দেশ বুঝি <span className="text-[7.4px] font-medium text-ink-3">· {when}</span>
        </p>
        <p className="text-[10px] leading-[15px] font-semibold break-words text-ink">{title}</p>
        {body && <p className="text-[8.7px] leading-[14px] text-ink-2">{body}</p>}
      </div>
    </div>
  );
}

type Props = {
  /** The title in the composer. Empty shows a placeholder. */
  title: string;
  /** The clock of the phone at the moment the push arrives. */
  clock: { time: string; day: string };
};

/** A phone's lock screen at the size of the Figma preview, with the push on top of two earlier ones. */
export function LockScreenPreview({ title, clock }: Props) {
  return (
    <div className="flex flex-col items-center gap-2.5">
      <p className="text-[13px] leading-[18px] font-semibold text-ink-2">Lock screen preview</p>
      <div lang="bn" className="flex h-[567px] w-[255px] flex-col overflow-hidden rounded-3xl bg-[linear-gradient(180deg,#2a1b7a,#120f2a)]">
        <div className="flex h-[22px] shrink-0 items-center justify-between px-[15px]">
          <span className="text-[8.7px] leading-3 font-semibold text-white">৯:৪১</span>
          <img src={asset("/preview/system-icons-white.svg")} alt="" width={38} height={9} />
        </div>
        <div className="flex min-h-0 flex-1 flex-col items-center gap-[7px] px-[15px] pt-[25px] pb-2.5">
          <p className="font-display text-[21px] leading-[26px] font-extrabold text-white">{clock.time}</p>
          <p className="text-[10px] leading-4 text-white/80">{clock.day}</p>
          <div className="h-[37px] shrink-0" />
          <Card when="এখন" title={title || "শিরোনাম"} />
          {earlier.map((notification) => (
            <Card key={notification.when} {...notification} />
          ))}
        </div>
        <div className="flex h-[15px] shrink-0 items-center justify-center">
          <div className="h-[2.5px] w-[67px] rounded-full bg-white" />
        </div>
      </div>
    </div>
  );
}
