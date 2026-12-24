"use client";

import { asset } from "@/lib/assets";
import { useRouter } from "next/navigation";
import { useEffect } from "react";

import { Notice } from "@/components/ui/Notice";
import { useGoogleSignIn, useSession, useSignOut } from "@/lib/api/hooks";
import { errorMessage } from "@/lib/messages";

import { CodeForm } from "./CodeForm";
import { DevSignIn } from "./DevSignIn";
import { GoogleButton, googleSignInIsSetUp } from "./GoogleButton";
import { TwoStepSetup } from "./TwoStepSetup";

const devSignIn = process.env.NEXT_PUBLIC_DEV_LOGIN === "true";

export default function SignInPage() {
  const router = useRouter();
  const session = useSession();
  const google = useGoogleSignIn();
  const signOut = useSignOut();
  const step = session.data?.step;

  useEffect(() => {
    if (step === "done") router.replace("/");
  }, [step, router]);

  return (
    <main className="flex min-h-full items-center justify-center bg-hero p-6">
      <div className="flex w-[440px] max-w-full flex-col items-center rounded-3xl bg-surface p-10 text-center">
        {/* The mascot holding a book, placed in its 96 px frame as in the design. */}
        <div aria-hidden className="relative size-24">
          {/* eslint-disable-next-line @next/next/no-img-element -- a small local drawing; the image optimiser adds nothing */}
          <img src={asset("/icons/mascot_book.svg")} alt="" className="absolute top-[19.4%] right-[18.59%] bottom-[2.5%] left-[13.78%] size-auto" />
        </div>
        <h1 className="mt-[18px] font-display text-[28px] leading-[34px] font-bold text-ink">দেশ বুঝি Admin</h1>

        {session.isPending && <p className="mt-[18px] text-sm text-ink-3">Loading…</p>}
        {session.isError && (
          <Notice tone="danger" className="mt-[18px] w-full text-left">
            {errorMessage(session.error)}
          </Notice>
        )}

        {session.isSuccess && !session.data && (
          <>
            <p className="mt-[18px] text-sm leading-5 text-ink-2">
              Sign in with your team Google account. Access is by invitation only.
            </p>
            <div className="mt-[18px] flex w-full flex-col gap-[18px]">
              <GoogleButton onToken={google.mutate} disabled={google.isPending} />
              {google.isError && (
                <Notice tone="danger" className="text-left">
                  {errorMessage(google.error)}
                </Notice>
              )}
              {!googleSignInIsSetUp && !devSignIn && (
                <Notice tone="danger" className="text-left">
                  Google sign-in is not set up on this server yet.
                </Notice>
              )}
              <Notice tone="info" className="text-left">
                Two-step verification is required for every admin.
              </Notice>
              {devSignIn && <DevSignIn />}
            </div>
            <p className="mt-[18px] text-xs text-ink-3">Not on the team? Ask an owner to invite you.</p>
          </>
        )}

        {(step === "set_up" || step === "verify") && session.data && (
          <>
            <p className="mt-[18px] mb-[18px] text-sm leading-5 text-ink-2">
              {step === "set_up"
                ? `Welcome, ${session.data.member.name}. Set up two-step verification to continue.`
                : "Enter the code from your authenticator app."}
            </p>
            {step === "set_up" ? <TwoStepSetup /> : <CodeForm submitLabel="Verify" />}
            <button
              type="button"
              onClick={() => signOut.mutate()}
              className="mt-[18px] text-xs font-semibold text-brand hover:underline"
            >
              Use another account
            </button>
          </>
        )}
      </div>
    </main>
  );
}
