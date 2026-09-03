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
