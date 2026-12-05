"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { api, unwrap } from "./client";
import type { Schemas } from "./client";

export type QuestionImport = Schemas["QuestionImport"];
export type ImportProblem = Schemas["ImportProblem"];

/** Where the browser gets the two files of the import page from. */
export const importFiles = {
  template: "/admin/v1/question-imports/template",
  problems: (importId: string) => `/admin/v1/question-imports/${importId}/problems`,
};

const openImport = ["question-import"] as const;

/** The file the member uploaded and has not imported yet, or null when none waits. */
export function useOpenImport() {
  return useQuery({
    queryKey: openImport,
    queryFn: async () => (await unwrap(api.GET("/admin/v1/question-imports/open"))) ?? null,
  });
}

/** Sends a spreadsheet to be read and checked. It replaces the file that waited. */
export function useUploadImport() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (file: File) =>
      unwrap(
        api.POST("/admin/v1/question-imports", {
          // The schema calls the file a string, as OpenAPI does for anything binary.
          body: { file: file as unknown as string },
          bodySerializer: () => {
            const form = new FormData();
            form.append("file", file);
            return form;
          },
        }),
      ),
    onSuccess: (uploaded) => client.setQueryData(openImport, uploaded),
  });
}

/** Saves the good rows as questions in the review queue. Gives how many there were. */
export function useCommitImport() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: async (importId: string) =>
      (await unwrap(api.POST("/admin/v1/question-imports/{importId}/commit", { params: { path: { importId } } }))).imported,
    onSuccess: () => {
      client.setQueryData(openImport, null);
      return Promise.all(
        [["questions"], ["review-queue"], ["counts"], ["levels"], ["audit"]].map((queryKey) =>
          client.invalidateQueries({ queryKey }),
        ),
      );
    },
  });
}

/** Drops the uploaded file without importing it. */
export function useCancelImport() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (importId: string) =>
      unwrap(api.DELETE("/admin/v1/question-imports/{importId}", { params: { path: { importId } } })),
    onSuccess: () => client.setQueryData(openImport, null),
  });
}
