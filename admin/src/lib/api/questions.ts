"use client";

import { keepPreviousData, useMutation, useMutationState, useQuery, useQueryClient } from "@tanstack/react-query";

import { api, unwrap } from "./client";
import type { Schemas } from "./client";

export type Question = Schemas["Question"];
export type QuestionRow = Schemas["QuestionRow"];
export type QuestionInput = Schemas["QuestionInput"];
export type QuestionType = Schemas["QuestionType"];
export type QuestionStatus = Schemas["QuestionStatus"];
export type ReviewItem = Schemas["ReviewItem"];
export type ReviewDecision = Schemas["ReviewDecision"]["decision"];

/** What the questions list is narrowed to. Empty values mean "all". */
export type QuestionFilters = {
  search: string;
  level: number | null;
  type: QuestionType | null;
  status: QuestionStatus | null;
  office: string | null;
  areaNote: boolean;
  page: number;
};

export const QUESTIONS_PER_PAGE = 25;

const keys = {
  questions: ["questions"] as const,
  list: (filters: QuestionFilters) => ["questions", "list", filters] as const,
  one: (id: string) => ["questions", "one", id] as const,
  queue: ["review-queue"] as const,
  offices: ["offices"] as const,
};

export function useQuestions(filters: QuestionFilters) {
  return useQuery({
    queryKey: keys.list(filters),
    queryFn: () =>
      unwrap(
        api.GET("/admin/v1/questions", {
          params: {
            query: {
              search: filters.search || undefined,
              level: filters.level ?? undefined,
              type: filters.type ?? undefined,
              status: filters.status ?? undefined,
              office: filters.office ?? undefined,
              area_note: filters.areaNote || undefined,
              offset: filters.page * QUESTIONS_PER_PAGE,
              limit: QUESTIONS_PER_PAGE,
            },
          },
        }),
      ),
    // The rows stay on screen while the next page or a narrower list loads.
    placeholderData: keepPreviousData,
  });
}

export function useQuestion(id: string | null) {
  return useQuery({
    queryKey: keys.one(id ?? ""),
    queryFn: () => unwrap(api.GET("/admin/v1/questions/{questionId}", { params: { path: { questionId: id ?? "" } } })),
    enabled: id !== null,
  });
}

/**
 * A change to one question. The API answers with the question, which replaces the copy on screen.
 * The lists, the queue, the counts of the side bar and the levels all depend on it.
 */
function useQuestionMutation<Input>(run: (input: Input) => Promise<Question>, mutationKey?: readonly string[]) {
  const client = useQueryClient();
  return useMutation({
    mutationKey,
    mutationFn: run,
    onSuccess: (question) => {
      client.setQueryData(keys.one(question.id), question);
      const stale = [["questions", "list"], keys.queue, ["counts"], ["levels"], ["sources"], ["audit"], ["overview"]];
      return Promise.all(stale.map((queryKey) => client.invalidateQueries({ queryKey })));
    },
  });
}

/** Saves a new question, or a new version of an existing one. */
export function useSaveQuestion(id: string | null) {
  return useQuestionMutation((body: QuestionInput) =>
    id === null
      ? unwrap(api.POST("/admin/v1/questions", { body }))
      : unwrap(api.PUT("/admin/v1/questions/{questionId}", { params: { path: { questionId: id } }, body })),
  );
}

type Step = "submit" | "retire" | "restore" | "assign";

/** A step of one version of a question. The version only tells the refusals of different versions apart. */
type StepInput = { id: string; step: Step; version?: number };

const stepKey = ["question-step"] as const;

/** Moves a question along: to review, out of the game, back to a draft, or to the reviewer who takes it. */
export function useQuestionStep() {
  return useQuestionMutation(
    ({ id, step }: StepInput) =>
      unwrap(api.POST(`/admin/v1/questions/{questionId}/${step}`, { params: { path: { questionId: id } } })),
    stepKey,
  );
}

/**
 * The refusal of the last step tried on this version of a question, if it was refused.
 * A new question moves to its own page between the save and the step, so the page that
 * shows the refusal is not the one that asked.
 */
export function useLastStepRefusal(question: Question | null): unknown {
  const last = useMutationState({ filters: { mutationKey: stepKey }, select: (mutation) => mutation.state }).at(-1);
  const asked = last?.variables as StepInput | undefined;
  if (!question || last?.status !== "error") return null;
  return asked?.id === question.id && asked.version === question.version ? last.error : null;
}

export function useReviewQuestion() {
  return useQuestionMutation(({ id, decision, note }: { id: string; decision: ReviewDecision; note: string }) =>
    unwrap(
      api.POST("/admin/v1/questions/{questionId}/review", {
        params: { path: { questionId: id } },
        body: { decision, note },
      }),
    ),
  );
}

export function useReviewQueue() {
  return useQuery({
    queryKey: keys.queue,
    queryFn: () => unwrap(api.GET("/admin/v1/review-queue")),
  });
}

export function useOffices() {
  return useQuery({
    queryKey: keys.offices,
    queryFn: async () => (await unwrap(api.GET("/admin/v1/offices"))).items,
  });
}
