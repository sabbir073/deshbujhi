"use client";

import { useState } from "react";
import type { FormEvent } from "react";

import { Button } from "@/components/ui/Button";
import { Notice } from "@/components/ui/Notice";
import { useVerifyTwoStep } from "@/lib/api/hooks";
import { errorMessage } from "@/lib/messages";

const CODE_LENGTH = 6;

/** Asks for the six digits of the authenticator app and finishes the sign-in. */
export function CodeForm({ submitLabel }: { submitLabel: string }) {
  const [code, setCode] = useState("");
  const verify = useVerifyTwoStep();

  function submit(event: FormEvent) {
    event.preventDefault();
    verify.mutate(code, { onError: () => setCode("") });
  }

  return (
    <form onSubmit={submit} className="flex w-full flex-col gap-3">
      <input
        aria-label="Six-digit code"
        value={code}
        onChange={(event) => setCode(event.target.value.replace(/\D/g, "").slice(0, CODE_LENGTH))}
        inputMode="numeric"
        autoComplete="one-time-code"
        autoFocus
        placeholder="000000"
        className="h-12 w-full rounded-control border border-line-strong bg-surface text-center text-xl font-semibold tracking-[0.4em] text-ink outline-none placeholder:text-ink-3 focus:border-primary focus:ring-2 focus:ring-primary-soft"
      />
      {verify.isError && <Notice tone="danger">{errorMessage(verify.error)}</Notice>}
      <Button type="submit" busy={verify.isPending} disabled={code.length !== CODE_LENGTH} className="w-full">
        {submitLabel}
      </Button>
    </form>
  );
}
