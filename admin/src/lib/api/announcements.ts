"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { api, unwrap } from "./client";
import type { Schemas } from "./client";

export type Announcement = Schemas["AdminAnnouncement"];
export type AnnouncementInput = Schemas["AnnouncementInput"];

const keys = { list: ["announcements"] as const };

export function useAnnouncements() {
  return useQuery({ queryKey: keys.list, queryFn: () => unwrap(api.GET("/admin/v1/announcements")) });
}

function refresh(client: ReturnType<typeof useQueryClient>) {
  return Promise.all([keys.list, ["audit"]].map((queryKey) => client.invalidateQueries({ queryKey })));
}

/** Saves a message: a new one without an id, or a draft or scheduled one under its id. */
export function useSaveAnnouncement() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: ({ id, input }: { id?: string; input: AnnouncementInput }) =>
      id === undefined
        ? unwrap(api.POST("/admin/v1/announcements", { body: input }))
        : unwrap(api.PUT("/admin/v1/announcements/{announcementId}", { params: { path: { announcementId: id } }, body: input })),
    onSuccess: () => refresh(client),
  });
}

/** Deletes a draft, cancels a scheduled message, or takes a sent one out of every inbox. */
export function useDeleteAnnouncement() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (id: string) =>
      unwrap(api.DELETE("/admin/v1/announcements/{announcementId}", { params: { path: { announcementId: id } } })),
    onSuccess: () => refresh(client),
  });
}
