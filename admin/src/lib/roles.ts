import type { Permission, Role } from "./api/client";

export const roles: Role[] = ["owner", "editor", "reviewer", "support"];

export const roleLabels: Record<Role, string> = {
  owner: "Owner",
  editor: "Editor",
  reviewer: "Reviewer",
  support: "Support",
};

/** The permission table of the team page, in the order it is shown. */
export const permissionRows: { permission: Permission; label: string }[] = [
  { permission: "write_questions", label: "Write and edit questions" },
  { permission: "approve_questions", label: "Approve questions" },
  { permission: "publish_levels", label: "Publish levels" },
  { permission: "messaging", label: "Announcements, banners, push" },
  { permission: "player_support", label: "Player support actions" },
  { permission: "team_settings", label: "Team and app settings" },
];

/**
 * What each role may do. The API decides; this copy only draws the table
 * and must say the same as rolePermissions in backend/internal/adminapi/session.go.
 */
export const rolePermissions: Record<Role, Permission[]> = {
  owner: ["write_questions", "approve_questions", "publish_levels", "messaging", "player_support", "team_settings"],
  editor: ["write_questions", "messaging"],
  reviewer: ["approve_questions"],
  support: ["player_support"],
};
