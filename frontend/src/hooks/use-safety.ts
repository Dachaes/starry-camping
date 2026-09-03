"use client";

import { useQuery } from "@tanstack/react-query";

import { getMedicalNearby, getSafetyAlerts, type MedicalType } from "@/api/safety";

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
