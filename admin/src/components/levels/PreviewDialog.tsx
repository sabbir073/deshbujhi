import { asset } from "@/lib/assets";
import Image from "next/image";

import { Dialog } from "@/components/ui/Dialog";
import type { Level, LevelInput } from "@/lib/api/content";
import { bn } from "@/lib/format";

/** The level as its card looks in the app, with what is typed in the form right now. */
export function PreviewDialog({ level, value, onClose }: { level: Level; value: LevelInput; onClose: () => void }) {
  return (
    <Dialog open onClose={onClose} title="Preview in app" description="How the level card looks to a player.">
      <div lang="bn" className="mx-auto flex w-[280px] flex-col items-center gap-2 rounded-card bg-hero px-5 py-6 text-center">
        <Image src={asset(`/topics/${value.topic}.svg`)} alt="" width={120} height={120} unoptimized />
        <p className="text-[13px] font-semibold text-gold">লেভেল {bn(level.number)}</p>
        <p className="font-display text-[22px] leading-[28px] font-bold text-white">{value.title_bn || "—"}</p>
        {value.subtitle_bn && <p className="text-[13px] leading-[18px] text-white/80">{value.subtitle_bn}</p>}
        <p className="mt-1 text-xs text-white/70">
          {bn(level.rounds)} রাউন্ড · {bn(level.questions_per_round)} প্রশ্ন · {bn(Math.round(level.time_limit_seconds / 60))} মিনিট
        </p>
      </div>
    </Dialog>
  );
}
