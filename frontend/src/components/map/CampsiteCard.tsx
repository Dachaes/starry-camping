"use client";

import { useQuery } from "@tanstack/react-query";
import Image from "next/image";
import Link from "next/link";
import { useState } from "react";

import { getCampingDetail } from "@/api/campings";
import Spinner from "@/components/common/Spinner";
import { useLocation } from "@/hooks/use-location";

import styles from "./Campsite.module.scss";

import type { CampingItem } from "@/api/campings";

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
  )
    return null;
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

export default function CampsiteCard({ campsite }: { campsite: CampingItem }) {
  const { latitude, longitude, status } = useLocation();
  const { data, isFetching } = useQuery({
    queryKey: ["camping-detail", campsite.id],
    queryFn: ({ signal }) => getCampingDetail(campsite.id, signal),
  });
  const [failedImage, setFailedImage] = useState<string | null>(null);
  const item = data ?? campsite;
  const imageUrl =
    data?.thumbnailUrl?.trim() ||
    data?.firstImageUrl?.trim() ||
    campsite.thumbnailUrl?.trim() ||
    DEFAULT_IMAGE;
  const safeImage = /^(https?:\/\/|\/images\/)/.test(imageUrl) ? imageUrl : DEFAULT_IMAGE;
  const distance = distanceKm(latitude, longitude, item.mapY, item.mapX);
  const labels = [...new Set([...getLabels(item.indutyList), ...getLabels(item.facilityDivNm)])];

  return (
    <li className={styles.card}>
      <Link
        href={{ pathname: "/campgrounds", query: { id: campsite.id } }}
        className={styles.cardLink}
        aria-label={`${item.name} 캠핑장 보기`}
      >
        <div className={styles.thumbnail}>
          {isFetching && (
            <div className={styles.imageLoading}>
              <Spinner size={20} label="상세 정보 로딩 중" />
            </div>
          )}
          <Image
            src={failedImage === safeImage ? DEFAULT_IMAGE : safeImage}
            alt={`${item.name} 캠핑장`}
            fill
            unoptimized
            sizes="(max-width: 820px) 100vw, 300px"
            onError={() => setFailedImage(safeImage)}
          />
        </div>
        <div className={styles.cardInfo}>
          <h3 className={styles.cardName}>{item.name}</h3>
          <p className={styles.distance}>
            {distance !== null
              ? `현재 위치에서 직선 ${distance.toFixed(1)}km`
              : status === "loading" || status === "idle"
                ? "현재 위치 확인 중"
                : "거리 정보 없음"}
          </p>
          <div className={styles.labels}>
            {labels.map((label) => (
              <span key={label} className={styles.label}>
                {label}
              </span>
            ))}
          </div>
        </div>
      </Link>
    </li>
  );
}
