"use client";

import { QRCodeSVG } from "qrcode.react";

import { Notice } from "@/components/ui/Notice";
import { useTwoStepSetup } from "@/lib/api/hooks";
import { errorMessage } from "@/lib/messages";

import { CodeForm } from "./CodeForm";

/** The first sign-in of a member: add the account to an authenticator app, then prove it with a code. */
export function TwoStepSetup() {
  const setup = useTwoStepSetup(true);

  if (setup.isError) return <Notice tone="danger">{errorMessage(setup.error)}</Notice>;
  if (!setup.data) return <p className="text-sm text-ink-3">Preparing…</p>;

  return (
    <div className="flex w-full flex-col items-center gap-4">
      <ol className="flex w-full list-decimal flex-col gap-1 pl-5 text-left text-[13px] text-ink-2">
        <li>Open an authenticator app, such as Google Authenticator.</li>
        <li>Scan this code, or type the key below.</li>
        <li>Enter the six digits the app shows.</li>
      </ol>
      <div className="rounded-control border border-line bg-white p-3">
        <QRCodeSVG value={setup.data.uri} size={168} marginSize={0} />
      </div>
      <code className="w-full rounded-control bg-canvas px-3 py-2 text-center text-[13px] break-all text-ink select-all">
        {setup.data.secret}
      </code>
      <CodeForm submitLabel="Turn on two-step verification" />
    </div>
  );
}
