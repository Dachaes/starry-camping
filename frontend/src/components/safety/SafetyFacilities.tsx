"use client";

import { useState } from "react";

import Spinner from "@/components/common/Spinner";
import { useLocation } from "@/hooks/use-location";
import { useMedicalNearby } from "@/hooks/use-safety";
import { useSafetyFilterStore } from "@/stores/use-safety-filter-store";

import styles from "./SafetyFacilities.module.scss";

import type { MedicalFacility, MedicalType } from "@/api/safety";

const TABS: { type: MedicalType; label: string }[] = [
  { type: "ALL", label: "전체" },
  { type: "EMERGENCY", label: "응급실" },
  { type: "HOSPITAL", label: "병원" },
  { type: "PHARMACY", label: "약국" },
];

const TYPE_LABEL: Record<MedicalFacility["type"], string> = {
  EMERGENCY: "응급실",
  HOSPITAL: "병원",
  PHARMACY: "약국",
};

// 목록을 처음에 몇 개까지만 보여줄지
const COLLAPSED_COUNT = 5;

function TypeIcon({ type }: { type: MedicalFacility["type"] }) {
  if (type === "EMERGENCY") {
    return (
      <svg aria-hidden="true" viewBox="0 0 24 24" fill="currentColor">
        <path d="M10 3h4v7h7v4h-7v7h-4v-7H3v-4h7z" />
      </svg>
    );
  }

  if (type === "HOSPITAL") {
    return (
      <svg aria-hidden="true" viewBox="0 0 24 24" fill="currentColor">
        <path d="M4 21V8l8-5 8 5v13h-6v-5h-4v5zm7-9h2v-2h2V8h-2V6h-2v2H9v2h2z" />
      </svg>
    );
  }

  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" fill="currentColor">
      <path d="M6 3h12v3H6zm-1 5h14l-1.4 12.1a2 2 0 0 1-2 1.9H8.4a2 2 0 0 1-2-1.9zm6 3v2H9v2h2v2h2v-2h2v-2h-2v-2z" />
    </svg>
  );
}

function formatDistance(distanceKm: number | null) {
  if (distanceKm === null || Number.isNaN(distanceKm)) {
    return null;
  }

  return `${distanceKm.toFixed(1)}km`;
}

// 카카오맵 길찾기 링크 (별도 API 키가 필요 없는 공개 링크입니다)
function buildDirectionsUrl(facility: MedicalFacility) {
  if (facility.lat === null || facility.lng === null) {
    return null;
  }

  return `https://map.kakao.com/link/to/${encodeURIComponent(facility.name)},${facility.lat},${facility.lng}`;
}

export default function SafetyFacilities() {
  const activeType = useSafetyFilterStore((state) => state.activeType);
  const setActiveType = useSafetyFilterStore((state) => state.setActiveType);
  const [expanded, setExpanded] = useState(false);

  const { latitude, longitude, status: locationStatus, error: locationError } = useLocation();
  const { data, isPending, isError, error } = useMedicalNearby({
    latitude,
    longitude,
    type: activeType,
  });

  const facilities = data ?? [];
  const visibleFacilities = expanded ? facilities : facilities.slice(0, COLLAPSED_COUNT);
  const hasMore = facilities.length > COLLAPSED_COUNT;
  const isWaitingForLocation = latitude === null || longitude === null;

  const renderBody = () => {
    if (locationStatus === "error" || locationStatus === "unsupported") {
      return (
        <p className={styles.message}>
          {locationError ?? "위치를 확인할 수 없어 주변 시설을 불러오지 못했습니다."}
        </p>
      );
    }

    if (isWaitingForLocation) {
      return (
        <div className={styles.message}>
          <Spinner label="현재 위치를 확인하고 있어요" />
        </div>
      );
    }

    if (isPending) {
      return (
        <div className={styles.message}>
          <Spinner label="주변 의료 시설을 찾고 있어요" />
        </div>
      );
    }

    if (isError) {
      return (
        <p className={styles.message}>
          {error instanceof Error ? error.message : "주변 의료 시설을 불러오지 못했습니다."}
        </p>
      );
    }

    if (facilities.length === 0) {
      return <p className={styles.message}>주변에서 찾은 의료 시설이 없습니다.</p>;
    }

    return (
      <>
        <ul className={styles.list}>
          {visibleFacilities.map((facility) => {
            const distance = formatDistance(facility.distanceKm);
            const directionsUrl = buildDirectionsUrl(facility);

            return (
              <li key={`${facility.name}-${facility.lat}-${facility.lng}`} className={styles.item}>
                <span
                  className={`${styles.icon} ${styles[facility.type.toLowerCase()]}`}
                  aria-hidden="true"
                >
                  <TypeIcon type={facility.type} />
                </span>

                <div className={styles.info}>
                  <p className={styles.name}>
                    <span className={`${styles.badge} ${styles[facility.type.toLowerCase()]}`}>
                      {TYPE_LABEL[facility.type]}
                    </span>
                    {facility.name}
                  </p>

                  <p className={styles.meta}>
                    {facility.tel ? <span>{facility.tel}</span> : null}
                    {distance ? <span>{distance}</span> : null}
                  </p>

                  {facility.addr ? <p className={styles.addr}>{facility.addr}</p> : null}
                </div>

                {directionsUrl ? (
                  <a
                    className={styles.directions}
                    href={directionsUrl}
                    target="_blank"
                    rel="noreferrer"
                  >
                    길찾기
                  </a>
                ) : null}
              </li>
            );
          })}
        </ul>

        {hasMore ? (
          <button
            className={styles.moreButton}
            type="button"
            onClick={() => setExpanded((previous) => !previous)}
          >
            {expanded ? "접기" : `더 많은 의료 시설 보기 (${facilities.length - COLLAPSED_COUNT})`}
          </button>
        ) : null}
      </>
    );
  };

  return (
    <section className={styles.section} aria-label="주변 의료 시설">
      <h2 className={styles.title}>주변 의료 시설</h2>

      <div className={styles.tabs} role="tablist" aria-label="의료 시설 종류">
        {TABS.map((tab) => (
          <button
            key={tab.type}
            className={`${styles.tab} ${activeType === tab.type ? styles.activeTab : ""}`}
            type="button"
            role="tab"
            aria-selected={activeType === tab.type}
            onClick={() => {
              setActiveType(tab.type);
              setExpanded(false);
            }}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {renderBody()}
    </section>
  );
}
