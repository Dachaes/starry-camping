"use client";

import { useQuery } from "@tanstack/react-query";

import { getCampingDetail } from "@/api/campings";

/**
 * 캠핑장 상세. /campgrounds?id=8 의 id로 조회
 *
 * 지도 카드(CampsiteCard)와 queryKey가 같아 카드 → 상세 이동 시 캐시 재사용
 */
export function useCampingDetail(id: number | null) {
  return useQuery({
    queryKey: ["camping-detail", id],
    queryFn: ({ signal }) => getCampingDetail(id as number, signal),
    enabled: id !== null,
    staleTime: 1000 * 60 * 10,
    // 없는 id면 서버가 500을 주는데 재시도해도 복구 안 됨. 기본 3회는 스피너만 길어짐
    retry: 1,
  });
}
