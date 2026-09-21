"use client";

import L from "leaflet";
import { useEffect, useRef, useState } from "react";
import { CircleMarker, MapContainer, TileLayer, useMap } from "react-leaflet";

import styles from "@/app/home/page.module.scss";
import { useLocation } from "@/hooks/use-location";

import "leaflet/dist/leaflet.css";

const KOREA_CENTER: [number, number] = [36.5, 127.8];
const KOREA_ZOOM = 7;
const LOCATION_ZOOM = 8;
const LIGHT_POLLUTION_TILES =
  "https://gibs.earthdata.nasa.gov/wmts/epsg3857/best/VIIRS_Black_Marble/default/2016-01-01/GoogleMapsCompatible_Level8/{z}/{y}/{x}.png";

function KeepMapSized() {
  const map = useMap();

  useEffect(() => {
    const observer = new ResizeObserver(() => map.invalidateSize());
    observer.observe(map.getContainer());
    return () => observer.disconnect();
  }, [map]);

  return null;
}

function FollowCurrentLocation({
  latitude,
  longitude,
}: {
  latitude: number | null;
  longitude: number | null;
}) {
  const map = useMap();

  useEffect(() => {
    if (latitude !== null && longitude !== null) {
      map.setView([latitude, longitude], LOCATION_ZOOM);
    }
  }, [latitude, longitude, map]);

  return null;
}

function MapControls({ requestLocation }: { requestLocation: () => void }) {
  const map = useMap();
  const controls = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (controls.current) {
      L.DomEvent.disableClickPropagation(controls.current);
      L.DomEvent.disableScrollPropagation(controls.current);
    }
  }, []);

  return (
    <div ref={controls} className={styles.mapControls} aria-label="광공해 지도 제어">
      <button
        type="button"
        onClick={requestLocation}
        aria-label="현재 위치로 이동"
        title="현재 위치로 이동"
      >
        ⌖
      </button>
      <button type="button" onClick={() => map.zoomIn()} aria-label="지도 확대">
        +
      </button>
      <button type="button" onClick={() => map.zoomOut()} aria-label="지도 축소">
        −
      </button>
    </div>
  );
}

export default function InteractiveLightPollutionMap() {
  const { latitude, longitude, requestLocation } = useLocation();
  const [lightLayerStatus, setLightLayerStatus] = useState<"loading" | "ready" | "error">(
    "loading",
  );
  const externalMapUrl = `https://lightpollutionmap.app/ko/?lat=${(latitude ?? KOREA_CENTER[0]).toFixed(6)}&lng=${(longitude ?? KOREA_CENTER[1]).toFixed(6)}&zoom=${LOCATION_ZOOM}`;

  return (
    <article className={`${styles.card} ${styles.lightMapCard}`}>
      <div className={styles.cardHeader}>
        <div>
          <p className={styles.sectionLabel}>광공해 지도</p>
          <h2>도시의 빛에서 멀어질수록, 별은 더 선명해집니다.</h2>
        </div>
        <a href={externalMapUrl} target="_blank" rel="noreferrer">
          자세히 보기
        </a>
      </div>

      <div className={styles.lightMap}>
        <MapContainer
          className={styles.lightPollutionLeafletMap}
          center={KOREA_CENTER}
          zoom={KOREA_ZOOM}
          minZoom={5}
          maxZoom={10}
          zoomControl={false}
          scrollWheelZoom
        >
          <TileLayer
            url="https://server.arcgisonline.com/ArcGIS/rest/services/Canvas/World_Dark_Gray_Base/MapServer/tile/{z}/{y}/{x}"
            attribution="Tiles &copy; Esri"
          />
          <TileLayer
            url={LIGHT_POLLUTION_TILES}
            attribution="NASA Black Marble / VIIRS"
            opacity={0.86}
            maxNativeZoom={8}
            eventHandlers={{
              loading: () => setLightLayerStatus("loading"),
              load: () => setLightLayerStatus("ready"),
              tileerror: () => setLightLayerStatus("error"),
            }}
          />
          <KeepMapSized />
          <FollowCurrentLocation latitude={latitude} longitude={longitude} />
          <MapControls requestLocation={requestLocation} />
          {latitude !== null && longitude !== null ? (
            <CircleMarker
              center={[latitude, longitude]}
              radius={7}
              pathOptions={{ color: "#ffffff", weight: 2, fillColor: "#3ee7a9", fillOpacity: 1 }}
            />
          ) : null}
        </MapContainer>
        {lightLayerStatus !== "ready" ? (
          <div className={styles.loadingFeedback} role="status" aria-live="polite">
            <i aria-hidden="true" />
            <span>
              {lightLayerStatus === "loading"
                ? "위성 야간조도를 불러오는 중입니다"
                : "위성 야간조도를 불러오지 못했습니다"}
            </span>
          </div>
        ) : null}
      </div>

      <div className={styles.legend}>
        <p>VIIRS 위성 야간조도</p>
        <div className={styles.radianceScale} aria-label="야간조도 범례: 어두움에서 밝음">
          <i aria-hidden="true" />
          <span>어두움 · 별 관측에 유리</span>
          <span>밝음 · 인공조명 많음</span>
        </div>
        <small>색이 밝아질수록 위성이 감지한 야간 인공조명이 강합니다.</small>
      </div>
    </article>
  );
}
