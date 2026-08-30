import { apiRequest } from "@/api/client";

type ApiResponse<T> = {
  success: boolean;
  data: T;
  message: string | null;
};

export type ConstellationItem = {
  code: string;
  koreanName: string;
  englishName: string;
  bestSeason: string | null;
  bestMonths: number[];
  featured: boolean;
};

export async function getConstellations() {
  const result = await apiRequest<ApiResponse<ConstellationItem[]>>(
    "/api/astronomy/constellations",
  );

  return result.data;
}
