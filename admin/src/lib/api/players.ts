"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { api, unwrap } from "./client";
import type { Schemas } from "./client";

export type Player = Schemas["Player"];
export type PlayerRow = Schemas["PlayerRow"];
export type PlayerRound = Schemas["PlayerRound"];
export type PlayerFilter = Schemas["PlayerFilter"];
export type PlayerSort = Schemas["PlayerSort"];

/** What narrows and orders the list of players. */
export type PlayerQuery = {
  search: string;
  filter: PlayerFilter;
  sort: PlayerSort;
};

export type ReportedPlayer = Schemas["ReportedPlayer"];

export const PLAYERS_PER_PAGE = 25;

const keys = {
  players: ["players"] as const,
  reported: ["players", "reported"] as const,
  list: (query: PlayerQuery, page: number) => ["players", "list", query, page] as const,
  one: (id: string) => ["players", "one", id] as const,
};

/** Where the browser gets the CSV file of the players that fit a query. */
export function playersExportUrl(query: PlayerQuery): string {
  const params = new URLSearchParams({ filter: query.filter, sort: query.sort });
  if (query.search) params.set("search", query.search);
  return `/admin/v1/players/export?${params}`;
}

export function usePlayers(query: PlayerQuery, page: number) {
  return useQuery({
    queryKey: keys.list(query, page),
    queryFn: () =>
      unwrap(
        api.GET("/admin/v1/players", {
          params: {
            query: {
              search: query.search || undefined,
              filter: query.filter,
              sort: query.sort,
              offset: page * PLAYERS_PER_PAGE,
              limit: PLAYERS_PER_PAGE,
            },
          },
        }),
      ),
    // The rows stay on screen while the next page or a narrower list loads.
    placeholderData: keepPreviousData,
  });
}

export function usePlayer(id: string) {
  return useQuery({
    queryKey: keys.one(id),
    queryFn: () => unwrap(api.GET("/admin/v1/players/{playerId}", { params: { path: { playerId: id } } })),
  });
}

/** The players other players reported, the most reported first. */
export function useReportedPlayers() {
  return useQuery({ queryKey: keys.reported, queryFn: () => unwrap(api.GET("/admin/v1/player-reports", {})) });
}

/** Closes the open reports about a player. The reason goes to the audit log. */
export function useSettlePlayerReports() {
  const client = useQueryClient();
  return useMutation({
    mutationFn: async ({ playerId, reason }: { playerId: string; reason: string }) => {
      await unwrap(api.POST("/admin/v1/players/{playerId}/reports-settled", { params: { path: { playerId } }, body: { reason } }));
    },
    onSuccess: () =>
      Promise.all([keys.reported, ["audit"], ["overview"]].map((queryKey) => client.invalidateQueries({ queryKey }))),
  });
}

/** The changes support can make to a player. Each needs a reason. */
export type SupportAction = "suspend" | "unsuspend" | "photo" | "shield" | "reset" | "export" | "delete";

/** What an action gives back: the player as they stand, their data, or nothing once they are deleted. */
type SupportResult = { player?: Player; data?: Record<string, unknown> };

async function runSupportAction(playerId: string, action: SupportAction, reason: string): Promise<SupportResult> {
  const request = { params: { path: { playerId } }, body: { reason } };
  switch (action) {
    case "suspend":
      return { player: await unwrap(api.PUT("/admin/v1/players/{playerId}/suspension", request)) };
    case "unsuspend":
      return { player: await unwrap(api.DELETE("/admin/v1/players/{playerId}/suspension", request)) };
    case "photo":
      return { player: await unwrap(api.POST("/admin/v1/players/{playerId}/photo-removal", request)) };
    case "shield":
      return { player: await unwrap(api.POST("/admin/v1/players/{playerId}/shield", request)) };
    case "reset":
      return { player: await unwrap(api.POST("/admin/v1/players/{playerId}/progress-reset", request)) };
    case "export":
      return { data: await unwrap(api.POST("/admin/v1/players/{playerId}/data-export", request)) };
    case "delete":
      await unwrap(api.DELETE("/admin/v1/players/{playerId}", request));
      return {};
  }
}

/** Runs a support action and brings the page of the player and the lists up to date. */
export function useSupportAction(playerId: string) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: ({ action, reason }: { action: SupportAction; reason: string }) =>
      runSupportAction(playerId, action, reason),
    onSuccess: (result, { action }) => {
      if (result.player) client.setQueryData(keys.one(playerId), result.player);
      if (action === "delete") client.removeQueries({ queryKey: keys.one(playerId) });
      return Promise.all(
        [["players", "list"], ["audit"], ["overview"]].map((queryKey) => client.invalidateQueries({ queryKey })),
      );
    },
  });
}
