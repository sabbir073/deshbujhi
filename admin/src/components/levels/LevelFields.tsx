import { SelectField, TextField } from "@/components/ui/Field";
import type { LevelInput } from "@/lib/api/content";
import { levelTopicLabels, levelTopics, MAX_DIFFICULTY } from "@/lib/content";

type Props = {
  value: LevelInput;
  onChange: (value: LevelInput) => void;
  disabled?: boolean;
};

const difficulties = Array.from({ length: MAX_DIFFICULTY }, (_, index) => index + 1);

/** The titles and the short description of a level, in Bangla and English. */
export function LevelTextFields({ value, onChange, disabled }: Props) {
  return (
    <>
      <div className="grid grid-cols-2 gap-3">
        <TextField
          label="Title (Bangla)"
          lang="bn"
          required
          maxLength={60}
          disabled={disabled}
          value={value.title_bn}
          onChange={(event) => onChange({ ...value, title_bn: event.target.value })}
        />
        <TextField
          label="Title (English)"
          required
          maxLength={60}
          disabled={disabled}
          value={value.title_en}
          onChange={(event) => onChange({ ...value, title_en: event.target.value })}
        />
      </div>
      <TextField
        label="Short description"
        lang="bn"
        maxLength={120}
        disabled={disabled}
        value={value.subtitle_bn}
        onChange={(event) => onChange({ ...value, subtitle_bn: event.target.value })}
      />
      <TextField
        label="Short description (English)"
        maxLength={120}
        disabled={disabled}
        value={value.subtitle_en}
        onChange={(event) => onChange({ ...value, subtitle_en: event.target.value })}
      />
    </>
  );
}

/** How hard a level is and which family of pictures it uses. */
export function LevelChoiceFields({ value, onChange, disabled }: Props) {
  return (
    <div className="grid grid-cols-2 gap-3">
      <SelectField
        label="Difficulty"
        disabled={disabled}
        value={value.difficulty}
        onChange={(event) => onChange({ ...value, difficulty: Number(event.target.value) })}
      >
        {difficulties.map((step) => (
          <option key={step} value={step}>
            {step} of {MAX_DIFFICULTY}
          </option>
        ))}
        {value.difficulty > MAX_DIFFICULTY && <option value={value.difficulty}>{value.difficulty}</option>}
      </SelectField>
      <SelectField
        label="Topic art"
        disabled={disabled}
        value={value.topic}
        onChange={(event) => onChange({ ...value, topic: event.target.value as LevelInput["topic"] })}
      >
        {levelTopics.map((topic) => (
          <option key={topic} value={topic}>
            {levelTopicLabels[topic]}
          </option>
        ))}
      </SelectField>
    </div>
  );
}
