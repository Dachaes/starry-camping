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

export type ConstellationDetail = ConstellationItem & {
  latinName: string;
  descriptionKo: string | null;
  observationTipKo: string | null;
  audioUrl: string | null;
  labelRaDeg: number | null;
  labelDecDeg: number | null;
};

export type ConstellationLinePoint = {
  pointNo: number;
  hipId: number | null;
  raDeg: number;
  decDeg: number;
};

export type ConstellationLineGroup = {
  lineNo: number;
  points: ConstellationLinePoint[];
};

export type ConstellationLineItem = {
  constellationCode: string;
  lines: ConstellationLineGroup[];
};

export async function getConstellations() {
  const result = await apiRequest<ApiResponse<ConstellationItem[]>>(
    "/api/astronomy/constellations",
  );

  return result.data;
}

export async function getConstellationDetail(code: string) {
  const result = await apiRequest<ApiResponse<ConstellationDetail>>(
    `/api/astronomy/constellations/${code}`,
  );

  return result.data;
}

export async function getConstellationLines() {
  const result = await apiRequest<ApiResponse<ConstellationLineItem[]>>(
    "/api/astronomy/constellation-lines",
  );

  return result.data;
}
