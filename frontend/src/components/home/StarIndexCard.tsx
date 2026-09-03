"use client";

import { useEffect, useState } from "react";

import { getStarIndex, type StarIndexResponse } from "@/api/starIndex";
import styles from "@/app/page.module.scss";
import { useLocationStore } from "@/stores/use-location-store";

import type { CSSProperties } from "react";

export default function StarIndexCard() {
  const latitude = useLocationStore((state) => state.latitude);
  const longitude = useLocationStore((state) => state.longitude);

  const [starIndex, setStarIndex] = useState<StarIndexResponse | null>(null);

  useEffect(() => {
    if (latitude === null || longitude === null) return;

    const fetchStarIndex = async () => {
      try {
        const data = await getStarIndex(latitude, longitude);

        console.log("[star-index] 조회 성공", data);

        setStarIndex(data);
      } catch (error) {
        console.error("[star-index] 조회 실패", error);
      }
    };

    fetchStarIndex();
  }, [latitude, longitude]);

  const metrics = starIndex
    ? [
        {
          label: "날씨",
          value: starIndex.weather.score,
        },
        {
          label: "습도",
          value: starIndex.humidity.score,
        },
        {
          label: "대기질",
          value: starIndex.airQuality.score,
        },
        {
          label: "광공해",
          value: starIndex.lightPollution.score,
        },
        {
          label: "구름",
          value: starIndex.cloudCover.score,
        },
        {
          label: "달 밝기",
          value: starIndex.moonBrightness.score,
        },
      ]
    : [];

  return (
    <article className={`${styles.card} ${styles.starIndexCard}`}>
      <div className={styles.cardHeader}>
        <div>
          <p className={styles.sectionLabel}>실시간 별 보기 지수</p>
          <h2>현재 위치: 경기도 가평군</h2>
        </div>
        <span>실시간</span>
      </div>

      <div className={styles.indexBody}>
        <div className={styles.scoreGauge}>
          <div className={styles.gaugeArc}>
            <strong>{starIndex ? starIndex.totalScore : "-"}</strong>
            <span>점</span>
          </div>

          <p>{starIndex?.grade ?? "불러오는 중..."}</p>

          <small>{starIndex ? "별 보기 조건을 분석했어요." : "현재 위치를 확인하고 있어요."}</small>
        </div>

        <div className={styles.indexMetrics}>
          {metrics.map((metric) => (
            <div key={metric.label}>
              <span>{metric.label}</span>
              <strong>{metric.value}</strong>
              <i
                style={
                  {
                    "--value": `${metric.value}%`,
                  } as CSSProperties
                }
              />
            </div>
          ))}
        </div>
      </div>
    </article>
  );
}
