"use client";

import dynamic from "next/dynamic";

import Spinner from "@/components/common/Spinner";

import styles from "./SafetyMap.module.scss";

// leaflet은 window가 필요해 서버 렌더링을 꺼야 합니다.
// Next 16에서는 ssr:false를 서버 컴포넌트에서 쓸 수 없어,
// 클라이언트 컴포넌트인 이 파일 안에서 불러옵니다.
const SafetyMapView = dynamic(() => import("./SafetyMapView"), {
  ssr: false,
  loading: () => (
    <div className={styles.mapFallback}>
      <Spinner label="지도를 불러오는 중" />
    </div>
  ),
});

const LEGEND = [
  { label: "응급실", color: "#ef4444" },
  { label: "병원", color: "#dbba86" },
  { label: "약국", color: "#3ee7a9" },
];

export default function SafetyMap() {
  return (
    <section className={styles.section} aria-label="주변 안전 시설 지도">
      <div className={styles.header}>
        <h2 className={styles.title}>주변 안전 시설 지도</h2>

        <ul className={styles.legend}>
          {LEGEND.map((item) => (
            <li key={item.label} className={styles.legendItem}>
              <span className={styles.legendDot} style={{ background: item.color }} />
              {item.label}
            </li>
          ))}
        </ul>
      </div>

      <div className={styles.mapWrap}>
        <SafetyMapView />
      </div>

      <p className={styles.hint}>왼쪽 목록에서 고른 종류만 지도에 표시됩니다.</p>
    </section>
  );
}
