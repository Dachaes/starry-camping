"use client";

import { useQuery } from "@tanstack/react-query";

import { getCurrentWeather, getLightPollution, getMoonToday } from "@/api/sky";

type Coordinates = {
  latitude: number | null;
  longitude: number | null;
};

const common = {
  staleTime: 1000 * 60 * 10,
  retry: 1,
};

export function useCurrentWeather({ latitude, longitude }: Coordinates) {
  return useQuery({
    queryKey: ["weather-current", latitude, longitude],
    queryFn: ({ signal }) => getCurrentWeather(latitude as number, longitude as number, signal),
    enabled: latitude !== null && longitude !== null,
    ...common,
  });
}

export function useMoonToday({ latitude, longitude }: Coordinates) {
  return useQuery({
    queryKey: ["moon-today", latitude, longitude],
    queryFn: ({ signal }) => getMoonToday(latitude as number, longitude as number, signal),
    enabled: latitude !== null && longitude !== null,
    ...common,
  });
}

export function useLightPollution({ latitude, longitude }: Coordinates) {
  return useQuery({
    queryKey: ["light-pollution", latitude, longitude],
    queryFn: ({ signal }) => getLightPollution(latitude as number, longitude as number, signal),
    enabled: latitude !== null && longitude !== null,
    ...common,
  });
}
