import { Avatar } from "@/components/ui/Avatar";
import { Card, CardTitle } from "@/components/ui/Card";
import type { AuditEntry } from "@/lib/api/client";
import { ago } from "@/lib/format";
import { roleLabels } from "@/lib/roles";

/** The latest changes the team made, newest first. */
export function ActivityCard({ entries }: { entries: AuditEntry[] }) {
  return (
    <Card className="self-start">
      <CardTitle>Recent team activity</CardTitle>
      {entries.length === 0 && <p className="mt-3 text-[13px] text-ink-3">Nothing has been changed yet.</p>}
      <ul className="mt-3 flex flex-col gap-3">
        {entries.map((entry) => (
          <li key={entry.id} className="flex items-center gap-2.5">
            <Avatar name={entry.member_name} size={28} />
            <div className="min-w-0">
              <p className="text-[13px] leading-[18px] font-semibold text-ink">
                {roleLabels[entry.role]} {lowerFirst(entry.summary)}
              </p>
              <p className="text-xs leading-[17px] text-ink-3">{ago(entry.at)}</p>
            </div>
          </li>
        ))}
      </ul>
    </Card>
  );
}

/** "Published level 20" reads as "Owner published level 20" after the role. */
function lowerFirst(text: string): string {
  return text.charAt(0).toLowerCase() + text.slice(1);
}
