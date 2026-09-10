"use client";

import Image from "next/image";
import Link from "next/link";
import { useMemo } from "react";

import styles from "@/app/page.module.scss";
import { useLocation } from "@/hooks/use-location";

import type { CampingItem } from "@/api/campings";

type CampsiteRecommendationsProps = {
  campsites: CampingItem[];
};

const DEFAULT_IMAGE = "/images/campsite-placeholder.svg";

function distanceKm(
  lat: number | null,
  lng: number | null,
  targetLat: number | null,
  targetLng: number | null,
) {
  if (
    lat === null ||
    lng === null ||
    targetLat === null ||
    targetLng === null ||
    ![lat, lng, targetLat, targetLng].every(Number.isFinite) ||
    Math.abs(lat) > 90 ||
    Math.abs(targetLat) > 90 ||
    Math.abs(lng) > 180 ||
    Math.abs(targetLng) > 180 ||
    (targetLat === 0 && targetLng === 0)
  ) {
    return null;
  }

  const radians = (degrees: number) => (degrees * Math.PI) / 180;

  const a =
    Math.sin(radians(targetLat - lat) / 2) ** 2 +
    Math.cos(radians(lat)) *
      Math.cos(radians(targetLat)) *
      Math.sin(radians(targetLng - lng) / 2) ** 2;

  return 6371 * 2 * Math.asin(Math.sqrt(Math.min(1, Math.max(0, a))));
}

function getLabels(value: string | null) {
  return (value ?? "")
    .split(",")
    .map((label) => label.trim())
    .filter((label) => label && !/^\d+$/.test(label));
}

export default function CampsiteRecommendations({ campsites }: CampsiteRecommendationsProps) {
  const { latitude, longitude, status } = useLocation();

  const recommendations = useMemo(() => {
    return campsites
      .map((campsite) => ({
        campsite,
        distance: distanceKm(latitude, longitude, campsite.mapY, campsite.mapX),
      }))
      .sort((a, b) => {
        if (a.distance === null) return 1;
        if (b.distance === null) return -1;

        return a.distance - b.distance;
      })
      .slice(0, 3);
  }, [campsites, latitude, longitude]);

  return (
    <section
      className={`${styles.card} ${styles.recommendSection}`}
      aria-label="현재 위치 캠핑장 추천"
    >
      <div className={styles.cardHeader}>
        <div>
          <p className={styles.sectionLabel}>현재 위치 캠핑장 추천</p>
          <h2>별 보기 좋은 주변 캠핑장</h2>
        </div>

        <Link href="/campgrounds">더보기</Link>
      </div>

      <div className={styles.campsiteGrid}>
        {recommendations.map(({ campsite, distance }, index) => {
          const imageUrl = campsite.thumbnailUrl?.trim() || DEFAULT_IMAGE;
          const labels = [
            ...new Set([...getLabels(campsite.indutyList), ...getLabels(campsite.facilityDivNm)]),
          ];

          return (
            <Link
              key={campsite.id}
              href={{
                pathname: "/campgrounds",
                query: { id: campsite.id },
              }}
              className={styles.campsiteCard}
            >
              <div className={styles.campsiteImage}>
                <Image
                  src={imageUrl}
                  alt={`${campsite.name} 캠핑장`}
                  fill
                  unoptimized
                  sizes="(max-width: 820px) 100vw, 33vw"
                />

                <span>{index === 0 ? "BEST" : index === 1 ? "추천" : "신규"}</span>
              </div>

              <div className={styles.campsiteInfo}>
                <h3>{campsite.name}</h3>
                <p className={styles.campsiteDistance}>
                  {distance !== null
                    ? `현재 위치에서 직선 ${distance.toFixed(1)}km`
                    : status === "loading" || status === "idle"
                      ? "현재 위치 확인 중"
                      : "거리 정보 없음"}
                </p>
                {labels.length > 0 && (
                  <div className={styles.campsiteLabels}>
                    {labels.map((label) => (
                      <span key={label}>{label}</span>
                    ))}
                  </div>
                )}
              </div>
            </Link>
          );
        })}
      </div>
    </section>
  );
}
