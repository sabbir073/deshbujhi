import { Avatar } from "@/components/ui/Avatar";
import { Badge } from "@/components/ui/Badge";
import { Dialog } from "@/components/ui/Dialog";
import type { Player } from "@/lib/api/players";
import { bn } from "@/lib/format";
import { avatarTone, leagueName, streakDays } from "@/lib/players";

/** One number of the card with its name under it. */
function Fact({ value, label }: { value: string; label: string }) {
  return (
    <div className="flex flex-col items-center gap-0.5 rounded-control bg-canvas px-2 py-3">
      <span lang="bn" className="font-display text-xl leading-6 font-bold text-ink">
        {value}
      </span>
      <span className="text-xs text-ink-2">{label}</span>
    </div>
  );
}

/** What other players see of this player in the app: the name, the level and what they earned. */
export function ProfileCardDialog({ player, onClose }: { player: Player; onClose: () => void }) {
  return (
    <Dialog open onClose={onClose} title="Profile card" description="What other players see of this player in the app.">
      <div className="flex flex-col gap-4">
        <div className="flex items-center gap-3">
          <Avatar name={player.name} tone={avatarTone(player.id)} picture={player.avatar} />
          <div className="flex min-w-0 flex-col">
            <span className="truncate text-base leading-[22px] font-semibold text-ink">{player.name}</span>
            <span className="truncate text-[13px] text-ink-3">@{player.username}</span>
          </div>
          <span className="flex-1" />
          <Badge tone="primary">{leagueName(player.league_tier)}</Badge>
        </div>
        <div className="grid grid-cols-4 gap-2">
          <Fact value={bn(player.level)} label="Level" />
          <Fact value={bn(player.stars)} label="Stars" />
          <Fact value={streakDays(player.streak_best)} label="Best streak" />
          <Fact value={bn(player.badges)} label="Badges" />
        </div>
        <p className="text-xs text-ink-3">
          The card shows no e-mail address, no district and no class. A guest has no card until they sign in with Google.
        </p>
      </div>
    </Dialog>
  );
}
