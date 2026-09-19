"use client";

import dynamic from "next/dynamic";

import Spinner from "@/components/common/Spinner";

import styles from "./Map.module.scss";

import type { CampingItem } from "@/api/campings";

const MapView = dynamic(() => import("./MapView"), {
  ssr: false,
  loading: () => (
    <div className={styles.mapFallback}>
      <Spinner label="지도를 불러오는 중" />
    </div>
  ),
});

export default function Map({
  campsites,
  isLoading = false,
}: {
  campsites: CampingItem[];
  isLoading?: boolean;
}) {
  return (
    <section className={styles.section} aria-label="캠핑장 지도" aria-busy={isLoading}>
      <MapView campsites={campsites} />
      {isLoading && (
        <div className={styles.loadingOverlay}>
          <Spinner label="캠핑장 위치를 불러오는 중" />
        </div>
      )}
    </section>
  );
}
