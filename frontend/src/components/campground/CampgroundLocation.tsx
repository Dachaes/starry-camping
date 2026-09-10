"use client";

import dynamic from "next/dynamic";

import { textOrNull } from "@/api/campings";
import Spinner from "@/components/common/Spinner";

import styles from "./CampgroundLocation.module.scss";

// leaflet은 window가 필요해 서버 렌더링을 꺼야 한다
const CampgroundMapView = dynamic(() => import("./CampgroundMapView"), {
  ssr: false,
  loading: () => (
    <div className={styles.mapFallback}>
      <Spinner label="지도를 불러오는 중" />
    </div>
  ),
});

type Props = {
  name: string;
  addr1: string | null;
  addr2: string | null;
  direction: string | null;
  latitude: number | null;
  longitude: number | null;
};

export default function CampgroundLocation({
  name,
  addr1,
  addr2,
  direction,
  latitude,
  longitude,
}: Props) {
  const address = [textOrNull(addr1), textOrNull(addr2)].filter(Boolean).join(" ");
  const way = textOrNull(direction);
  const hasCoordinates = latitude !== null && longitude !== null;

  return (
    <section className={styles.section} aria-label="정확한 위치">
      <h2 className={styles.title}>정확한 위치</h2>

      <div className={styles.info}>
        {address ? <p className={styles.address}>{address}</p> : null}
        {hasCoordinates ? (
          <p className={styles.coordinate}>
            {latitude.toFixed(4)}° N, {longitude.toFixed(4)}° E
          </p>
        ) : null}
      </div>

      {way ? <p className={styles.way}>{way}</p> : null}

      <div className={styles.mapWrap}>
        {hasCoordinates ? (
          <CampgroundMapView name={name} latitude={latitude} longitude={longitude} />
        ) : (
          <div className={styles.mapFallback}>좌표 정보가 없어 지도를 표시할 수 없습니다.</div>
        )}
      </div>

      {hasCoordinates ? (
        <div className={styles.actions}>
          <a
            className={styles.action}
            href={`https://map.kakao.com/link/map/${encodeURIComponent(name)},${latitude},${longitude}`}
            target="_blank"
            rel="noreferrer"
          >
            크게 보기
          </a>
          <a
            className={styles.action}
            href={`https://map.kakao.com/link/to/${encodeURIComponent(name)},${latitude},${longitude}`}
            target="_blank"
            rel="noreferrer"
          >
            길찾기
          </a>
        </div>
      ) : null}
    </section>
  );
}
