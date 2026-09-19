"use client";

import { useQuery } from "@tanstack/react-query";

import { getNearbyWellness } from "@/api/wellness";

type UseNearbyWellnessParams = {
  latitude: number | null;
  longitude: number | null;
};

/**
 * 주변 관광지(웰니스).
 * 지역 편차가 커서 0건인 곳도 있음 → 빈 목록 처리 필요
 */
export function useNearbyWellness({ latitude, longitude }: UseNearbyWellnessParams) {
  return useQuery({
    queryKey: ["wellness-nearby", latitude, longitude],
    queryFn: ({ signal }) => getNearbyWellness(latitude as number, longitude as number, signal),
    enabled: latitude !== null && longitude !== null,
    staleTime: 1000 * 60 * 10,
  });
}
