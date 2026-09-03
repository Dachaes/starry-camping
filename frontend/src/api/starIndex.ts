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

export async function getStarIndex(
  latitude: number,
  longitude: number,
): Promise<StarIndexResponse> {
  const response = await fetch(
    `http://54.87.20.77:8080/api/v1/star-index?lat=${latitude}&lng=${longitude}`,
  );

  if (!response.ok) {
    throw new Error("별보기 지수를 불러오지 못했습니다.");
  }

  return response.json();
}
