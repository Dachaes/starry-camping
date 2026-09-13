import { create } from "zustand";

type LocationStatus = "idle" | "loading" | "success" | "error" | "unsupported";

type LocationStore = {
  latitude: number | null;
  longitude: number | null;

  sido: string | null;
  sigungu: string | null;
  eupmyeondong: string | null;
  regionError: string | null;

  status: LocationStatus;
  error: string | null;

  requestLocation: () => void;
};

const getErrorMessage = (code: number, fallbackMessage: string) => {
  switch (code) {
    case 1:
      return "위치 권한이 거부되었습니다.";
    case 2:
      return "현재 위치를 확인할 수 없습니다.";
    case 3:
      return "위치 정보 요청 시간이 초과되었습니다.";
    default:
      return fallbackMessage;
  }
};

export const useLocationStore = create<LocationStore>((set) => ({
  latitude: null,
  longitude: null,

  sido: null,
  sigungu: null,
  eupmyeondong: null,
  regionError: null,

  status: "idle",
  error: null,

  requestLocation: () => {
    if (typeof window === "undefined") {
      set({ status: "idle", error: null });
      return;
    }

    if (!("geolocation" in navigator)) {
      set({
        status: "unsupported",
        error: "이 브라우저는 위치 정보를 지원하지 않습니다.",
      });
      return;
    }

    set({
      status: "loading",
      error: null,
      regionError: null,
      sido: null,
      sigungu: null,
      eupmyeondong: null,
    });

    // console.log("[location] 위치 요청 시작");

    navigator.geolocation.getCurrentPosition(
      async (position) => {
        const latitude = position.coords.latitude;
        const longitude = position.coords.longitude;

        const nextLocation = {
          latitude,
          longitude,
          status: "success" as const,
          error: null,
        };

        set(nextLocation);

        // console.log("[location] 위치 요청 성공", nextLocation);

        try {
          const response = await fetch(
            `/api/locations?latitude=${latitude}&longitude=${longitude}`,
          );

          if (!response.ok) {
            const body = await response.json().catch(() => null);
            throw new Error(
              typeof body?.message === "string"
                ? body.message
                : `지역 정보를 가져오지 못했습니다. (HTTP ${response.status})`,
            );
          }

          const region = await response.json();

          set({
            sido: region.sido,
            sigungu: region.sigungu,
            eupmyeondong: region.eupmyeondong,
            regionError: null,
          });

          // console.log("[location] 지역 정보 조회 성공", region);
        } catch (error) {
          set({
            regionError:
              error instanceof Error ? error.message : "지역 정보를 가져오지 못했습니다.",
            sido: null,
            sigungu: null,
            eupmyeondong: null,
          });
        }
      },

      (error) => {
        const nextError = {
          status: "error" as const,
          error: getErrorMessage(error.code, error.message),
        };

        set(nextError);

        // console.error("[location] 위치 요청 실패", nextError);
      },

      {
        enableHighAccuracy: true,
        timeout: 10000,
        maximumAge: 60 * 1000,
      },
    );
  },
}));
