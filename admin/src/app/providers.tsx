"use client";

import { MutationCache, QueryCache, QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import type { ReactNode } from "react";

import { ApiError } from "@/lib/api/client";
import { sessionKey } from "@/lib/api/hooks";
import { startErrorReports } from "@/lib/errorReports";
import { isSessionOver, setSessionEnded } from "@/lib/sessionEnded";

function newQueryClient() {
  // Any answer tells whether the session still runs. The session query decides about itself.
  const onError = (error: unknown) => {
    if (isSessionOver(error)) setSessionEnded(true);
  };
  return new QueryClient({
    queryCache: new QueryCache({
      onError,
      onSuccess: (_, query) => {
        if (query.queryKey[0] !== sessionKey[0]) setSessionEnded(false);
      },
    }),
    mutationCache: new MutationCache({ onError, onSuccess: () => setSessionEnded(false) }),
    defaultOptions: {
      queries: {
        staleTime: 30_000,
        refetchOnWindowFocus: false,
        // A refusal will be refused again. Only a lost connection or a server fault is worth another try.
        retry: (failures, error) => failures < 2 && !(error instanceof ApiError && error.status > 0 && error.status < 500),
      },
    },
  });
}

export function Providers({ children }: { children: ReactNode }) {
  const [client] = useState(newQueryClient);
  useEffect(startErrorReports, []);
  return <QueryClientProvider client={client}>{children}</QueryClientProvider>;
}
