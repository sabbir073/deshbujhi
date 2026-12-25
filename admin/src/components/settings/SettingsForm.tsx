"use client";

import { Card, CardTitle } from "@/components/ui/Card";
import { SelectField, TextField } from "@/components/ui/Field";
import { Switch } from "@/components/ui/Switch";
import type { AppSettings, Schemas } from "@/lib/api/client";
import { bn, hourLabel } from "@/lib/format";

type Props = {
  value: AppSettings;
  onChange: (value: AppSettings) => void;
  /** True for members whose role may look but not change. */
  readOnly: boolean;
};

const hours = Array.from({ length: 24 }, (_, hour) => hour);
const MAX_FREE_SHIELDS = 7;
const shieldCounts = Array.from({ length: MAX_FREE_SHIELDS + 1 }, (_, count) => count);

const featureRows: { key: keyof Schemas["FeatureSettings"]; label: string }[] = [
  { key: "duels", label: "Duels" },
  { key: "classroom", label: "Classroom mode" },
  { key: "district_board", label: "District leaderboard" },
  { key: "daily_percent", label: "“X% got this right” in daily challenge" },
  { key: "review_prompt", label: "In-app review prompt after level-up" },
  { key: "english", label: "English interface" },
];

const skyRows: { key: "windy" | "storm_wind" | "heat" | "cold"; label: string; unit: string }[] = [
  { key: "windy", label: "Windy from", unit: "m/s" },
  { key: "storm_wind", label: "Storm with rain from", unit: "m/s" },
  { key: "heat", label: "Heat wave from", unit: "°C" },
  { key: "cold", label: "Cold wave up to", unit: "°C" },
];

/** A whole number from a number box. An empty or broken entry counts as zero, which the API then refuses. */
function wholeNumber(text: string): number {
  const value = Number.parseInt(text, 10);
  return Number.isNaN(value) ? 0 : value;
}

