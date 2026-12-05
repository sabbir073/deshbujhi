import { SelectField, TextField } from "@/components/ui/Field";
import type { Role } from "@/lib/api/client";
import { roleLabels, roles } from "@/lib/roles";

export type MemberDraft = { name: string; note: string; role: Role };

type Props = { value: MemberDraft; onChange: (value: MemberDraft) => void };

/** Name, task and role of a member, shared by the invite and the edit dialogs. */
export function MemberFields({ value, onChange }: Props) {
  return (
    <>
      <TextField
        label="Name"
        required
        maxLength={60}
        value={value.name}
        onChange={(event) => onChange({ ...value, name: event.target.value })}
      />
      <TextField
        label="What they do"
        maxLength={80}
        placeholder="Writes questions"
        value={value.note}
        onChange={(event) => onChange({ ...value, note: event.target.value })}
      />
      <SelectField label="Role" value={value.role} onChange={(event) => onChange({ ...value, role: event.target.value as Role })}>
        {roles.map((role) => (
          <option key={role} value={role}>
            {roleLabels[role]}
          </option>
        ))}
      </SelectField>
    </>
  );
}
