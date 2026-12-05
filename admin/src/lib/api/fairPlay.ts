"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { api, unwrap } from "./client";
import type { Schemas } from "./client";

export type FairPlay = Schemas["FairPlay"];
export type FlaggedPlayer = Schemas["FlaggedPlayer"];
export type BoardKind = Schemas["BoardKind"];
export type BoardRow = Schemas["BoardRow"];
export type DistrictRow = Schemas["DistrictRow"];

const keys = {
  fairPlay: ["fair-play"] as const,
  page: ["fair-play", "page"] as const,
  players: (board: BoardKind) => ["fair-play", "players", board] as const,
  districts: ["fair-play", "districts"] as const,
};

/** Where the browser gets the CSV file of the weekly board. */
export const weekExportUrl = "/admin/v1/fair-play/export";

/** The numbers of the week and the flagged players. */
export function useFairPlay() {
  return useQuery({ queryKey: keys.page, queryFn: () => unwrap(api.GET("/admin/v1/fair-play")) });
}

/** The top players of the week or of all time. Asked for only while its tab is open. */
export function usePlayerBoard(board: BoardKind, enabled: boolean) {
  return useQuery({
    queryKey: keys.players(board),
    queryFn: () => unwrap(api.GET("/admin/v1/boards/players", { params: { query: { board } } })),
    enabled,
  });
}

export function useDistrictBoard(enabled: boolean) {
  return useQuery({
    queryKey: keys.districts,
    queryFn: () => unwrap(api.GET("/admin/v1/boards/districts")),
    enabled,
  });
}

/** What support can do about a flag. Hiding needs a reason. */
export type FlagAction = { action: "clear" | "show"; playerId: string } | { action: "hide"; playerId: string; reason: string };

async function runFlagAction(change: FlagAction): Promise<void> {
  const params = { path: { playerId: change.playerId } };
  switch (change.action) {
    case "clear":
      await unwrap(api.DELETE("/admin/v1/fair-play/flags/{playerId}", { params }));
      return;
    case "hide":
      await unwrap(api.PUT("/admin/v1/fair-play/hidden/{playerId}", { params, body: { reason: change.reason } }));
      return;
    case "show":
      await unwrap(api.DELETE("/admin/v1/fair-play/hidden/{playerId}", { params }));
  }
}

/** Clears a flag, hides a player or shows them again, and brings the page and the lists of players up to date. */
export function useFlagAction() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: runFlagAction,
    onSuccess: () =>
      Promise.all(
        [keys.fairPlay, ["players"], ["audit"]].map((queryKey) => client.invalidateQueries({ queryKey })),
      ),
  });
}
