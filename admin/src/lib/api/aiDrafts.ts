"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { api, unwrap } from "./client";
import type { Schemas } from "./client";

export type AiDraftBoard = Schemas["AiDraftBoard"];
export type AiDraftRun = Schemas["AiDraftRun"];
export type AiDraftRequest = Schemas["AiDraftRequest"];
export type AiDraft = Schemas["AiDraft"];
export type AiDraftUpdate = Schemas["AiDraftUpdate"];

const board = ["ai-drafts"] as const;

/** How often the board is read again while the model is still writing. */
const POLL_MS = 3000;

/** The member's own drafts and their last run. It is read again and again while a run is going. */
export function useAiBoard() {
  return useQuery({
    queryKey: board,
    queryFn: () => unwrap(api.GET("/admin/v1/ai-drafts")),
    refetchInterval: (query) => (query.state.data?.run?.status === "running" ? POLL_MS : false),
  });
}

/** Asks the model for new drafts. The answer comes later, on the board. */
export function useStartAiDrafts() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (request: AiDraftRequest) => unwrap(api.POST("/admin/v1/ai-drafts/run", { body: request })),
    onSuccess: (started) => client.setQueryData(board, started),
  });
}

/** Keeps, discards or changes one draft. */
export function useUpdateAiDraft() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: ({ id, update }: { id: string; update: AiDraftUpdate }) =>
      unwrap(api.PUT("/admin/v1/ai-drafts/{draftId}", { params: { path: { draftId: id } }, body: update })),
    onSuccess: (saved) =>
      client.setQueryData<AiDraftBoard>(
        board,
        (shown) => shown && { ...shown, drafts: shown.drafts.map((draft) => (draft.id === saved.id ? saved : draft)) },
      ),
  });
}

/** Sends the kept drafts to the review queue as questions. Gives how many there were. */
export function useSendAiDrafts() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: async () => (await unwrap(api.POST("/admin/v1/ai-drafts/send"))).sent,
    onSuccess: () =>
      Promise.all(
        [board, ["questions"], ["review-queue"], ["counts"], ["levels"], ["audit"]].map((queryKey) =>
          client.invalidateQueries({ queryKey }),
        ),
      ),
  });
}
