import clsx from "clsx";
import { useId } from "react";
import type { InputHTMLAttributes, ReactNode, SelectHTMLAttributes, TextareaHTMLAttributes } from "react";

import { Icon } from "./Icon";

const box =
  "flex h-[42px] w-full items-center rounded-control border border-line-strong text-sm " +
  "focus-within:border-primary focus-within:ring-2 focus-within:ring-primary-soft";

type FieldProps = {
  label: string;
  /** A short explanation under the field. */
  hint?: string;
  className?: string;
};

function Labelled({ id, label, hint, className, children }: FieldProps & { id: string; children: ReactNode }) {
  return (
    <div className={clsx("flex min-w-0 flex-col gap-1.5", className)}>
      <label htmlFor={id} className="text-[13px] leading-[18px] text-ink-2">
        {label}
      </label>
      {children}
      {hint && <p className="text-xs text-ink-3">{hint}</p>}
    </div>
  );
}

type TextFieldProps = FieldProps &
  Omit<InputHTMLAttributes<HTMLInputElement>, "className"> & {
    /** Words shown inside the box before or after what is typed, such as "code" or "coins". */
    prefix?: string;
    suffix?: string;
  };

export function TextField({ label, hint, className, prefix, suffix, ...input }: TextFieldProps) {
  const own = useId();
  const id = input.id ?? own;
  return (
    <Labelled id={id} label={label} hint={hint} className={className}>
      <div className={clsx(box, "px-[13px]", input.disabled ? "bg-canvas text-ink-2" : "bg-surface text-ink")}>
        {prefix && <span className="mr-1.5 shrink-0 text-ink-2">{prefix}</span>}
        <input
          {...input}
          id={id}
          className="h-full w-full min-w-0 bg-transparent outline-none placeholder:text-ink-3 disabled:cursor-not-allowed"
        />
        {suffix && <span className="ml-1.5 shrink-0 text-ink-2">{suffix}</span>}
      </div>
    </Labelled>
  );
}

type TextAreaFieldProps = FieldProps & Omit<TextareaHTMLAttributes<HTMLTextAreaElement>, "className">;

/** A text box of several lines, for an explanation or a passage of a law. */
export function TextAreaField({ label, hint, className, rows = 3, ...textarea }: TextAreaFieldProps) {
  const id = useId();
  return (
    <Labelled id={id} label={label} hint={hint} className={className}>
      <textarea
        id={id}
        rows={rows}
        {...textarea}
        className={clsx(
          "w-full resize-y rounded-control border border-line-strong px-[13px] py-2.5 text-sm leading-5 outline-none",
          "placeholder:text-ink-3 focus:border-primary focus:ring-2 focus:ring-primary-soft",
          textarea.disabled ? "cursor-not-allowed bg-canvas text-ink-2" : "bg-surface text-ink",
        )}
      />
    </Labelled>
  );
}

type SelectFieldProps = FieldProps & Omit<SelectHTMLAttributes<HTMLSelectElement>, "className">;

export function SelectField({ label, hint, className, children, ...select }: SelectFieldProps) {
  const id = useId();
  return (
    <Labelled id={id} label={label} hint={hint} className={className}>
      <div className={clsx(box, "relative", select.disabled ? "bg-canvas text-ink-2" : "bg-surface text-ink")}>
        <select
          id={id}
          {...select}
          className="h-full w-full cursor-pointer appearance-none rounded-control bg-transparent pr-9 pl-[13px] outline-none disabled:cursor-not-allowed"
        >
          {children}
        </select>
        <Icon name="keyboard_arrow_down" className="pointer-events-none absolute right-3 text-ink-2" />
      </div>
    </Labelled>
  );
}
