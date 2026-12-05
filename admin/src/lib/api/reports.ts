"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { api, unwrap } from "./client";
import type { Schemas } from "./client";

export type ReportState = Schemas["ReportState"];
export type ReportReason = Schemas["ReportReason"];
export type ReportQueue = Schemas["ReportQueue"];
export type ReportedQuestion = Schemas["ReportedQuestion"];
export type ReportsClosed = Schemas["ReportsClosed"];

const keys = {
  reports: ["reports"] as const,
  queue: (state: ReportState) => ["reports", "queue", state] as const,
  one: (questionId: string, state: ReportState) => ["reports", "one", questionId, state] as const,
};

/** The reported questions of one tab and the size of every tab. */
export function useReportQueue(state: ReportState) {
  return useQuery({
    queryKey: keys.queue(state),
    queryFn: () => unwrap(api.GET("/admin/v1/reports", { params: { query: { state } } })),
    // The rows stay on screen while another tab loads.
    placeholderData: keepPreviousData,
  });
}

/** One reported question with what the players wrote. Nothing is asked for while no question is picked. */
export function useReportedQuestion(questionId: string | undefined, state: ReportState) {
  return useQuery({
    queryKey: keys.one(questionId ?? "", state),
    queryFn: () =>
      unwrap(
        api.GET("/admin/v1/reports/{reportedQuestionId}", {
          params: { path: { reportedQuestionId: questionId ?? "" }, query: { state } },
        }),
      ),
    enabled: questionId !== undefined,
  });
}

/** Keeps a reported question out of new rounds, or lets it in again. */
export function usePullQuestion(questionId: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (pulled: boolean) =>
      unwrap(
        api.PUT("/admin/v1/reports/{reportedQuestionId}/pull", {
          params: { path: { reportedQuestionId: questionId } },
          body: { pulled },
        }),
      ),
    onSuccess: (question) => {
      client.setQueryData(keys.one(questionId, "open"), question);
      return Promise.all([["reports", "queue"], ["audit"]].map((queryKey) => client.invalidateQueries({ queryKey })));
    },
  });
}

/** How the open reports of a question are closed: the question was fixed, or nothing was wrong. */
export type ReportClosing = "fix" | "dismiss";

/** Closes the open reports of a question and brings the queue and the counts of the side bar up to date. */
export function useCloseReports(questionId: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (closing: ReportClosing) => {
      const request = { params: { path: { reportedQuestionId: questionId } } };
      return closing === "fix"
        ? unwrap(api.POST("/admin/v1/reports/{reportedQuestionId}/fix", request))
        : unwrap(api.POST("/admin/v1/reports/{reportedQuestionId}/dismiss", request));
    },
    onSuccess: () =>
      Promise.all(
        [keys.reports, ["audit"], ["overview"], ["counts"]].map((queryKey) => client.invalidateQueries({ queryKey })),
      ),
  });
}
