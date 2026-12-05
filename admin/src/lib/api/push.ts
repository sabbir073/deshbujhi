"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { api, unwrap } from "./client";
import type { Schemas } from "./client";

export type Push = Schemas["Push"];
export type PushInput = Schemas["PushInput"];
export type PushSwitches = Schemas["PushSwitches"];
export type PushAudience = Schemas["PushAudience"];

const keys = {
  all: ["push"] as const,
  page: ["push", "page"] as const,
  reach: (audience: PushAudience) => ["push", "reach", audience] as const,
};

export function usePushPage() {
  return useQuery({ queryKey: keys.page, queryFn: () => unwrap(api.GET("/admin/v1/push")) });
}

/** How many players of an audience have a phone that takes pushes. */
export function usePushReach(audience: PushAudience) {
  return useQuery({
    queryKey: keys.reach(audience),
    queryFn: () => unwrap(api.GET("/admin/v1/push/reach", { params: { query: { audience } } })),
  });
}

function refresh(client: ReturnType<typeof useQueryClient>) {
  return Promise.all([keys.all, ["audit"]].map((queryKey) => client.invalidateQueries({ queryKey })));
}

/** Turns the automatic pushes on or off. */
export function useSetAutomaticPushes() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (switches: PushSwitches) => unwrap(api.PUT("/admin/v1/push/automatic", { body: switches })),
    onSuccess: () => refresh(client),
  });
}

export function useSchedulePush() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (input: PushInput) => unwrap(api.POST("/admin/v1/pushes", { body: input })),
    onSuccess: () => refresh(client),
  });
}

/** Sends the push to the phones of the member who asks, and to nobody else. */
export function useSendTestPush() {
  return useMutation({
    mutationFn: (input: PushInput) => unwrap(api.POST("/admin/v1/push/test", { body: input })),
  });
}

/** Cancels a push that has not gone out yet. */
export function useCancelPush() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (id: string) => unwrap(api.DELETE("/admin/v1/pushes/{pushId}", { params: { path: { pushId: id } } })),
    onSuccess: () => refresh(client),
  });
}
