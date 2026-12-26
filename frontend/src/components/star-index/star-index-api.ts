import { buildApiUrl } from "@/api/client";

export type Location = { name: string; lat: number; lng: number };
export const DEFAULT_LOCATION: Location = {
  name: "경기도 가평군 · 대표 위치",
  lat: 37.8315,
  lng: 127.5095,
};
export type Factor = { score: number; weight: number; detail: string };
export type StarIndex = {
  totalScore: number;
  grade: string;
  weather: Factor | null;
  humidity: Factor | null;
  airQuality: Factor | null;
  lightPollution: Factor | null;
  cloudCover: Factor | null;
  moonBrightness: Factor | null;
};
export type RankedSite = StarIndex & {
  rank: number;
  campingId: number;
  contentId: string;
  name: string;
  doNm: string;
  sigunguNm: string;
  lat: number | null;
  lng: number | null;
  thumbnailUrl: string | null;
};
export type CurrentWeather = {
  temperature: number | null;
  weatherDescription: string | null;
  weatherCode: number | null;
  humidity: number | null;
  pm10: number | null;
  pm25: number | null;
  pm10Grade: string | null;
  pm25Grade: string | null;
};
export type HourlyWeather = {
  dateTime: string;
  weatherCode: number | null;
  weatherDescription: string | null;
  temperature: number | null;
  humidity: number | null;
  precipProbability: number | null;
  windSpeed: number | null;
};
export type WeatherFactor = {
  date: string;
  time: string;
  skyDescription: string | null;
  precipProbability: number | null;
};
export type Moon = {
  today: {
    illumination: number | null;
    moonAge: number | null;
    phaseName: string | null;
    phaseEmoji: string | null;
  } | null;
};
export type LightPollution = {
  bortle: number | null;
  bortleDescription: string | null;
  mpsas: number | null;
};
export type Campsite = {
  id: number;
  name: string;
  doNm: string;
  sigunguNm: string;
  mapX: number | null;
  mapY: number | null;
};

export async function getApi<T>(path: string, signal?: AbortSignal): Promise<T> {
  const response = await fetch(buildApiUrl(`/api/v1/${path}`), {
    signal: signal
      ? AbortSignal.any([signal, AbortSignal.timeout(60000)])
      : AbortSignal.timeout(60000),
  });
  if (!response.ok) throw new Error(`데이터를 불러오지 못했습니다 (${response.status}).`);
  const body = await response.json();
  if (body && typeof body === "object" && "success" in body) {
    if (!body.success || body.data == null) throw new Error("제공되는 데이터가 없습니다.");
    return body.data as T;
  }
  if (body == null) throw new Error("제공되는 데이터가 없습니다.");
  return body as T;
}

export const coordinates = (location: Location) =>
  new URLSearchParams({ lat: String(location.lat), lng: String(location.lng) }).toString();
export const validCoordinates = (lat: number | null, lng: number | null): boolean =>
  lat != null &&
  lng != null &&
  Number.isFinite(lat) &&
  Number.isFinite(lng) &&
  Math.abs(lat) <= 90 &&
  Math.abs(lng) <= 180;
export const displayValue = (value: number | null | undefined, suffix = "") =>
  value != null && Number.isFinite(value) ? `${Math.round(value * 10) / 10}${suffix}` : "—";
export const scoreColor = (score: number | undefined) =>
  score == null
    ? "#9baac4"
    : score >= 80
      ? "#39dbb4"
      : score >= 65
        ? "#69b8ff"
        : score >= 50
          ? "#edcf72"
          : score >= 35
            ? "#efa16e"
            : "#f38198";
export const kstDate = (time: number) =>
  new Intl.DateTimeFormat("sv-SE", {
    timeZone: "Asia/Seoul",
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).format(time);
export const forecastTime = (value: string) =>
  Date.parse(/[zZ]|[+-]\d\d:\d\d$/.test(value) ? value : `${value}+09:00`);
export const weatherIcon = (code: number | null | undefined, night = true) =>
  code == null ? "✧" : code >= 10 ? "☂" : code === 1 ? (night ? "☾" : "☀") : "☁";

export function forecastWindow(hours: HourlyWeather[], now: number, expanded: boolean) {
  const upcoming = hours
    .filter((hour) => forecastTime(hour.dateTime) >= now)
    .sort((a, b) => forecastTime(a.dateTime) - forecastTime(b.dateTime));
  if (expanded) return upcoming;

  const midnight = Date.parse(`${kstDate(now)}T00:00:00+09:00`);
  const at = (hour: number) => midnight + hour * 3600000;
  const between = (start: number, end: number) =>
    upcoming.filter((hour) => {
      const time = forecastTime(hour.dateTime);
      return time >= start && time < end;
    });

  // 새벽에는 06시 전까지 남은 예보를, 남은 예보가 없으면(05시대) 오늘 저녁 예보를 보여준다.
  const dawn = between(now, at(6));
  return dawn.length ? dawn : between(at(18), at(30));
}
