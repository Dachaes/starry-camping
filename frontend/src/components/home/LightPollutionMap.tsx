"use client";

import dynamic from "next/dynamic";

const InteractiveLightPollutionMap = dynamic(() => import("./InteractiveLightPollutionMap"), {
  ssr: false,
  loading: () => <div aria-label="광공해 지도 로딩 중" />,
});

export default function LightPollutionMap() {
  return <InteractiveLightPollutionMap />;
}
