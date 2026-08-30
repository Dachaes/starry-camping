"use client";

import { useQuery } from "@tanstack/react-query";

import { getConstellations } from "@/api/constellations";

export function useConstellations() {
  return useQuery({
    queryKey: ["constellations"],
    queryFn: getConstellations,
  });
}
