"use client";

import { useQuery } from "@tanstack/react-query";

import { getMoonInfo, type GetMoonParams } from "@/api/moon";

export function useMoonInfo(params: GetMoonParams) {
  return useQuery({
    queryKey: ["moon-info", params],
    queryFn: () => getMoonInfo(params),
    enabled: Boolean(params.lat !== undefined && params.lng !== undefined),
  });
}
