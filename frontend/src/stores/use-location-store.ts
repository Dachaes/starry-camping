import { create } from "zustand";

type LocationStatus = "idle" | "loading" | "success" | "error" | "unsupported";

type LocationStore = {
  latitude: number | null;
  longitude: number | null;
  status: LocationStatus;
  error: string | null;
  requestLocation: () => void;
};

// 브라우저 위치 권한 오류 코드를 사람이 읽기 쉬운 문구로 바꿔줍니다.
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

// Zustand store: 앱 전역에서 현재 위치 상태를 공유합니다.
export const useLocationStore = create<LocationStore>((set) => ({
  latitude: null,
  longitude: null,
  status: "idle",
  error: null,

  // 위치를 다시 요청하는 함수입니다.
  // 호출하면 브라우저의 Geolocation API로 현재 위치를 가져옵니다.
  requestLocation: () => {
    if (typeof window === "undefined") {
      // 서버 환경에서는 실행되지 않도록 방어합니다.
      set({ status: "idle", error: null });
      return;
    }

    if (!("geolocation" in navigator)) {
      // 브라우저가 위치 API를 지원하지 않는 경우입니다.
      set({
        status: "unsupported",
        error: "이 브라우저는 위치 정보를 지원하지 않습니다.",
      });
      return;
    }

    // 요청이 시작되었음을 먼저 기록합니다.
    set({ status: "loading", error: null });
    console.log("[location] 위치 요청 시작");

    navigator.geolocation.getCurrentPosition(
      // 성공 시: 위도/경도 값을 저장하고 콘솔에 출력합니다.
      (position) => {
        const nextLocation = {
          latitude: position.coords.latitude,
          longitude: position.coords.longitude,
          status: "success" as const,
          error: null,
        };

        set(nextLocation);
        console.log("[location] 위치 요청 성공", nextLocation);
      },
      // 실패 시: 에러 상태를 저장하고 콘솔에 출력합니다.
      (error) => {
        const nextError = {
          status: "error" as const,
          error: getErrorMessage(error.code, error.message),
        };

        set(nextError);
        console.error("[location] 위치 요청 실패", nextError);
      },
      {
        enableHighAccuracy: true,
        timeout: 10000,
        maximumAge: 60 * 1000,
      },
    );
  },
}));
