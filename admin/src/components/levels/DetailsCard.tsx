import { Card, CardTitle } from "@/components/ui/Card";
import { TextField } from "@/components/ui/Field";
import type { Level, LevelInput } from "@/lib/api/content";
import { bn } from "@/lib/format";

import { LevelChoiceFields, LevelTextFields } from "./LevelFields";

type Props = {
  level: Level;
  value: LevelInput;
  onChange: (value: LevelInput) => void;
  readOnly: boolean;
};

/** What a level is called and the rules of its rounds. The rules are the same for every level. */
export function DetailsCard({ level, value, onChange, readOnly }: Props) {
  const passMark = Math.ceil((level.questions_per_round * level.pass_percent) / 100);

  return (
    <Card className="flex flex-col gap-4">
      <CardTitle>Details and rules</CardTitle>
      <TextField label="Level number" disabled value={bn(level.number)} readOnly />
      <LevelTextFields value={value} onChange={onChange} disabled={readOnly} />
      <div className="grid grid-cols-2 gap-3">
        <TextField label="Rounds" disabled readOnly value={`${bn(level.rounds)} (fixed)`} />
        <TextField label="Questions per round" disabled readOnly value={`${bn(level.questions_per_round)} (fixed)`} />
        <TextField
          label="Time per round"
          disabled
          readOnly
          value={`${bn(Math.round(level.time_limit_seconds / 60))} মিনিট (fixed)`}
        />
        <TextField label="Pass mark" disabled readOnly value={`${bn(passMark)}/${bn(level.questions_per_round)} (fixed)`} />
      </div>
      <LevelChoiceFields value={value} onChange={onChange} disabled={readOnly} />
      <p className="text-xs leading-[17px] text-ink-3">
        Rounds, time and the pass mark are the same on every level, so players always know the rules.
      </p>
    </Card>
  );
}
