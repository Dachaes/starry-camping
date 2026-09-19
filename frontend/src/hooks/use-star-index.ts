"use client";

import { useQuery } from "@tanstack/react-query";

import { getStarIndex } from "@/api/starIndex";

type UseStarIndexParams = {
  latitude: number | null;
  longitude: number | null;
};

/**
 * 별 보기 지수.
 * 홈 화면은 현재 위치 기준, 상세 페이지는 캠핑장 좌표 기준
 */
export function useStarIndex({ latitude, longitude }: UseStarIndexParams) {
  return useQuery({
    queryKey: ["star-index", latitude, longitude],
    queryFn: () => getStarIndex(latitude as number, longitude as number),
    enabled: latitude !== null && longitude !== null,
    staleTime: 1000 * 60 * 10,
  });
}
