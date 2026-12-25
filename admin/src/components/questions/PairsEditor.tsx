import { Button } from "@/components/ui/Button";
import { Icon } from "@/components/ui/Icon";
import type { QuestionInput } from "@/lib/api/questions";
import { MAX_PAIRS, MIN_PAIRS } from "@/lib/questions";

type Pair = QuestionInput["pairs"][number];

type Props = {
  pairs: Pair[];
  onChange: (pairs: Pair[]) => void;
  disabled: boolean;
};

const box =
  "h-[42px] w-full min-w-0 rounded-control border border-line-strong bg-surface px-[13px] text-sm font-semibold text-ink " +
  "outline-none focus:border-primary focus:ring-2 focus:ring-primary-soft disabled:cursor-not-allowed disabled:bg-canvas";

/** The pairs of a "match" question: what belongs together, side by side. */
export function PairsEditor({ pairs, onChange, disabled }: Props) {
  const set = (index: number, change: Partial<Pair>) =>
    onChange(pairs.map((pair, at) => (at === index ? { ...pair, ...change } : pair)));

  return (
    <div className="flex flex-col gap-2.5">
      {pairs.map((pair, index) => (
        <div key={index} className="flex items-center gap-2.5">
          <input
            lang="bn"
            aria-label={`Pair ${index + 1}, left side`}
            value={pair.left_bn}
            maxLength={120}
            disabled={disabled}
            onChange={(event) => set(index, { left_bn: event.target.value })}
            className={box}
          />
          <Icon name="link" className="shrink-0 text-ink-3" />
          <input
            lang="bn"
            aria-label={`Pair ${index + 1}, right side`}
            value={pair.right_bn}
            maxLength={120}
            disabled={disabled}
            onChange={(event) => set(index, { right_bn: event.target.value })}
            className={box}
          />
          {!disabled && pairs.length > MIN_PAIRS && (
            <button
              type="button"
              aria-label={`Remove pair ${index + 1}`}
              onClick={() => onChange(pairs.filter((_, at) => at !== index))}
              className="inline-flex size-7 shrink-0 items-center justify-center rounded-lg text-ink-3 hover:bg-surface-muted"
            >
              <Icon name="close" />
            </button>
          )}
        </div>
      ))}
      {!disabled && pairs.length < MAX_PAIRS && (
        <Button
          variant="ghost"
          icon="add"
          className="self-start"
          onClick={() => onChange([...pairs, { left_bn: "", right_bn: "" }])}
        >
          Add pair
        </Button>
      )}
    </div>
  );
}
