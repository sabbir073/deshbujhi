"use client";

import * as RadixSwitch from "@radix-ui/react-switch";

type Props = {
  checked: boolean;
  onChange: (checked: boolean) => void;
  /** What the switch turns on, for screen readers. */
  label: string;
  disabled?: boolean;
};

export function Switch({ checked, onChange, label, disabled }: Props) {
  return (
    <RadixSwitch.Root
      checked={checked}
      onCheckedChange={onChange}
      disabled={disabled}
      aria-label={label}
      className="relative h-[22px] w-10 shrink-0 cursor-pointer rounded-full bg-line-strong transition-colors data-[state=checked]:bg-primary disabled:cursor-not-allowed disabled:opacity-60"
    >
      <RadixSwitch.Thumb className="block size-4 translate-x-[3px] rounded-full bg-white transition-transform data-[state=checked]:translate-x-[21px]" />
    </RadixSwitch.Root>
  );
}
