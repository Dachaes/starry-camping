"use client";

import L from "leaflet";
import { useCallback, useEffect, useMemo, useRef } from "react";
import { MapContainer, Marker, Popup, TileLayer, useMap } from "react-leaflet";

import { useLocation } from "@/hooks/use-location";
import { useMedicalNearby } from "@/hooks/use-safety";
import { useSafetyFilterStore } from "@/stores/use-safety-filter-store";

// leaflet 기본 CSS를 먼저 불러와야 아래 모듈 스타일이 덮어쓸 수 있습니다.
import "leaflet/dist/leaflet.css";
import styles from "./SafetyMap.module.scss";

import type { MedicalFacility } from "@/api/safety";

// 왼쪽 목록의 배지 색과 동일하게 맞춥니다.
const PIN_COLOR: Record<MedicalFacility["type"], string> = {
  EMERGENCY: "#ef4444",
  HOSPITAL: "#f7c873",
  PHARMACY: "#3ee7a9",
};

const TYPE_LABEL: Record<MedicalFacility["type"], string> = {
  EMERGENCY: "응급실",
  HOSPITAL: "병원",
  PHARMACY: "약국",
};

const DEFAULT_ZOOM = 14;
// 시설이 한두 곳뿐일 때 과도하게 확대되지 않도록 상한을 둡니다.
const MAX_FIT_ZOOM = 16;
// 마커가 카드 가장자리에 붙지 않도록 남기는 여백(px)입니다.
const FIT_PADDING: [number, number] = [44, 44];

// leaflet 기본 마커 이미지는 번들러에서 경로가 깨지므로 divIcon으로 직접 만듭니다.
function createPinIcon(type: MedicalFacility["type"]) {
  return L.divIcon({
    className: "",
    html: `<span class="${styles.pin}" style="background:${PIN_COLOR[type]}"></span>`,
    iconSize: [22, 22],
    iconAnchor: [11, 22],
    popupAnchor: [0, -20],
  });
}

function createMeIcon() {
  return L.divIcon({
    className: "",
    html: `<span class="${styles.me}"></span>`,
    iconSize: [16, 16],
    iconAnchor: [8, 8],
  });
}

// 현재 위치와 시설 마커가 모두 들어오도록 화면 범위를 맞춥니다.
// 탭을 바꿔 시설 목록이 달라지면 그 범위에 다시 맞춥니다.
function FitToData({
  latitude,
  longitude,
  facilities,
}: {
  latitude: number;
  longitude: number;
  facilities: MedicalFacility[];
}) {
  const map = useMap();

  const fit = useCallback(() => {
    const points: [number, number][] = [
      [latitude, longitude],
      ...facilities.map(
        (facility) => [facility.lat as number, facility.lng as number] as [number, number],
      ),
    ];

    if (facilities.length === 0) {
      // 아직 시설을 못 받았을 때는 화면을 건드리지 않습니다.
      // (여기서 setView를 하면 직전에 맞춰둔 범위가 되돌아갑니다.)
      return;
    }

    // 카드 높이가 목록 길이에 따라 달라지므로 크기를 먼저 알려줍니다.
    map.invalidateSize({ animate: false });

    // animate:true 경로는 이 환경에서 화면이 갱신되지 않아 사용하지 않습니다.
    // 첫 화면을 잡는 동작이라 애니메이션도 필요 없습니다.
    map.fitBounds(L.latLngBounds(points), {
      padding: FIT_PADDING,
      maxZoom: MAX_FIT_ZOOM,
      animate: false,
    });
  }, [map, latitude, longitude, facilities]);

  useEffect(() => {
    fit();
  }, [fit]);

  // 왼쪽 목록의 길이에 따라 카드 높이가 달라져 지도 크기도 변합니다.
  // leaflet은 컨테이너 크기 변화를 스스로 알지 못하므로 알려준 뒤 다시 맞춥니다.
  useEffect(() => {
    const container = map.getContainer();
    const observer = new ResizeObserver(() => {
      map.invalidateSize();
      fit();
    });

    observer.observe(container);
    return () => observer.disconnect();
  }, [map, fit]);

  return null;
}

// 지도 위에 얹는 확대/축소·현위치 버튼입니다.
function MapControls({ latitude, longitude }: { latitude: number; longitude: number }) {
  const map = useMap();
  const ref = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (ref.current) {
      // 버튼을 눌렀을 때 지도가 같이 움직이지 않도록 막습니다.
      L.DomEvent.disableClickPropagation(ref.current);
      L.DomEvent.disableScrollPropagation(ref.current);
    }
  }, []);

  return (
    <div className={styles.controls} ref={ref}>
      <button type="button" aria-label="확대" onClick={() => map.zoomIn()}>
        +
      </button>
      <button type="button" aria-label="축소" onClick={() => map.zoomOut()}>
        −
      </button>
      <button
        type="button"
        aria-label="현재 위치로"
        onClick={() => map.setView([latitude, longitude], DEFAULT_ZOOM + 1)}
      >
        ◎
      </button>
    </div>
  );
}

export default function SafetyMapView() {
  const { latitude, longitude } = useLocation();
  const activeType = useSafetyFilterStore((state) => state.activeType);

  // 왼쪽 목록과 같은 queryKey라 요청은 한 번만 나갑니다.
  const { data } = useMedicalNearby({ latitude, longitude, type: activeType });

  const facilities = useMemo(
    () => (data ?? []).filter((facility) => facility.lat !== null && facility.lng !== null),
    [data],
  );

  const icons = useMemo(
    () => ({
      EMERGENCY: createPinIcon("EMERGENCY"),
      HOSPITAL: createPinIcon("HOSPITAL"),
      PHARMACY: createPinIcon("PHARMACY"),
    }),
    [],
  );

  const meIcon = useMemo(() => createMeIcon(), []);

  if (latitude === null || longitude === null) {
    return <div className={styles.mapFallback}>위치를 확인하면 지도가 표시됩니다.</div>;
  }

  return (
    <MapContainer
      className={styles.map}
      center={[latitude, longitude]}
      zoom={DEFAULT_ZOOM}
      zoomControl={false}
      scrollWheelZoom
    >
      {/* OSM 타일은 API 키가 필요 없습니다. 밝은 지도라 CSS 필터로 어둡게 바꿔 씁니다. */}
      <TileLayer
        url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
        maxZoom={19}
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
      />

      <FitToData latitude={latitude} longitude={longitude} facilities={facilities} />
      <MapControls latitude={latitude} longitude={longitude} />

      <Marker position={[latitude, longitude]} icon={meIcon} />

      {facilities.map((facility) => (
        <Marker
          key={`${facility.name}-${facility.lat}-${facility.lng}`}
          position={[facility.lat as number, facility.lng as number]}
          icon={icons[facility.type]}
        >
          <Popup>
            <span className={styles.popupType} style={{ color: PIN_COLOR[facility.type] }}>
              {TYPE_LABEL[facility.type]}
            </span>
            <strong className={styles.popupName}>{facility.name}</strong>
            {facility.tel ? <span className={styles.popupLine}>{facility.tel}</span> : null}
            {facility.distanceKm !== null ? (
              <span className={styles.popupLine}>{facility.distanceKm.toFixed(1)}km</span>
            ) : null}
            <a
              className={styles.popupLink}
              href={`https://map.kakao.com/link/to/${encodeURIComponent(facility.name)},${facility.lat},${facility.lng}`}
              target="_blank"
              rel="noreferrer"
            >
              길찾기
            </a>
          </Popup>
        </Marker>
      ))}
    </MapContainer>
  );
}
