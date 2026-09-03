"use client";

import { useQuery } from "@tanstack/react-query";

import { getMedicalNearby, type MedicalType } from "@/api/safety";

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
