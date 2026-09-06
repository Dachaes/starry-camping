"use client";

import { useQuery } from "@tanstack/react-query";
import Image from "next/image";
import { useState } from "react";

import { getNearbyWellness } from "@/api/wellness";
import Spinner from "@/components/common/Spinner";

import styles from "./TouristSpot.module.scss";

import type { WellnessItem } from "@/api/wellness";

function TouristCard({ item }: { item: WellnessItem }) {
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
      </div>
      <div className={styles.info}>
        <h3 title={item.title}>{item.title}</h3>
        {item.distanceM !== null && Number.isFinite(item.distanceM) && (
          <p>기준 위치에서 {(item.distanceM / 1000).toFixed(1)}km</p>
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
  originLabel: string;
};

export default function TouristSpot({
  latitude,
  longitude,
  waiting,
  unavailableMessage,
  originLabel,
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
    queryKey: ["wellness-nearby", latitude, longitude, 5000, 20],
    enabled: hasCoordinates && !waiting,
    queryFn: ({ signal }) => {
      if (latitude === null || longitude === null) throw new Error("조회할 좌표가 없습니다.");
      return getNearbyWellness(latitude, longitude, signal);
    },
  });
  return (
    <section className={styles.section} aria-label="주변 관광지">
      <b>주변 관광지</b>
      <p>{originLabel} 기준 반경 5km · 가까운 순 최대 20개</p>
      {waiting ? (
        <div className={styles.loading}>
          <Spinner label="조회 기준 위치를 확인하는 중" />
        </div>
      ) : !hasCoordinates ? (
        <p>{unavailableMessage}</p>
      ) : isFetching || isPending ? (
        <div className={styles.loading}>
          <Spinner label="주변 관광지를 불러오는 중" />
        </div>
      ) : isError ? (
        <div role="alert">
          <p>주변 관광지를 불러오지 못했습니다.</p>
          <button type="button" onClick={() => void refetch()}>
            다시 시도
          </button>
        </div>
      ) : !data?.length ? (
        <p>주변 관광지 검색 결과가 없습니다.</p>
      ) : (
        <ul className={styles.list}>
          {data.map((item) => (
            <TouristCard key={item.contentId} item={item} />
          ))}
        </ul>
      )}
    </section>
  );
}
