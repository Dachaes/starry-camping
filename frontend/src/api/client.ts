// const DEFAULT_API_BASE_URL = "http://rheonik-dev.r-e.kr:8080";
// const DEFAULT_API_BASE_URL = "http://54.146.211.111:8080";
const DEFAULT_API_BASE_URL = "http://100.48.83.102:8080";

type ApiParamValue =
  string | number | boolean | readonly (string | number | boolean)[] | undefined | null;

export function getApiBaseUrl() {
  return process.env.NEXT_PUBLIC_API_BASE_URL?.trim() || DEFAULT_API_BASE_URL;
}

export function buildApiUrl(path: string, params?: Record<string, ApiParamValue>) {
  const url = new URL(path, getApiBaseUrl());

  if (params) {
    Object.entries(params).forEach(([key, value]) => {
      if (value === undefined || value === null) {
        return;
      }

      if (Array.isArray(value)) {
        value.forEach((item) => url.searchParams.append(key, String(item)));
        return;
      }

      url.searchParams.set(key, String(value));
    });
  }

  return url.toString();
}

export async function apiRequest<T>(
  path: string,
  init?: RequestInit,
  params?: Record<string, ApiParamValue>,
) {
  const response = await fetch(buildApiUrl(path, params), {
    headers: {
      Accept: "application/json",
      ...(init?.headers || {}),
    },
    ...init,
  });

  if (!response.ok) {
    throw new Error(`[API] ${response.status} ${response.statusText}`);
  }

  return (await response.json()) as T;
}
