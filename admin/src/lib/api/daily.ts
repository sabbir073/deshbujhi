"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { api, unwrap } from "./client";
import type { Schemas } from "./client";

export type DailyDay = Schemas["DailyDay"];
export type DailyQuestion = Schemas["DailyQuestion"];

const keys = {
  all: ["daily"] as const,
  week: ["daily", "week"] as const,
  candidates: (day: string, search: string) => ["daily", "candidates", day, search] as const,
};

export function useDailyPlan() {
  return useQuery({ queryKey: keys.week, queryFn: () => unwrap(api.GET("/admin/v1/daily-plan")) });
}

/** The approved questions that can still go into a day. Nothing is asked for a day that cannot be changed. */
export function useDailyCandidates(day: string, search: string, enabled: boolean) {
  return useQuery({
    queryKey: keys.candidates(day, search),
    queryFn: () =>
      unwrap(
        api.GET("/admin/v1/daily-plan/{day}/candidates", { params: { path: { day }, query: search ? { search } : {} } }),
      ),
    enabled,
    placeholderData: keepPreviousData,
  });
}

function refresh(client: ReturnType<typeof useQueryClient>) {
  return Promise.all([keys.all, ["audit"]].map((queryKey) => client.invalidateQueries({ queryKey })));
}

/** Sets the questions of one coming day. */
export function useSetDailyPlan() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: ({ day, questionIds }: { day: string; questionIds: string[] }) =>
      unwrap(api.PUT("/admin/v1/daily-plan/{day}", { params: { path: { day } }, body: { question_ids: questionIds } })),
    onSuccess: () => refresh(client),
  });
}

/** Fills every open day of the week up with a mix of levels. */
export function useAutoFillDailyPlan() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: () => unwrap(api.POST("/admin/v1/daily-plan/auto-fill")),
    onSuccess: () => refresh(client),
  });
}
