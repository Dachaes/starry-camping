"use client";

import { useQuery } from "@tanstack/react-query";

import { getConstellationLines } from "@/api/constellations";

export function useConstellationLines() {
  return useQuery({
    queryKey: ["constellation-lines"],
    queryFn: getConstellationLines,
  });
}
