import { create } from "zustand";

import type { MedicalType } from "@/api/safety";

type SafetyFilterStore = {
  activeType: MedicalType;
  setActiveType: (type: MedicalType) => void;
};

// 안전 페이지의 목록과 지도가 같은 탭 선택을 공유하기 위한 store입니다.
// 두 컴포넌트가 형제라 props로 넘길 수 없어서 store로 공유합니다.
export const useSafetyFilterStore = create<SafetyFilterStore>((set) => ({
  activeType: "ALL",
  setActiveType: (type) => set({ activeType: type }),
}));
