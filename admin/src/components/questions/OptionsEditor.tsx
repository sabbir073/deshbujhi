import clsx from "clsx";

import { Button } from "@/components/ui/Button";
import { Icon } from "@/components/ui/Icon";
import type { QuestionInput } from "@/lib/api/questions";
import { MAX_OPTIONS, MIN_OPTIONS, optionLetters } from "@/lib/questions";

type Option = QuestionInput["options"][number];

type Props = {
  type: QuestionInput["type"];
  options: Option[];
  onChange: (options: Option[]) => void;
  disabled: boolean;
};

/**
 * The options of a question, one of which is marked correct. A true or false question has
 * its two fixed options; a scenario may have two to four.
 */
export function OptionsEditor({ type, options, onChange, disabled }: Props) {
  const fixedTexts = type === "true_false";
  const flexible = type === "scenario";

  const markCorrect = (index: number) => onChange(options.map((option, at) => ({ ...option, correct: at === index })));
  const setText = (index: number, text: string) =>
    onChange(options.map((option, at) => (at === index ? { ...option, text_bn: text } : option)));

  return (
    <div className="flex flex-col gap-1.5">
      <span id="options-label" className="text-[13px] leading-[18px] text-ink-2">
        Options (pick the correct one)
      </span>
      <div role="radiogroup" aria-labelledby="options-label" className="flex flex-col gap-2.5">
        {options.map((option, index) => (
          <div
            key={index}
            className={clsx(
              "flex h-[42px] items-center gap-2.5 rounded-control border pr-2 pl-[13px] text-sm",
              "focus-within:ring-2 focus-within:ring-primary-soft",
              option.correct ? "border-success bg-success-soft" : "border-line-strong bg-surface",
            )}
          >
            <button
              type="button"
              role="radio"
              aria-checked={option.correct}
              aria-label={`Option ${index + 1} is correct`}
              disabled={disabled}
              onClick={() => markCorrect(index)}
              className={clsx(
                "inline-flex size-6 shrink-0 items-center justify-center rounded-full",
                option.correct ? "text-success-strong" : "text-ink-3 hover:bg-surface-muted",
              )}
            >
              <Icon name={option.correct ? "check_circle_f" : "remove"} />
            </button>
            <span lang="bn" className={clsx("shrink-0", option.correct ? "font-semibold text-ink" : "text-ink-2")}>
              {optionLetters[index]}.
            </span>
            <input
              lang="bn"
              aria-label={`Option ${index + 1}`}
              value={option.text_bn}
              maxLength={200}
              readOnly={fixedTexts}
              disabled={disabled}
              onChange={(event) => setText(index, event.target.value)}
              className={clsx(
                "h-full w-full min-w-0 bg-transparent text-ink outline-none disabled:cursor-not-allowed",
                option.correct && "font-semibold",
              )}
            />
            {flexible && !disabled && options.length > MIN_OPTIONS && (
              <button
                type="button"
                aria-label={`Remove option ${index + 1}`}
                onClick={() => onChange(options.filter((_, at) => at !== index))}
                className="inline-flex size-7 shrink-0 items-center justify-center rounded-lg text-ink-3 hover:bg-surface-muted"
              >
                <Icon name="close" />
              </button>
            )}
          </div>
        ))}
      </div>
      {flexible && !disabled && options.length < MAX_OPTIONS && (
        <Button
          variant="ghost"
          icon="add"
          className="self-start"
          onClick={() => onChange([...options, { text_bn: "", correct: false }])}
        >
          Add option
        </Button>
      )}
    </div>
  );
}
