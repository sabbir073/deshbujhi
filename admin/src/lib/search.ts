/** Where the search of the top bar can look. The pages read the words from their address. */
export const searchPlaces = [
  { path: "/users", label: "Users", icon: "group" },
  { path: "/questions", label: "Questions", icon: "quiz" },
  { path: "/offices", label: "Offices", icon: "account_balance" },
];

/** "/offices?search=city+council" */
export function searchAddress(path: string, words: string): string {
  return `${path}?${new URLSearchParams({ search: words.trim() })}`;
}
