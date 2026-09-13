"use client";

import { useQuery } from "@tanstack/react-query";
import Image from "next/image";
import { useState } from "react";

import { getNearbyTourism, TOURISM_RADIUS_M, TOURISM_ROWS } from "@/api/tourism";
import Spinner from "@/components/common/Spinner";

import styles from "./TouristSpot.module.scss";

import type { TourismItem } from "@/api/tourism";

function TouristCard({ item, distanceLabel }: { item: TourismItem; distanceLabel: string }) {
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
        {item.typeName && (
          <span className={styles.badge} data-type={item.contentTypeId ?? undefined}>
            {item.typeName}
          </span>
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
      ) : isFetching || isPending ? (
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
      ) : !data?.length ? (
        <p className={styles.message}>주변 관광지 검색 결과가 없습니다.</p>
      ) : (
        <ul className={styles.list}>
          {data.map((item, index) => (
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
