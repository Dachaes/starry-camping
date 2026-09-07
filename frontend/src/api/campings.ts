import { apiRequest } from "@/api/client";

export type CampingItem = {
  id: number;
  contentId: string;
  name: string;
  lineIntro: string | null;
  doNm: string | null;
  sigunguNm: string | null;
  addr1: string | null;
  mapX: number | null;
  mapY: number | null;
  indutyList: string | null;
  facilityDivNm: string | null;
  sbrsCl: string | null;
  animalCmgCl: string | null;
  resveCl: string | null;
  thumbnailUrl: string | null;
};

export type CampingPage = {
  content: CampingItem[];
  number: number;
  totalElements: number;
  totalPages: number;
};

export type CampingDetail = Omit<CampingItem, "id"> & {
  firstImageUrl: string | null;
};

export async function getNearbyCampings(lat: number, lng: number, signal?: AbortSignal) {
  const response = await apiRequest<{
    success: boolean;
    data: CampingItem[] | null;
    message: string | null;
  }>("/api/v1/campings/nearby", { signal }, { lat, lng, radiusKm: 30, size: 20 });
  if (!response.success || !response.data) {
    throw new Error(response.message ?? "주변 캠핑장을 불러오지 못했습니다.");
  }
  return response.data;
}

export async function getCampingDetail(id: number, signal?: AbortSignal) {
  const response = await apiRequest<{
    success: boolean;
    data: CampingDetail | null;
    message: string | null;
  }>(`/api/v1/campings/${id}`, { signal });
  if (!response.success || !response.data) {
    throw new Error(response.message ?? "캠핑장 상세 정보를 불러오지 못했습니다.");
  }
  return response.data;
}

export async function getCampings(region: string | undefined, page: number, signal?: AbortSignal) {
  const [province, ...district] = region?.trim().split(/\s+/) ?? [];
  const doNm = province === "전체" ? undefined : province;
  const districtName = district.join(" ");
  const sigunguNm = districtName && districtName !== "전체" ? districtName : undefined;
  const response = await apiRequest<{
    success: boolean;
    data: CampingPage | null;
    message: string | null;
  }>("/api/v1/campings", { signal }, { doNm, sigunguNm, page, size: 20 });

  if (!response.success || !response.data) {
    throw new Error(response.message ?? "캠핑장을 불러오지 못했습니다.");
  }
  return response.data;
}
