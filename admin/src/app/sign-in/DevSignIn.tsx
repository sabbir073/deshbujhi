"use client";

import { useState } from "react";
import type { FormEvent } from "react";

import { Button } from "@/components/ui/Button";
import { Notice } from "@/components/ui/Notice";
import { useDevSignIn } from "@/lib/api/hooks";
import { errorMessage } from "@/lib/messages";

/** Sign-in by e-mail alone, for development machines. The API refuses it everywhere else. */
export function DevSignIn() {
  const [email, setEmail] = useState("");
  const signIn = useDevSignIn();

  function submit(event: FormEvent) {
    event.preventDefault();
    signIn.mutate(email.trim());
  }

  return (
    <form onSubmit={submit} className="flex w-full flex-col gap-2 rounded-control border border-dashed border-line-strong p-3">
      <p className="text-xs font-semibold text-gold-strong">Development sign-in</p>
      <div className="flex gap-2">
        <input
          type="email"
          aria-label="Team e-mail"
          required
          value={email}
          onChange={(event) => setEmail(event.target.value)}
          placeholder="owner@deshbujhi.test"
          className="h-10 min-w-0 flex-1 rounded-control border border-line-strong px-3 text-sm outline-none focus:border-primary"
        />
        <Button type="submit" variant="secondary" busy={signIn.isPending}>
          Sign in
        </Button>
      </div>
      {signIn.isError && <Notice tone="danger">{errorMessage(signIn.error)}</Notice>}
    </form>
  );
}
