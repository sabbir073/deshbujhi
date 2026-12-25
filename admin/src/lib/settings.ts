import type { AppSettings } from "./api/client";

/** A whole number from a number box. An empty box gives NaN, which cannot be saved. */
export function wholeNumber(text: string): number {
  return Number.parseInt(text, 10);
}

/** A number as a box shows it: a box that was emptied stays empty instead of turning into 0. */
export function numberText(value: number): number | "" {
  return Number.isNaN(value) ? "" : value;
}

const between = (value: number, least: number, most: number) => value >= least && value <= most;
const goodLink = (link: string) => link.trim() === "" || /^https:\/\/\S+$/.test(link.trim());

/**
 * The first setting that cannot be saved, by the name the API gives it. The API checks the same
 * rules (invalidSetting in settings_handlers.go); here they keep the save button from being pressed.
 */
export function invalidSetting({ versions, game, map, sky, links }: AppSettings): string | undefined {
  const checks: [string, boolean][] = [
    ["versions.latest_name", versions.latest_name.trim() !== ""],
    ["versions.latest_code", versions.latest_code >= 1],
    ["versions.suggest_code", between(versions.suggest_code, 1, versions.latest_code)],
    ["versions.min_code", between(versions.min_code, 1, versions.suggest_code)],
    ["game.report_reward_coins", between(game.report_reward_coins, 0, 1000)],
    ["map.per_million", between(map.per_million, 1, 1_000_000)],
    ["map.least", between(map.least, 1, 1_000_000)],
    ["map.step", between(map.step, 2, 10)],
    ["sky.storm_wind", between(sky.storm_wind, 1, 60)],
    ["sky.windy", between(sky.windy, 1, 60)],
    ["sky.heat", between(sky.heat, 20, 60)],
    ["sky.cold", between(sky.cold, -10, 25) && sky.cold < sky.heat],
    ["links.privacy_url", goodLink(links.privacy_url)],
    ["links.delete_url", goodLink(links.delete_url)],
  ];
  return checks.find(([, fine]) => !fine)?.[0];
}

/** What a save does to players that the member should know before confirming it. */
export function saveWarnings(before: AppSettings, after: AppSettings): string[] {
  const warnings: string[] = [];
  if (after.maintenance.enabled && !before.maintenance.enabled) {
    warnings.push("You are turning maintenance mode on. Nobody can play until it is turned off again.");
  }
  if (after.versions.min_code > before.versions.min_code) {
    warnings.push(`Players with a version below code ${after.versions.min_code} cannot play until they update the app.`);
  }
  const { map: was } = before;
  const { map: is } = after;
  if (is.per_million > was.per_million || is.least > was.least || is.step > was.step) {
    warnings.push("You are raising the numbers of the map of light. Districts that are lit now can go dark again.");
  }
  return warnings;
}
