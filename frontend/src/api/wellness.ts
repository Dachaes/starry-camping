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

export function getNearbyWellness(lat: number, lng: number, signal?: AbortSignal) {
  return apiRequest<WellnessItem[]>(
    "/api/v1/wellness",
    { signal },
    {
      lat,
      lng,
      radius: 15000,
      numOfRows: 20,
    },
  );
}
