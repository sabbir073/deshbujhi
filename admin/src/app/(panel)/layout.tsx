"use client";

import { useRouter } from "next/navigation";
import { useEffect } from "react";
import type { ReactNode } from "react";

import { PageError, PageLoading } from "@/components/shell/PageState";
import { Sidebar } from "@/components/shell/Sidebar";
import { SessionEnded } from "@/components/shell/SessionEnded";
import { TopBar } from "@/components/shell/TopBar";
import { useSession } from "@/lib/api/hooks";

/** The frame of every page behind the sign-in: side bar, top bar and the page itself. */
export default function PanelLayout({ children }: { children: ReactNode }) {
  const router = useRouter();
  const session = useSession();
  const signedIn = session.data?.step === "done";
  const mustSignIn = session.isSuccess && !signedIn;

  useEffect(() => {
    if (mustSignIn) router.replace("/sign-in");
  }, [mustSignIn, router]);

  if (session.isError) {
    return (
      <main className="p-8">
        <PageError error={session.error} onRetry={() => session.refetch()} />
      </main>
    );
  }
  if (!signedIn || !session.data) return <PageLoading />;

  return (
    <div className="flex h-full">
      <Sidebar />
      <div className="flex min-w-0 flex-1 flex-col">
        <TopBar member={session.data.member} />
        <SessionEnded />
        <main className="flex-1 overflow-y-auto">
          <div className="mx-auto flex max-w-[1196px] flex-col gap-5 px-8 py-7">{children}</div>
        </main>
      </div>
    </div>
  );
}
