import { apiRequest } from "@/api/client";

export type StarIndexItem = {
  score: number;
  weight: number;
  detail: string;
};

export type StarIndexResponse = {
  totalScore: number;
  grade: string;
  weather: StarIndexItem;
  humidity: StarIndexItem;
  airQuality: StarIndexItem;
  lightPollution: StarIndexItem;
  cloudCover: StarIndexItem;
  moonBrightness: StarIndexItem;
};

export async function getStarIndex(latitude: number, longitude: number) {
  const result = await apiRequest<StarIndexResponse>("/api/v1/star-index", undefined, {
    lat: latitude,
    lng: longitude,
  });

  return result;
}
