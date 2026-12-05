import { Badge } from "@/components/ui/Badge";
import type { Schemas } from "@/lib/api/client";

/** "Live", "Needs 38 more" or "Draft". */
export function LevelStatusBadge({ status, missing }: { status: Schemas["LevelStatus"]; missing: number }) {
  if (status === "live") return <Badge tone="success">Live</Badge>;
  if (status === "needs_questions") return <Badge tone="gold">Needs {missing} more</Badge>;
  return <Badge tone="neutral">Draft</Badge>;
}
