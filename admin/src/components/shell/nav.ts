/** The pages of the panel, in the order of the side bar. */
export type NavItem = {
  href: string;
  label: string;
  icon: string;
  /** Which number of the API's counts is shown beside the label. */
  count?: "review_queue" | "open_reports";
};

export const navItems: NavItem[] = [
  { href: "/", label: "Overview", icon: "home" },
  { href: "/users", label: "Users", icon: "group" },
  { href: "/levels", label: "Levels", icon: "style" },
  { href: "/questions", label: "Questions", icon: "quiz" },
  { href: "/review", label: "Review queue", icon: "task_alt", count: "review_queue" },
  { href: "/sources", label: "Sources", icon: "menu_book" },
  { href: "/offices", label: "Offices", icon: "account_balance" },
  { href: "/reports", label: "Reports", icon: "flag", count: "open_reports" },
  { href: "/announcements", label: "Announcements", icon: "campaign" },
  { href: "/events", label: "Special days", icon: "celebration" },
  { href: "/splash", label: "Opening screen", icon: "wallpaper" },
  { href: "/daily", label: "Daily challenge", icon: "bolt" },
  { href: "/push", label: "Push", icon: "notifications" },
  { href: "/leaderboards", label: "Leaderboards", icon: "trophy" },
  { href: "/classrooms", label: "Classrooms", icon: "school" },
  { href: "/team", label: "Team & audit", icon: "person" },
  { href: "/settings", label: "Settings", icon: "settings" },
];

/** True when a path belongs to a page of the side bar. */
export function isActive(item: NavItem, pathname: string): boolean {
  if (item.href === "/") return pathname === "/";
  return pathname === item.href || pathname.startsWith(`${item.href}/`);
}
