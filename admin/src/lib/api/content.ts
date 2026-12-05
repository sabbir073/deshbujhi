"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { api, unwrap } from "./client";
import type { Schemas } from "./client";

export type Source = Schemas["Source"];
export type SourceInput = Schemas["SourceInput"];
export type Level = Schemas["Level"];
export type LevelRow = Schemas["LevelRow"];
export type LevelInput = Schemas["LevelInput"];
export type LevelCommentInput = Schemas["LevelCommentInput"];

const keys = {
  sources: ["sources"] as const,
  source: (id: string) => ["sources", id] as const,
  levels: ["levels"] as const,
  level: (id: number) => ["levels", id] as const,
};

/** Changes to content show up in the audit log and in the overview, so both are read again. */
const alsoStale = [["audit"], ["overview"]];

function useContentMutation<Input, Output>(
  run: (input: Input) => Promise<Output>,
  stale: readonly unknown[],
  onDone?: (output: Output) => void,
) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: run,
    onSuccess: (output) => {
      onDone?.(output);
      return Promise.all([stale, ...alsoStale].map((queryKey) => client.invalidateQueries({ queryKey })));
    },
  });
}

export function useSources() {
  return useQuery({
    queryKey: keys.sources,
    queryFn: async () => (await unwrap(api.GET("/admin/v1/sources"))).items,
  });
}

/** One source with its text, which the list leaves out. */
export function useSource(id: string | null) {
  return useQuery({
    queryKey: keys.source(id ?? ""),
    queryFn: () => unwrap(api.GET("/admin/v1/sources/{sourceId}", { params: { path: { sourceId: id ?? "" } } })),
    enabled: id !== null,
  });
}

export function useSaveSource() {
  return useContentMutation(
    ({ id, input }: { id: string | null; input: SourceInput }) =>
      id === null
        ? unwrap(api.POST("/admin/v1/sources", { body: input }))
        : unwrap(api.PUT("/admin/v1/sources/{sourceId}", { params: { path: { sourceId: id } }, body: input })),
    keys.sources,
  );
}

export function useMarkSourceChecked() {
  return useContentMutation(
    (sourceId: string) => unwrap(api.POST("/admin/v1/sources/{sourceId}/checked", { params: { path: { sourceId } } })),
    keys.sources,
  );
}

export function useMarkSourceChanged() {
  return useContentMutation(
    ({ sourceId, pullQuestions }: { sourceId: string; pullQuestions: boolean }) =>
      unwrap(
        api.POST("/admin/v1/sources/{sourceId}/changed", {
          params: { path: { sourceId } },
          body: { pull_questions: pullQuestions },
        }),
      ),
    keys.sources,
  );
}

export function useDeleteSource() {
  return useContentMutation(
    (sourceId: string) => unwrap(api.DELETE("/admin/v1/sources/{sourceId}", { params: { path: { sourceId } } })),
    keys.sources,
  );
}

export function useLevels() {
  return useQuery({
    queryKey: keys.levels,
    queryFn: () => unwrap(api.GET("/admin/v1/levels")),
  });
}

export function useLevel(levelId: number) {
  return useQuery({
    queryKey: keys.level(levelId),
    queryFn: () => unwrap(api.GET("/admin/v1/levels/{levelId}", { params: { path: { levelId } } })),
    enabled: Number.isInteger(levelId) && levelId > 0,
  });
}

/** A change to one level. The API answers with the level, which replaces the copy on screen. */
function useLevelMutation<Input>(run: (input: Input) => Promise<Level>) {
  const client = useQueryClient();
  return useContentMutation(run, keys.levels, (level) => client.setQueryData(keys.level(level.id), level));
}

export function useCreateLevel() {
  return useLevelMutation((body: LevelInput) => unwrap(api.POST("/admin/v1/levels", { body })));
}

export function useUpdateLevel(levelId: number) {
  return useLevelMutation((body: LevelInput) =>
    unwrap(api.PUT("/admin/v1/levels/{levelId}", { params: { path: { levelId } }, body })),
  );
}

export function usePublishLevel(levelId: number) {
  return useLevelMutation(() =>
    unwrap(api.POST("/admin/v1/levels/{levelId}/publish", { params: { path: { levelId } } })),
  );
}

export function useSaveLevelComment(levelId: number) {
  return useLevelMutation(({ commentId, body }: { commentId: string | null; body: LevelCommentInput }) =>
    commentId === null
      ? unwrap(api.POST("/admin/v1/levels/{levelId}/comments", { params: { path: { levelId } }, body }))
      : unwrap(
          api.PUT("/admin/v1/levels/{levelId}/comments/{commentId}", {
            params: { path: { levelId, commentId } },
            body,
          }),
        ),
  );
}

export function useRemoveLevelComment(levelId: number) {
  return useLevelMutation((commentId: string) =>
    unwrap(api.DELETE("/admin/v1/levels/{levelId}/comments/{commentId}", { params: { path: { levelId, commentId } } })),
  );
}
