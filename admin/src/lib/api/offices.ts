"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

import { api, unwrap } from "./client";
import type { Schemas } from "./client";

export type Office = Schemas["Office"];
export type OfficeRow = Schemas["OfficeRow"];
export type OfficeInput = Schemas["OfficeInput"];

const keys = {
  offices: ["offices"] as const,
  office: (key: string) => ["offices", key] as const,
};

export function useOffices() {
  return useQuery({
    queryKey: keys.offices,
    queryFn: async () => (await unwrap(api.GET("/admin/v1/offices"))).items,
  });
}

/** One office with everything its card says. The list holds only what its rows show. */
export function useOffice(key: string | null) {
  return useQuery({
    queryKey: keys.office(key ?? ""),
    queryFn: () => unwrap(api.GET("/admin/v1/offices/{officeKey}", { params: { path: { officeKey: key ?? "" } } })),
    enabled: key !== null,
  });
}

/** Adds an office, or saves a change to the one with the given key. */
export function useSaveOffice(key: string | null) {
  const client = useQueryClient();
  return useMutation({
    mutationFn: (body: OfficeInput) =>
      key === null
        ? unwrap(api.POST("/admin/v1/offices/new", { body }))
        : unwrap(api.PUT("/admin/v1/offices/{officeKey}", { params: { path: { officeKey: key } }, body })),
    onSuccess: (office) => {
      client.setQueryData(keys.office(office.key), office);
      return Promise.all([keys.offices, ["audit"]].map((queryKey) => client.invalidateQueries({ queryKey })));
    },
  });
}
