"use client";

import { useQuery } from "@tanstack/react-query";
import Image from "next/image";
import { useMemo, useState } from "react";

import { getNearbyTourism, TOURISM_RADIUS_M, TOURISM_ROWS } from "@/api/tourism";
import { getNearbyWellness, WELLNESS_RADIUS_M, WELLNESS_ROWS, WELLNESS_TYPE } from "@/api/wellness";
import Spinner from "@/components/common/Spinner";

import styles from "./TouristSpot.module.scss";

import type { TourismItem } from "@/api/tourism";
import type { WellnessItem } from "@/api/wellness";

/** 웰니스로도 등록된 곳은 관광 타입 배지 옆에 웰니스 배지를 하나 더 단다 */
type SpotItem = TourismItem & { wellness: boolean };

/**
 * 목록은 관광정보가 그대로 만들고, 웰니스는 겹치는 항목에 표시만 더한다.
 * 웰니스에만 있는 곳을 끼워 넣지 않으므로 목록의 거리순·개수는 웰니스와 무관하게 유지된다.
 *
 * 웰니스 응답의 contentId가 비어서 오는 경우가 있어 이름으로도 맞춰본다.
 * 양쪽 다 관광공사 콘텐츠 DB를 쓰기 때문에 같은 장소면 title이 같게 내려온다.
 * 표기가 흔들릴 때를 대비해 공백만 지우고 비교한다
 */
function mergeSpots(tourism: TourismItem[], wellness: WellnessItem[]): SpotItem[] {
  if (wellness.length === 0) return tourism.map((spot) => ({ ...spot, wellness: false }));

  const nameKey = (value: string | null) => value?.replace(/\s/g, "") || null;
  const keys = new Set(
    wellness.flatMap((item) => [item.contentId, nameKey(item.title)].filter(Boolean)),
  );

  return tourism.map((spot) => ({
    ...spot,
    wellness: keys.has(spot.contentId) || keys.has(nameKey(spot.title)),
  }));
}

function TouristCard({ item, distanceLabel }: { item: SpotItem; distanceLabel: string }) {
  const fallback = "/images/campsite-placeholder.svg";
  const [failedImage, setFailedImage] = useState<string | null>(null);
  const url = item.firstImage2?.trim() || item.firstImage?.trim() || fallback;
  const source = /^(https?:\/\/|\/images\/)/.test(url) ? url : fallback;
  return (
    <li className={styles.card}>
      <div className={styles.thumbnail}>
        <Image
          src={failedImage === source ? fallback : source}
          alt={item.title}
          fill
          unoptimized
          sizes="174px"
          onError={() => setFailedImage(source)}
        />
        {(item.typeName || item.wellness) && (
          <div className={styles.badges}>
            {item.typeName && (
              <span className={styles.badge} data-type={item.contentTypeId ?? undefined}>
                {item.typeName}
              </span>
            )}
            {item.wellness && (
              <span className={styles.badge} data-type={WELLNESS_TYPE}>
                웰니스
              </span>
            )}
          </div>
        )}
      </div>
      <div className={styles.info}>
        <h3 title={item.title}>{item.title}</h3>
        {item.distanceM !== null && Number.isFinite(item.distanceM) && (
          <p>
            {distanceLabel} {(item.distanceM / 1000).toFixed(1)}km
          </p>
        )}
        {item.addr1 && <p title={item.addr1}>{item.addr1}</p>}
      </div>
    </li>
  );
}

type TouristSpotProps = {
  latitude: number | null;
  longitude: number | null;
  waiting: boolean;
  unavailableMessage: string;
  distanceLabel: string;
};

export default function TouristSpot({
  latitude,
  longitude,
  waiting,
  unavailableMessage,
  distanceLabel,
}: TouristSpotProps) {
  const hasCoordinates =
    latitude !== null &&
    longitude !== null &&
    Number.isFinite(latitude) &&
    Number.isFinite(longitude) &&
    Math.abs(latitude) <= 90 &&
    Math.abs(longitude) <= 180 &&
    !(latitude === 0 && longitude === 0);
  const { data, isPending, isFetching, isError, refetch } = useQuery({
    queryKey: ["tourism-nearby", latitude, longitude, TOURISM_RADIUS_M, TOURISM_ROWS],
    enabled: hasCoordinates && !waiting,
    queryFn: ({ signal }) => {
      if (latitude === null || longitude === null) throw new Error("조회할 좌표가 없습니다.");
      return getNearbyTourism(latitude, longitude, signal);
    },
  });
  // 웰니스는 0건인 지역이 많고 실패해도 관광지 목록은 그대로 보여준다.
  // 재시도를 1회로 줄여 장애 시 스피너가 오래 걸리지 않게 한다
  const wellness = useQuery({
    queryKey: ["wellness-nearby", latitude, longitude, WELLNESS_RADIUS_M, WELLNESS_ROWS],
    enabled: hasCoordinates && !waiting,
    retry: 1,
    queryFn: ({ signal }) => {
      if (latitude === null || longitude === null) throw new Error("조회할 좌표가 없습니다.");
      return getNearbyWellness(latitude, longitude, signal);
    },
  });
  const spots = useMemo(() => mergeSpots(data ?? [], wellness.data ?? []), [data, wellness.data]);
  return (
    <section className={styles.section} aria-label="주변 관광지">
      <div className={styles.sectionHeader}>
        <b className={styles.sectionTitle}>주변 관광지</b>
      </div>
      {waiting ? (
        <div className={styles.loading}>
          <Spinner label="조회 기준 위치를 확인하는 중" />
        </div>
      ) : !hasCoordinates ? (
        <p className={styles.message}>{unavailableMessage}</p>
      ) : isFetching || isPending || wellness.isFetching ? (
        <div className={styles.loading}>
          <Spinner label="주변 관광지를 불러오는 중" />
        </div>
      ) : isError ? (
        <div role="alert">
          <p className={styles.message}>주변 관광지를 불러오지 못했습니다.</p>
          <button type="button" onClick={() => void refetch()}>
            다시 시도
          </button>
        </div>
      ) : !spots.length ? (
        <p className={styles.message}>주변 관광지 검색 결과가 없습니다.</p>
      ) : (
        <ul className={styles.list}>
          {spots.map((item, index) => (
            <TouristCard
              key={item.contentId ?? `${item.title}-${item.mapX}-${item.mapY}-${index}`}
              item={item}
              distanceLabel={distanceLabel}
            />
          ))}
        </ul>
      )}
    </section>
  );
}
