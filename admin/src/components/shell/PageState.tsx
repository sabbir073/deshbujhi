import { Button } from "@/components/ui/Button";
import { Notice } from "@/components/ui/Notice";
import { errorMessage } from "@/lib/messages";

/** Shown while a page reads its data. */
export function PageLoading() {
  return (
    <p role="status" className="py-16 text-center text-sm text-ink-3">
      Loading…
    </p>
  );
}

/** Shown when a page could not read its data. */
export function PageError({ error, onRetry }: { error: unknown; onRetry: () => void }) {
  return (
    <div className="flex flex-col items-start gap-3">
      <Notice tone="danger">{errorMessage(error)}</Notice>
      <Button variant="secondary" onClick={onRetry}>
        Try again
      </Button>
    </div>
  );
}
