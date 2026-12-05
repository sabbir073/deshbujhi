import { Badge } from "@/components/ui/Badge";
import type { Tone } from "@/components/ui/Badge";
import type { Role } from "@/lib/api/client";
import { roleLabels } from "@/lib/roles";

/** The colour that stands for a role, on badges and avatars alike. */
export const roleTones: Record<Role, Extract<Tone, "gold" | "primary" | "success" | "neutral">> = {
  owner: "gold",
  editor: "primary",
  reviewer: "success",
  support: "neutral",
};

export function RoleBadge({ role }: { role: Role }) {
  return <Badge tone={roleTones[role]}>{roleLabels[role]}</Badge>;
}
