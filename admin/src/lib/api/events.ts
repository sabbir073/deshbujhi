"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { api, unwrap } from "./client";
import type { Schemas } from "./client";

export type AdminEvent = Schemas["AdminEvent"];
export type EventInput = Schemas["EventInput"];
export type NewEvent = Schemas["NewEvent"];
export type EventBadge = Schemas["EventBadge"];

const keys = { list: ["events"] as const };

export function useEvents() {
  return useQuery({ queryKey: keys.list, queryFn: () => unwrap(api.GET("/admin/v1/events")) });
}

function refresh(client: ReturnType<typeof useQueryClient>) {
  return Promise.all([keys.list, ["audit"]].map((queryKey) => client.invalidateQueries({ queryKey })));
}

/** Adds an event as a draft, with a limited badge of its own. */
export function useCreateEvent() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (input: NewEvent) => unwrap(api.POST("/admin/v1/events", { body: input })),
    onSuccess: () => refresh(client),
  });
}

/** Saves an event, which also schedules it or puts it back to draft. */
export function useSaveEvent(key: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (input: EventInput) =>
      unwrap(api.PUT("/admin/v1/events/{eventKey}", { params: { path: { eventKey: key } }, body: input })),
    onSuccess: () => refresh(client),
  });
}
