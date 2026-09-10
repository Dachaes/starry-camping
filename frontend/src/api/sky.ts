import { apiRequest } from "@/api/client";

/**
 * 캠핑장 상세의 하늘 카드 3개(날씨·달·빛공해)가 쓰는 값.
 *
 * star-index 서비스가 내부적으로 이미 같은 자료를 조회하지만 점수 계산에만 쓰고
 * detail 문자열("Bortle 5", "1% (삭(신월))")로만 내보내서, 원본 수치는 따로 받아온다.
 * 나중에 star-index 응답에 원본이 추가되면 이 파일은 걷어내면 됨
 */

type ApiEnvelope<T> = {
  success: boolean;
  data: T | null;
  message: string | null;
};

/**
 * 엔드포인트마다 공통 래퍼 사용 여부가 다르다.
 * weather/current·light-pollution은 {success, data}로 감싸고 moon은 본문을 그대로 준다
 */
function unwrap<T>(body: T | ApiEnvelope<T>): T | null {
  if (body && typeof body === "object" && "success" in body) {
    return (body as ApiEnvelope<T>).data;
  }

  return (body as T) ?? null;
}

export type CurrentWeather = {
  temperature: number | null;
  feelsLike: number | null;
  weatherCode: number | null;
  weatherDescription: string | null;
  humidity: number | null;
  precipitation: number | null;
  windSpeed: number | null;
  windDirection: string | null;
  pm10: number | null;
  pm25: number | null;
  pm10Grade: string | null;
  pm25Grade: string | null;
};

export type MoonToday = {
  date: string | null;
  moonAge: number | null;
  illumination: number | null;
  phaseCode: string | null;
  phaseName: string | null;
  phaseEmoji: string | null;
  moonrise: string | null;
  moonset: string | null;
  /** 천문박명. 이 시각 이후 하늘이 완전히 어두워진다 */
  astronomicalTwilightEvening: string | null;
  astronomicalTwilightMorning: string | null;
  sunset: string | null;
};

export type LightPollution = {
  bortle: number | null;
  bortleDescription: string | null;
  mpsas: number | null;
};

export async function getCurrentWeather(lat: number, lng: number, signal?: AbortSignal) {
  const body = await apiRequest<CurrentWeather | ApiEnvelope<CurrentWeather>>(
    "/api/v1/weather/current",
    { signal },
    { lat, lng },
  );

  return unwrap(body);
}

export async function getMoonToday(lat: number, lng: number, signal?: AbortSignal) {
  type MoonBody = { today: MoonToday | null };

  const body = await apiRequest<MoonBody | ApiEnvelope<MoonBody>>(
    "/api/v1/moon",
    { signal },
    { lat, lng },
  );

  return unwrap(body)?.today ?? null;
}

export async function getLightPollution(lat: number, lng: number, signal?: AbortSignal) {
  const body = await apiRequest<LightPollution | ApiEnvelope<LightPollution>>(
    "/api/v1/light-pollution",
    { signal },
    { lat, lng },
  );

  return unwrap(body);
}
