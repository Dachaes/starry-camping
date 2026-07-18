"use client";

import { useLocationStore } from "@/stores/use-location-store";

export function useLocation() {
  const latitude = useLocationStore((state) => state.latitude);
  const longitude = useLocationStore((state) => state.longitude);
  const status = useLocationStore((state) => state.status);
  const error = useLocationStore((state) => state.error);
  const requestLocation = useLocationStore((state) => state.requestLocation);

  return {
    latitude,
    longitude,
    status,
    error,
    requestLocation,
  };
}
