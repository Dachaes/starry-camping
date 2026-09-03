import { apiRequest } from "@/api/client";

/** 백엔드 공통 응답 래퍼 ({ success, data, message }) */
type ApiEnvelope<T> = {
  success: boolean;
  data: T | null;
  message: string | null;
};

export type MedicalType = "ALL" | "EMERGENCY" | "HOSPITAL" | "PHARMACY";

export type MedicalFacility = {
  type: Exclude<MedicalType, "ALL">;
  name: string;
  addr: string | null;
  tel: string | null;
  lat: number | null;
  lng: number | null;
  distanceKm: number | null;
};

export type GetMedicalNearbyParams = {
  lat: number;
  lng: number;
  type?: MedicalType;
  size?: number;
};

export async function getMedicalNearby({
  lat,
  lng,
  type = "ALL",
  size = 20,
}: GetMedicalNearbyParams) {
  const response = await apiRequest<ApiEnvelope<MedicalFacility[]>>(
    "/api/v1/safety/medical/nearby",
    undefined,
    { lat, lng, type, size },
  );

  if (!response.success) {
    throw new Error(response.message ?? "주변 의료 시설을 불러오지 못했습니다.");
  }

  return response.data ?? [];
}

export type AlertCategory = "WEATHER" | "EARTHQUAKE" | "FOREST_FIRE";
export type AlertLevel = "INFO" | "CAUTION" | "WARNING" | "DANGER";

export type SafetyAlert = {
  category: AlertCategory;
  level: AlertLevel;
  /** 심각도 표시 문구. 출처마다 달라서 백엔드가 준 값을 그대로 씁니다. (관심 / 낮음 / 주의보 …) */
  levelLabel: string | null;
  icon: string | null;
  title: string;
  summary: string | null;
  region: string | null;
  /** 출처마다 형식이 다릅니다. (20260831024920, 2026-09-03 17 …) */
  announcedAt: string | null;
  source: string | null;
};

export async function getSafetyAlerts({ lat, lng }: { lat: number; lng: number }) {
  const response = await apiRequest<ApiEnvelope<SafetyAlert[]>>(
    "/api/v1/safety/alerts",
    undefined,
    { lat, lng },
  );

  if (!response.success) {
    throw new Error(response.message ?? "재난·기상 정보를 불러오지 못했습니다.");
  }

  return response.data ?? [];
}

export type GuideCategory = "GUIDE" | "ACTION";

export type SafetyGuideItem = {
  id: number;
  category: GuideCategory;
  icon: string | null;
  title: string;
  summary: string | null;
  content: string;
  /** 공공기관 자료를 인용한 경우에만 값이 있습니다. */
  source: string | null;
  displayOrder: number;
};

export async function getSafetyGuides(category?: GuideCategory) {
  const response = await apiRequest<ApiEnvelope<SafetyGuideItem[]>>(
    "/api/v1/safety/guides",
    undefined,
    category ? { category } : undefined,
  );

  if (!response.success) {
    throw new Error(response.message ?? "안전 가이드를 불러오지 못했습니다.");
  }

  return response.data ?? [];
}
