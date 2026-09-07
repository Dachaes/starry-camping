import StarIndexDashboard from "@/components/star-index/StarIndexDashboard";

import type { Metadata } from "next";

export const metadata: Metadata = {
  title: "별 보기 지수 | 별 헤는 캠핑",
  description: "오늘 밤 관측 조건과 별 보기 좋은 캠핑장을 확인하세요.",
};

export default function StarIndexPage() {
  return <StarIndexDashboard />;
}
