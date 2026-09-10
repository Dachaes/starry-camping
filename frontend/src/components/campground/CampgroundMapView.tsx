"use client";

import { useEffect } from "react";
import { CircleMarker, MapContainer, Popup, TileLayer, useMap } from "react-leaflet";

import "leaflet/dist/leaflet.css";
import styles from "./CampgroundLocation.module.scss";

const ZOOM = 14;

// 카드 크기가 내용에 따라 변해서 leaflet에 알려줘야 한다
function KeepSize() {
  const map = useMap();

  useEffect(() => {
    map.invalidateSize();
    const observer = new ResizeObserver(() => map.invalidateSize());
    observer.observe(map.getContainer());
    return () => observer.disconnect();
  }, [map]);

  return null;
}

type Props = {
  name: string;
  latitude: number;
  longitude: number;
};

export default function CampgroundMapView({ name, latitude, longitude }: Props) {
  return (
    <MapContainer className={styles.map} center={[latitude, longitude]} zoom={ZOOM} scrollWheelZoom>
      {/* OSM 타일은 키가 필요 없다. 밝은 지도라 CSS 필터로 어둡게 */}
      <TileLayer
        url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
        maxZoom={19}
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
      />

      <KeepSize />

      <CircleMarker
        center={[latitude, longitude]}
        radius={9}
        pathOptions={{ color: "#ffffff", weight: 2, fillColor: "#3b82f6", fillOpacity: 1 }}
      >
        <Popup>
          <strong className={styles.popupName}>{name}</strong>
        </Popup>
      </CircleMarker>
    </MapContainer>
  );
}
