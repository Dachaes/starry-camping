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
  /** 고캠핑이 주지 않는 필드라 항상 비어 있다. 사진은 mainImageUrl 을 쓸 것 */
  thumbnailUrl: string | null;
  /** 백엔드가 고른 대표 사진. 사진이 없는 캠핑장이면 null */
  mainImageUrl?: string | null;
};

export type CampingPage = {
  content: CampingItem[];
  number: number;
  totalElements: number;
  totalPages: number;
};

export type CampingFilterSort = "STAR_SCORE" | "DISTANCE" | "NAME";

type CampingFilterItem = {
  id: number;
  contentId: string;
  name: string;
  lineIntro: string | null;
  doNm: string | null;
  sigunguNm: string | null;
  addr1: string | null;
  mapX: number | null;
  mapY: number | null;
  indutyList: string[] | null;
  lctCl: string | null;
  sbrsCl: string | null;
  manageSttus: string | null;
  mainImageUrl: string | null;
  distanceKm: number | null;
  starScore: number | null;
  starGrade: string | null;
};

type CampingFilterResult = {
  totalMatched: number;
  returned: number;
  items: CampingFilterItem[];
};

export type CampingFilterParams = {
  doNm?: string;
  sigunguNm?: string;
  keyword?: string;
  lat?: number;
  lng?: number;
  radiusKm?: number;
  induty?: string[];
  sbrs?: string[];
  minStarScore?: number;
  sort?: CampingFilterSort;
  size?: number;
};

/**
 * GET /api/v1/campings/{id} 응답.
 */
export type CampingDetail = {
  contentId: string | null;
  name: string;
  /** 한줄소개 */
  lineIntro: string | null;
  /** 상세소개 */
  intro: string | null;
  featureNm: string | null;

  doNm: string | null;
  sigunguNm: string | null;
  addr1: string | null;
  addr2: string | null;
  /** 오시는 길 */
  direction: string | null;
  /** 경도 */
  mapX: number | null;
  /** 위도 */
  mapY: number | null;
  tel: string | null;
  homepage: string | null;

  /** 예약구분. 없음/전화+인터넷/인터넷/전화 */
  resveCl: string | null;
  resveUrl: string | null;

  /** 야영장 구분. 쉼표 구분 (일반야영장/자동차야영장/글램핑/카라반/캠프닉) */
  indutyList: string | null;
  /** 입지구분. 쉼표로 여러 개 가능 ("산,숲") */
  lctCl: string | null;
  /** 사업주체. 민간/공공 */
  facilityDivNm: string | null;
  /** 운영주체. 직영/위탁 */
  manageDivNm: string | null;
  /** 운영상태. 운영/휴장 */
  manageSttus: string | null;

  /** 부대시설. 쉼표 구분 (전기/온수/무선인터넷/장작판매 등) */
  sbrsCl: string | null;
  sbrsEtc: string | null;
  /** 테마환경. 쉼표 구분 */
  themaEnvrnCl: string | null;
  /** 장비대여. 쉼표 구분 */
  eqpmnLendCl: string | null;
  animalCmgCl: string | null;
  /** 화로대구분. 개별/공동/불가 */
  brazierCl: string | null;

  glampSiteCo: number | null;
  caravSiteCo: number | null;
  autoSiteCo: number | null;
  gnrlSiteCo: number | null;
  /** 사이트 바닥 재질. 쉼표 구분 ("잔디,자갈") */
  siteBottomCl: string | null;

  toiletCo: number | null;
  swrmCo: number | null;
  wtrplcCo: number | null;
  /** 소화기 수 */
  extshrCo: number | null;
  fireSensorCo: number | null;

  glampInnerFclty: string | null;
  caravInnerFclty: string | null;
  /** 주변이용가능시설. 쉼표 구분 */
  posblFcltyCl: string | null;
  /** Y/N */
  clturEventAt: string | null;
  /** Y/N */
  exprnProgrmAt: string | null;

  /** 휴장·휴무 기간 시작일. 성수기 아님 */
  hvofBgnde: string | null;
  hvofEnddle: string | null;
  /** 운영기간. 쉼표 구분 ("봄,가을") */
  operPdCl: string | null;
  /** 운영일 ("주말") */
  operDeCl: string | null;

  firstImageUrl: string | null;
  thumbnailUrl: string | null;
  mainImageUrl: string | null;
  imageUrls: string[] | null;
};

/** "전기,온수" 처럼 쉼표로 붙어 오는 값을 배열로 분리. 빈 값이면 빈 배열 */
export function splitCodeList(value: string | null | undefined) {
  if (!value) return [];

  return value
    .split(",")
    .map((item) => item.trim())
    .filter(Boolean);
}

/** 빈 문자열로 오는 필드용. 공백만 있으면 null */
export function textOrNull(value: string | null | undefined) {
  const trimmed = value?.trim();
  return trimmed ? trimmed : null;
}

export async function getNearbyCampings(lat: number, lng: number, signal?: AbortSignal, size = 20) {
  const response = await apiRequest<{
    success: boolean;
    data: CampingItem[] | null;
    message: string | null;
  }>("/api/v1/campings/nearby", { signal }, { lat, lng, radiusKm: 30, size });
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

export async function searchCampings(keyword: string, page: number, signal?: AbortSignal) {
  const response = await apiRequest<{
    success: boolean;
    data: CampingPage | null;
    message: string | null;
  }>("/api/v1/campings/search", { signal }, { keyword, page, size: 20 });

  if (!response.success || !response.data) {
    throw new Error(response.message ?? "캠핑장 검색 결과를 불러오지 못했습니다.");
  }
  return response.data;
}

export async function filterCampings(params: CampingFilterParams, signal?: AbortSignal) {
  const response = await apiRequest<{
    success: boolean;
    data: CampingFilterResult | null;
    message: string | null;
  }>("/api/v1/campings/filter", { signal }, params);

  if (!response.success || !response.data) {
    throw new Error(response.message ?? "캠핑장 조건 검색 결과를 불러오지 못했습니다.");
  }

  return response.data.items.map((item): CampingItem => ({
    id: item.id,
    contentId: item.contentId,
    name: item.name,
    lineIntro: item.lineIntro,
    doNm: item.doNm,
    sigunguNm: item.sigunguNm,
    addr1: item.addr1,
    mapX: item.mapX,
    mapY: item.mapY,
    indutyList: item.indutyList?.join(",") ?? null,
    facilityDivNm: null,
    sbrsCl: item.sbrsCl,
    animalCmgCl: null,
    resveCl: null,
    thumbnailUrl: item.mainImageUrl,
    mainImageUrl: item.mainImageUrl,
  }));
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
