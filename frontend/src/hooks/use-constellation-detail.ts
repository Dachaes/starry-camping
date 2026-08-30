"use client";

import { useQuery } from "@tanstack/react-query";

import { getConstellationDetail } from "@/api/constellations";

export function useConstellationDetail(code?: string | null) {
  return useQuery({
    queryKey: ["constellation-detail", code],
    queryFn: () => getConstellationDetail(code ?? ""),
    enabled: Boolean(code),
  });
}
