"use client";

import { useEffect, useMemo } from "react";
import { CircleMarker, MapContainer, Popup, TileLayer, useMap } from "react-leaflet";

import "leaflet/dist/leaflet.css";
import styles from "./Map.module.scss";

import type { CampingItem } from "@/api/campings";
import type { LatLngBoundsExpression } from "leaflet";

// 제주도부터 한반도 북쪽까지 초기 화면에 포함합니다.
const KOREA_BOUNDS: LatLngBoundsExpression = [
  [33, 124],
  [43, 132],
];

function FitResults({ positions }: { positions: [number, number][] }) {
  const map = useMap();
  useEffect(() => {
    map.invalidateSize();
    map.fitBounds(positions.length ? positions : KOREA_BOUNDS, {
      padding: [32, 32],
      maxZoom: 13,
      animate: false,
    });
  }, [map, positions]);
  useEffect(() => {
    const observer = new ResizeObserver(() => map.invalidateSize());
    observer.observe(map.getContainer());
    return () => observer.disconnect();
  }, [map]);
  return null;
}

export default function MapView({ campsites }: { campsites: CampingItem[] }) {
  const located = useMemo(
    () =>
      campsites.filter(
        (item): item is CampingItem & { mapX: number; mapY: number } =>
          item.mapX !== null &&
          item.mapY !== null &&
          Number.isFinite(item.mapX) &&
          Number.isFinite(item.mapY) &&
          Math.abs(item.mapX) <= 180 &&
          Math.abs(item.mapY) <= 90 &&
          !(item.mapX === 0 && item.mapY === 0),
      ),
    [campsites],
  );
  const positions = useMemo<[number, number][]>(
    () => located.map((item) => [item.mapY, item.mapX]),
    [located],
  );
  return (
    <MapContainer
      className={styles.map}
      bounds={KOREA_BOUNDS}
      boundsOptions={{ padding: [20, 20] }}
      zoomControl={false}
      scrollWheelZoom
    >
      <TileLayer
        url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
        maxZoom={19}
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
      />
      <FitResults positions={positions} />
      {located.map((item) => (
        <CircleMarker
          key={item.id}
          center={[item.mapY, item.mapX]}
          radius={8}
          pathOptions={{ color: "#ffffff", weight: 2, fillColor: "#3ee7a9", fillOpacity: 1 }}
        >
          <Popup>
            <strong>{item.name}</strong>
            <br />
            {item.addr1}
          </Popup>
        </CircleMarker>
      ))}
    </MapContainer>
  );
}
