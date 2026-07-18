import { create } from "zustand";

type LocationStatus = "idle" | "loading" | "success" | "error" | "unsupported";

type LocationStore = {
  latitude: number | null;
  longitude: number | null;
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

    set({ status: "loading", error: null });

    navigator.geolocation.getCurrentPosition(
      (position) => {
        set({
          latitude: position.coords.latitude,
          longitude: position.coords.longitude,
          status: "success",
          error: null,
        });
      },
      (error) => {
        set({
          status: "error",
          error: getErrorMessage(error.code, error.message),
        });
      },
      {
        enableHighAccuracy: true,
        timeout: 10000,
        maximumAge: 60 * 1000,
      },
    );
  },
}));
