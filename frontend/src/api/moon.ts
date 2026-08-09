import { apiRequest } from "@/api/client";

export type MoonPhaseItem = {
  date: string;
  phase: string;
  riseTime: string | null;
  setTime: string | null;
};

export type GetMoonParams = {
  lat?: number;
  lng?: number;
  start?: string;
  end?: string;
};

function formatDate(date: Date) {
  const year = date.getFullYear();
  const month = `${date.getMonth() + 1}`.padStart(2, "0");
  const day = `${date.getDate()}`.padStart(2, "0");

  return `${year}-${month}-${day}`;
}

function getDefaultDateRange() {
  const start = new Date();
  const end = new Date();
  end.setDate(start.getDate() + 6);

  return {
    start: formatDate(start),
    end: formatDate(end),
  };
}

export async function getMoonInfo(params: GetMoonParams = {}) {
  const defaultRange = getDefaultDateRange();

  const queryParams = {
    lat: params.lat,
    lng: params.lng,
    // start: params.start ?? defaultRange.start,
    end: params.end ?? defaultRange.end,
  };

  const result = await apiRequest<MoonPhaseItem[] | { items?: MoonPhaseItem[] }>(
    "/api/v1/moon",
    undefined,
    queryParams,
  );

  // console.log("moon.ts getMoonInfo result:", result);

  return result;
}
