"use client";

import { useQuery } from "@tanstack/react-query";
import Image from "next/image";
import Link from "next/link";
import { useMemo } from "react";

import { getNearbyCampings } from "@/api/campings";
import styles from "@/app/home/page.module.scss";
import campsiteStyles from "@/components/map/Campsite.module.scss";
import { useLocation } from "@/hooks/use-location";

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

export default function CampsiteRecommendations() {
  const { latitude, longitude, status } = useLocation();
  const hasLocation = latitude !== null && longitude !== null;
  const {
    data: campsites = [],
    isPending,
    isError,
  } = useQuery({
    queryKey: ["home-nearby-campings", latitude, longitude, 10],
    enabled: hasLocation,
    queryFn: ({ signal }) => {
      if (latitude === null || longitude === null) throw new Error("현재 위치가 필요합니다.");

      return getNearbyCampings(latitude, longitude, signal, 10);
    },
  });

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
      .slice(0, 10);
  }, [campsites, latitude, longitude]);

  return (
    <section
      className={`${styles.card} ${styles.recommendSection}`}
      aria-label="현재 위치 캠핑장 추천"
    >
      <div className={styles.recommendationContent}>
        <div className={campsiteStyles.sectionHeader}>
          <b className={campsiteStyles.sectionTitle}>현재 위치 캠핑장 추천</b>
          <span className={campsiteStyles.resultCount}>결과 {recommendations.length}개</span>
        </div>
        <p>현재 위치 반경 30km 안의 가까운 캠핑장 최대 10개</p>

        {isPending || !hasLocation ? (
          <p>현재 위치를 확인하는 중입니다.</p>
        ) : isError ? (
          <p role="alert">주변 캠핑장을 불러오지 못했습니다.</p>
        ) : (
          <ul className={campsiteStyles.list}>
            {recommendations.map(({ campsite, distance }) => {
              const imageUrl =
                campsite.mainImageUrl?.trim() || campsite.thumbnailUrl?.trim() || DEFAULT_IMAGE;
              const labels = [
                ...new Set([
                  ...getLabels(campsite.indutyList),
                  ...getLabels(campsite.facilityDivNm),
                ]),
              ];

              return (
                <li key={campsite.id} className={campsiteStyles.card}>
                  <Link
                    href={{
                      pathname: "/campgrounds",
                      query: { id: campsite.id },
                    }}
                    className={campsiteStyles.cardLink}
                    aria-label={`${campsite.name} 캠핑장 보기`}
                  >
                    <div className={campsiteStyles.thumbnail}>
                      <Image
                        src={imageUrl}
                        alt={`${campsite.name} 캠핑장`}
                        fill
                        unoptimized
                        sizes="(max-width: 820px) 100vw, 173px"
                      />
                    </div>

                    <div className={campsiteStyles.cardInfo}>
                      <h3 className={campsiteStyles.cardName}>{campsite.name}</h3>
                      <p className={campsiteStyles.distance}>
                        {distance !== null
                          ? `현재 위치에서 직선 ${distance.toFixed(1)}km`
                          : status === "loading" || status === "idle"
                            ? "현재 위치 확인 중"
                            : "거리 정보 없음"}
                      </p>
                      <div className={campsiteStyles.labels}>
                        {labels.map((label) => (
                          <span key={label} className={campsiteStyles.label}>
                            {label}
                          </span>
                        ))}
                      </div>
                    </div>
                  </Link>
                </li>
              );
            })}
          </ul>
        )}
      </div>
    </section>
  );
}
