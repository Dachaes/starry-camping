"use client";

import { useQuery } from "@tanstack/react-query";

import { getMedicalNearby, getSafetyAlerts, getSafetyGuides, type MedicalType } from "@/api/safety";

type UseMedicalNearbyParams = {
  latitude: number | null;
  longitude: number | null;
  type: MedicalType;
};

export function useMedicalNearby({ latitude, longitude, type }: UseMedicalNearbyParams) {
  return useQuery({
    queryKey: ["safety-medical", latitude, longitude, type],
    queryFn: () => getMedicalNearby({ lat: latitude as number, lng: longitude as number, type }),
    enabled: latitude !== null && longitude !== null,
  });
}

type UseSafetyAlertsParams = {
  latitude: number | null;
  longitude: number | null;
};

export function useSafetyAlerts({ latitude, longitude }: UseSafetyAlertsParams) {
  return useQuery({
    queryKey: ["safety-alerts", latitude, longitude],
    queryFn: () => getSafetyAlerts({ lat: latitude as number, lng: longitude as number }),
    enabled: latitude !== null && longitude !== null,
  });
}

// 안전 가이드는 위치와 무관한 고정 콘텐츠라 조건 없이 바로 불러옵니다.
export function useSafetyGuides() {
  return useQuery({
    queryKey: ["safety-guides"],
    queryFn: () => getSafetyGuides(),
    staleTime: 1000 * 60 * 60,
  });
}