/** Every setting of the app, grouped as on the design: versions, maintenance, game numbers, map, sky, features, links. */
export function SettingsForm({ value, onChange, readOnly }: Props) {
  const { versions, maintenance, game, features, map, sky, links } = value;

  // One helper per group keeps each field to a single line.
  const setVersions = (change: Partial<Schemas["VersionSettings"]>) => onChange({ ...value, versions: { ...versions, ...change } });
  const setMaintenance = (change: Partial<Schemas["MaintenanceSettings"]>) =>
    onChange({ ...value, maintenance: { ...maintenance, ...change } });
  const setGame = (change: Partial<Schemas["GameSettings"]>) => onChange({ ...value, game: { ...game, ...change } });
  const setFeatures = (change: Partial<Schemas["FeatureSettings"]>) => onChange({ ...value, features: { ...features, ...change } });
  const setMap = (change: Partial<Schemas["MapSettings"]>) => onChange({ ...value, map: { ...map, ...change } });
  const setSky = (change: Partial<Schemas["SkySettings"]>) => onChange({ ...value, sky: { ...sky, ...change } });
  const setLinks = (change: Partial<Schemas["LinkSettings"]>) => onChange({ ...value, links: { ...links, ...change } });

  return (
    <div className="grid grid-cols-[minmax(0,1fr)_400px] items-start gap-4">
      <div className="flex flex-col gap-4">
        <Card className="flex flex-col gap-3.5">
          <CardTitle>App versions</CardTitle>
          <div className="grid grid-cols-3 gap-3">
            <div className="flex items-end gap-2">
              <TextField
                label="Latest version"
                className="flex-1"
                disabled={readOnly}
                maxLength={20}
                value={versions.latest_name}
                onChange={(event) => setVersions({ latest_name: event.target.value })}
              />
              <TextField
                label="Code"
                className="w-[84px]"
                type="number"
                min={1}
                disabled={readOnly}
                value={versions.latest_code}
                onChange={(event) => setVersions({ latest_code: wholeNumber(event.target.value) })}
              />
            </div>
            <TextField
              label="Minimum allowed version"
              prefix="code"
              type="number"
              min={1}
              disabled={readOnly}
              value={versions.min_code}
              onChange={(event) => setVersions({ min_code: wholeNumber(event.target.value) })}
            />
            <TextField
              label="Suggest update below"
              prefix="code"
              type="number"
              min={1}
              disabled={readOnly}
              value={versions.suggest_code}
              onChange={(event) => setVersions({ suggest_code: wholeNumber(event.target.value) })}
            />
          </div>
          <p className="text-xs leading-[17px] text-ink-3">
            Players below the minimum version see the &ldquo;update required&rdquo; screen. Players below the suggested
            version get the in-app update prompt.
          </p>
        </Card>

        <Card className="flex flex-col gap-3.5">
          <div className="flex items-center justify-between">
            <CardTitle>Maintenance mode</CardTitle>
            <Switch
              label="Maintenance mode"
              disabled={readOnly}
              checked={maintenance.enabled}
              onChange={(enabled) => setMaintenance({ enabled })}
            />
          </div>
          <TextField
            label="Message shown to players"
            lang="bn"
            disabled={readOnly}
            maxLength={300}
            value={maintenance.message_bn}
            onChange={(event) => setMaintenance({ message_bn: event.target.value })}
          />
          <TextField
            label="Message in English"
            disabled={readOnly}
            maxLength={300}
            value={maintenance.message_en}
            onChange={(event) => setMaintenance({ message_en: event.target.value })}
          />
          <p className="text-xs leading-[17px] text-ink-3">
            Streaks are protected automatically while maintenance mode is on.
          </p>
        </Card>

        <Card className="flex flex-col gap-3.5">
          <CardTitle>Game numbers</CardTitle>
          <div className="grid grid-cols-4 gap-3">
            <SelectField
              label="Default reminder time"
              disabled={readOnly}
              value={game.reminder_hour}
              onChange={(event) => setGame({ reminder_hour: wholeNumber(event.target.value) })}
            >
              {hours.map((hour) => (
                <option key={hour} value={hour}>
                  {hourLabel(hour)}
                </option>
              ))}
            </SelectField>
            <SelectField
              label="Streak warning"
              disabled={readOnly}
              value={game.streak_warning_hour}
              onChange={(event) => setGame({ streak_warning_hour: wholeNumber(event.target.value) })}
            >
              {hours.map((hour) => (
                <option key={hour} value={hour}>
                  {hourLabel(hour)}
                </option>
              ))}
            </SelectField>
            <SelectField
              label="Free streak shields"
              disabled={readOnly}
              value={game.free_shields_per_week}
              onChange={(event) => setGame({ free_shields_per_week: wholeNumber(event.target.value) })}
            >
              {shieldCounts.map((count) => (
                <option key={count} value={count}>
                  {bn(count)} per week
                </option>
              ))}
            </SelectField>
            <TextField
              label="Report reward"
              suffix="coins"
              type="number"
              min={0}
              max={1000}
              disabled={readOnly}
              value={game.report_reward_coins}
              onChange={(event) => setGame({ report_reward_coins: wholeNumber(event.target.value) })}
            />
          </div>
        </Card>

        <Card className="flex flex-col gap-3.5">
          <CardTitle>Map of light</CardTitle>
          <div className="grid grid-cols-3 gap-3">
            <TextField
              label="First light, per million people"
              suffix="answers"
              type="number"
              min={1}
              disabled={readOnly}
              value={map.per_million}
              onChange={(event) => setMap({ per_million: wholeNumber(event.target.value) })}
            />
            <TextField
              label="First light, at least"
              suffix="answers"
              type="number"
              min={1}
              disabled={readOnly}
              value={map.least}
              onChange={(event) => setMap({ least: wholeNumber(event.target.value) })}
            />
            <TextField
              label="Each next light is harder"
              suffix="times"
              type="number"
              min={2}
              max={10}
              disabled={readOnly}
              value={map.step}
              onChange={(event) => setMap({ step: wholeNumber(event.target.value) })}
            />
          </div>
          <p className="text-xs leading-[17px] text-ink-3">
            Do not raise these once players have started: districts that are lit would go dark again. Lowering is fine.
          </p>
        </Card>

        <Card className="flex flex-col gap-3.5">
          <div className="flex items-center justify-between">
            <CardTitle>Live sky</CardTitle>
            <Switch label="Live sky" disabled={readOnly} checked={sky.enabled} onChange={(enabled) => setSky({ enabled })} />
          </div>
          <div className="grid grid-cols-4 gap-3">
            {skyRows.map((row) => (
              <TextField
                key={row.key}
                label={row.label}
                suffix={row.unit}
                type="number"
                disabled={readOnly}
                value={sky[row.key]}
                onChange={(event) => setSky({ [row.key]: wholeNumber(event.target.value) })}
              />
            ))}
          </div>
          <p className="text-xs leading-[17px] text-ink-3">
            From which wind and heat the drawn sky of the app changes. With the live sky off, everyone sees the evening sky.
          </p>
        </Card>
      </div>

      <div className="flex flex-col gap-4">
        <Card className="flex flex-col gap-3.5">
          <CardTitle>Features</CardTitle>
          {featureRows.map((row) => (
            <div key={row.key} className="flex items-center justify-between gap-3">
              <span className="text-sm leading-5 text-ink">{row.label}</span>
              <Switch
                label={row.label}
                disabled={readOnly}
                checked={features[row.key]}
                onChange={(checked) => setFeatures({ [row.key]: checked })}
              />
            </div>
          ))}
        </Card>

        <Card className="flex flex-col gap-3.5">
          <CardTitle>Links</CardTitle>
          <TextField
            label="Privacy policy"
            type="url"
            disabled={readOnly}
            value={links.privacy_url}
            onChange={(event) => setLinks({ privacy_url: event.target.value })}
          />
          <TextField
            label="Delete account page"
            type="url"
            disabled={readOnly}
            value={links.delete_url}
            onChange={(event) => setLinks({ delete_url: event.target.value })}
          />
          <TextField
            label="Support email"
            type="email"
            disabled={readOnly}
            value={links.support_email}
            onChange={(event) => setLinks({ support_email: event.target.value })}
          />
        </Card>
      </div>
    </div>
  );
}
