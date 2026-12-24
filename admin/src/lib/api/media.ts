"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { shrinkPicture } from "../pictures";
import { api, unwrap } from "./client";
import type { Schemas } from "./client";

export type Media = Schemas["Media"];
export type Splash = Schemas["Splash"];

const splashKey = ["splash"] as const;

/** Makes a picture small enough for a phone, uploads it, and gives where it is served. */
export function useUploadMedia() {
  return useMutation({
    mutationFn: async (picked: File) => {
      const file = await shrinkPicture(picked);
      return unwrap(
        api.POST("/admin/v1/media", {
          // The schema calls the file a string, as OpenAPI does for anything binary.
          body: { file: file as unknown as string },
          bodySerializer: () => {
            const form = new FormData();
            form.append("file", file);
            return form;
          },
        }),
      );
    },
  });
}

export function useSplash() {
  return useQuery({ queryKey: splashKey, queryFn: () => unwrap(api.GET("/admin/v1/splash")) });
}

/** Saves the opening screen. Phones pick it up the next time the app starts. */
export function useSaveSplash() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (input: Splash) => unwrap(api.PUT("/admin/v1/splash", { body: input })),
    onSuccess: (saved) => {
      client.setQueryData(splashKey, saved);
      return client.invalidateQueries({ queryKey: ["audit"] });
    },
  });
}
