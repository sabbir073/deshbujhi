"use client";

import { useInfiniteQuery, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { api, ApiError, unwrap } from "./client";
import { setSessionEnded } from "../sessionEnded";
import type { AppSettings, Permission, Role, Session } from "./client";

export const sessionKey = ["session"] as const;

const keys = {
  session: sessionKey,
  twoStepSetup: ["two-step-setup"] as const,
  counts: ["counts"] as const,
  overview: ["overview"] as const,
  team: ["team"] as const,
  audit: ["audit"] as const,
  settings: ["settings"] as const,
};

const MINUTE = 60_000;

/** The signed-in member. Null when nobody is signed in. */
export function useSession() {
  const client = useQueryClient();
  return useQuery({
    queryKey: keys.session,
    queryFn: async () => {
      try {
        const session = await unwrap(api.GET("/admin/v1/auth/session"));
        setSessionEnded(false);
        return session;
      } catch (error) {
        if (error instanceof ApiError && error.status === 401) {
          // A session that ends while the panel is open leaves the page, and what is typed on it, in place.
          const before = client.getQueryData<Session | null>(keys.session);
          if (before?.step !== "done") return null;
          setSessionEnded(true);
          return before;
        }
        throw error;
      }
    },
    staleTime: MINUTE,
  });
}

/** True when the signed-in member's role allows a kind of change. */
export function useCan(permission: Permission): boolean {
  const { data } = useSession();
  return data?.permissions.includes(permission) ?? false;
}

function useSessionMutation<T>(run: (input: T) => ReturnType<typeof signInWithGoogle>) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: run,
    onSuccess: (session) => client.setQueryData(keys.session, session),
  });
}

function signInWithGoogle(idToken: string) {
  return unwrap(api.POST("/admin/v1/auth/google", { body: { id_token: idToken } }));
}

export function useGoogleSignIn() {
  return useSessionMutation(signInWithGoogle);
}

/** Sign-in by e-mail alone. The API offers it on development machines only. */
export function useDevSignIn() {
  return useSessionMutation((email: string) => unwrap(api.POST("/admin/v1/auth/dev", { body: { email } })));
}

export function useVerifyTwoStep() {
  return useSessionMutation((code: string) => unwrap(api.POST("/admin/v1/auth/two-step", { body: { code } })));
}

/** The secret a new member adds to an authenticator app. Asked for once, since each call makes a new one. */
export function useTwoStepSetup(enabled: boolean) {
  return useQuery({
    queryKey: keys.twoStepSetup,
    queryFn: () => unwrap(api.POST("/admin/v1/auth/two-step/setup")),
    enabled,
    staleTime: Infinity,
    gcTime: Infinity,
    retry: false,
  });
}

export function useSignOut() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: () => unwrap(api.POST("/admin/v1/auth/logout")),
    onSettled: () => {
      setSessionEnded(false);
      client.clear();
      client.setQueryData(keys.session, null);
    },
  });
}

/** The numbers beside "Review queue" and "Reports" in the side bar. */
export function useCounts() {
  return useQuery({
    queryKey: keys.counts,
    queryFn: () => unwrap(api.GET("/admin/v1/counts")),
    refetchInterval: MINUTE,
  });
}

export function useOverview() {
  return useQuery({
    queryKey: keys.overview,
    queryFn: () => unwrap(api.GET("/admin/v1/overview")),
    refetchInterval: 5 * MINUTE,
  });
}

export function useTeam() {
  return useQuery({
    queryKey: keys.team,
    queryFn: async () => (await unwrap(api.GET("/admin/v1/team"))).items,
  });
}

const AUDIT_PAGE = 20;

/** The audit log, newest first, loaded a page at a time. */
export function useAudit() {
  return useInfiniteQuery({
    queryKey: keys.audit,
    queryFn: ({ pageParam }) =>
      unwrap(api.GET("/admin/v1/audit", { params: { query: { before: pageParam ?? undefined, limit: AUDIT_PAGE } } })),
    initialPageParam: null as string | null,
    getNextPageParam: (last) => last.next_before,
  });
}

/** A change to the team. Afterwards the member list and the audit log are read again. */
function useTeamMutation<T>(run: (input: T) => Promise<unknown>) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: run,
    onSuccess: () =>
      Promise.all([
        client.invalidateQueries({ queryKey: keys.team }),
        client.invalidateQueries({ queryKey: keys.audit }),
        client.invalidateQueries({ queryKey: keys.session }),
      ]),
  });
}

export type Invitation = { email: string; name: string; note: string; role: Role };

export function useInviteMember() {
  return useTeamMutation((body: Invitation) => unwrap(api.POST("/admin/v1/team", { body })));
}

export type MemberChange = { memberId: string; name: string; note: string; role: Role; reason: string };

export function useUpdateMember() {
  return useTeamMutation(({ memberId, ...body }: MemberChange) =>
    unwrap(api.PATCH("/admin/v1/team/{memberId}", { params: { path: { memberId } }, body })),
  );
}

type MemberAction = { memberId: string; reason: string };

export function useRemoveMember() {
  return useTeamMutation(({ memberId, reason }: MemberAction) =>
    unwrap(api.POST("/admin/v1/team/{memberId}/remove", { params: { path: { memberId } }, body: { reason } })),
  );
}

export function useResetTwoStep() {
  return useTeamMutation(({ memberId, reason }: MemberAction) =>
    unwrap(api.POST("/admin/v1/team/{memberId}/reset-two-step", { params: { path: { memberId } }, body: { reason } })),
  );
}

export function useSettings() {
  return useQuery({
    queryKey: keys.settings,
    queryFn: () => unwrap(api.GET("/admin/v1/settings")),
  });
}

export function useSaveSettings() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (body: AppSettings) => unwrap(api.PUT("/admin/v1/settings", { body })),
    onSuccess: (saved) => {
      client.setQueryData(keys.settings, saved);
      return client.invalidateQueries({ queryKey: keys.audit });
    },
  });
}
