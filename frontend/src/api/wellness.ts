import { apiRequest } from "@/api/client";

export type WellnessItem = {
  contentId: string;
  title: string;
  addr1: string | null;
  addr2: string | null;
  tel: string | null;
  mapX: number | null;
  mapY: number | null;
  distanceM: number | null;
  firstImage: string | null;
  firstImage2: string | null;
  cat1: string | null;
  cat2: string | null;
  cat3: string | null;
};

/** 관광지 목록과 한 줄에 섞이므로 반경을 관광정보와 맞춘다. 다르면 거리순 정렬이 어긋난다 */
export const WELLNESS_RADIUS_M = 10000;
export const WELLNESS_ROWS = 20;

/** 웰니스 배지를 가리키는 data-type 값. 관광공사 contentTypeId(숫자)와 겹치지 않는다 */
export const WELLNESS_TYPE = "wellness";

export function getNearbyWellness(lat: number, lng: number, signal?: AbortSignal) {
  return apiRequest<WellnessItem[]>(
    "/api/v1/wellness",
    { signal },
    {
      lat,
      lng,
      radius: WELLNESS_RADIUS_M,
      numOfRows: WELLNESS_ROWS,
    },
  );
}

