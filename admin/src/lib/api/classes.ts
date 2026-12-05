"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { api, unwrap } from "./client";
import type { Schemas } from "./client";

export type ClassList = Schemas["ClassList"];
export type ClassRow = Schemas["ClassRow"];
export type ClassDetail = Schemas["ClassDetail"];

const keys = {
  classes: ["classes"] as const,
  list: ["classes", "list"] as const,
  one: (id: string) => ["classes", "one", id] as const,
};

/** Where the browser gets the CSV file of every class. */
export const classesExportUrl = "/admin/v1/classes/export";

export function useClasses() {
  return useQuery({ queryKey: keys.list, queryFn: () => unwrap(api.GET("/admin/v1/classes")) });
}

/** One class with how it played this week. Nothing is asked for while no class is picked. */
export function useClass(id: string | undefined) {
  return useQuery({
    queryKey: keys.one(id ?? ""),
    queryFn: () => unwrap(api.GET("/admin/v1/classes/{classId}", { params: { path: { classId: id ?? "" } } })),
    enabled: id !== undefined,
  });
}

/** What support can do about a class. */
export type ClassAction =
  | { action: "message"; title: string; body: string }
  | { action: "dismiss_reports" }
  | { action: "close"; reason: string };

async function runClassAction(classId: string, change: ClassAction): Promise<void> {
  const params = { path: { classId } };
  switch (change.action) {
    case "message":
      await unwrap(
        api.POST("/admin/v1/classes/{classId}/message", { params, body: { title_bn: change.title, body_bn: change.body } }),
      );
      return;
    case "dismiss_reports":
      await unwrap(api.DELETE("/admin/v1/classes/{classId}/reports", { params }));
      return;
    case "close":
      await unwrap(api.DELETE("/admin/v1/classes/{classId}", { params, body: { reason: change.reason } }));
  }
}

/** Runs an action on a class and brings the list, the class and the audit log up to date. */
export function useClassAction(classId: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (change: ClassAction) => runClassAction(classId, change),
    onSuccess: (_, change) => {
      if (change.action === "close") client.removeQueries({ queryKey: keys.one(classId) });
      return Promise.all(
        [keys.classes, ["players"], ["audit"]].map((queryKey) => client.invalidateQueries({ queryKey })),
      );
    },
  });
}
