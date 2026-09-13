import { apiRequest } from "@/api/client";

/**
 * 주변 관광지. 한국관광공사 국문 관광정보(KorService2) 기반.
 * 숙박·음식점·야영장은 백엔드에서 이미 걸러서 내려온다
 */
export type TourismItem = {
  contentId: string;
  contentTypeId: string | null;
  /** 관광지 · 문화시설 · 축제공연행사 · 여행코스 · 레포츠 · 쇼핑 */
  typeName: string | null;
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

type ApiEnvelope<T> = {
  success: boolean;
  data: T | null;
  message: string | null;
};

export const TOURISM_RADIUS_M = 10000;
export const TOURISM_ROWS = 20;

export async function getNearbyTourism(lat: number, lng: number, signal?: AbortSignal) {
  const body = await apiRequest<ApiEnvelope<TourismItem[]>>(
    "/api/v1/tourism/nearby",
    { signal },
    { lat, lng, radius: TOURISM_RADIUS_M, numOfRows: TOURISM_ROWS },
  );

  return body.data ?? [];
}
