import { Badge } from "@/components/ui/Badge";
import { Table, Td, Th } from "@/components/ui/Table";
import type { Schemas } from "@/lib/api/client";
import { bn, bnPercent } from "@/lib/format";

function StatusBadge({ level }: { level: Schemas["OverviewLevel"] }) {
  if (level.status === "live") return <Badge tone="success">Live</Badge>;
  if (level.status === "needs_questions") return <Badge tone="gold">Needs {level.missing} more</Badge>;
  return <Badge tone="neutral">Draft</Badge>;
}

/** Every level with the players standing on it and how often its rounds are passed. */
export function LevelsTable({ levels }: { levels: Schemas["OverviewLevel"][] }) {
  return (
    <Table className="self-start">
      <thead>
        <tr>
          <Th>Level</Th>
          <Th className="w-[122px]">Players on it</Th>
          <Th className="w-[102px]">Pass rate</Th>
          <Th className="w-[126px]">Status</Th>
        </tr>
      </thead>
      <tbody>
        {levels.map((level) => (
          <tr key={level.number}>
            <Td className="font-semibold text-ink">
              {bn(level.number)} · {level.title_bn}
            </Td>
            <Td>{level.status === "live" ? bn(level.players) : "—"}</Td>
            <Td>{level.pass_percent === null ? "—" : bnPercent(level.pass_percent)}</Td>
            <Td className="py-[11px]">
              <StatusBadge level={level} />
            </Td>
          </tr>
        ))}
        {levels.length === 0 && (
          <tr>
            <Td colSpan={4}>No levels yet.</Td>
          </tr>
        )}
      </tbody>
    </Table>
  );
}
