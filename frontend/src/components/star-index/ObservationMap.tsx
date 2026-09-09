"use client";

import { useState } from "react";

import { displayValue, scoreColor, validCoordinates } from "./star-index-api";
import styles from "./StarIndexDashboard.module.scss";

import type { Location, RankedSite } from "./star-index-api";

// One equirectangular projection is shared by the outline and API coordinates.
const project = (lat: number, lng: number) => [(lng - 124.5) * 85 + 25, (39 - lat) * 95 + 10];
const coast = [
  [38.6, 128.35],
  [38.1, 128.65],
  [37.6, 129.05],
  [37.1, 129.4],
  [36.4, 129.45],
  [35.9, 129.55],
  [35.3, 129.3],
  [35.05, 129.05],
  [34.8, 128.45],
  [34.95, 128.05],
  [34.7, 127.8],
  [34.45, 127.5],
  [34.75, 127.25],
  [34.4, 126.55],
  [34.75, 126.25],
  [35.2, 126.35],
  [35.8, 126.6],
  [36.1, 126.55],
  [36.65, 126.15],
  [36.95, 126.4],
  [37.05, 126.8],
  [37.5, 126.55],
  [37.8, 126.7],
  [38.05, 127.1],
  [38.3, 127.65],
];
const outline = coast.map(([lat, lng]) => project(lat, lng).join(",")).join(" ");
export default function ObservationMap({
  sites,
  location,
  onSelect,
}: {
  sites: RankedSite[];
  location: Location;
  onSelect: (site: RankedSite) => void;
}) {
  const [zoom, setZoom] = useState(1);
  const [list, setList] = useState(false);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const selected = sites.find((site) => site.campingId === selectedId);
  const markers = sites.filter((site) => validCoordinates(site.lat, site.lng));
  const center =
    selected && selected.lat != null && selected.lng != null
      ? project(selected.lat, selected.lng)
      : [265, 280];
  function select(site: RankedSite) {
    setSelectedId(site.campingId);
    onSelect(site);
  }
  return (
    <>
      <div className={styles.sectionHeading}>
        <h2>5. 추천 관측지 지도</h2>
        <button onClick={() => setList(!list)}>{list ? "지도 보기" : "목록 보기"} ›</button>
      </div>
      <p className={styles.muted}>전국 상위 관측지 · 위치를 누르면 상세 정보가 바뀝니다.</p>
      {list ? (
        <ul className={styles.mapList}>
          {markers.map((site) => (
            <li key={site.campingId}>
              <button onClick={() => select(site)}>
                {site.name}
                <strong style={{ color: scoreColor(site.totalScore) }}>
                  {displayValue(site.totalScore)}점
                </strong>
              </button>
            </li>
          ))}
        </ul>
      ) : (
        <div className={styles.mapCanvas}>
          <svg viewBox="0 0 550 580" aria-label="한국 추천 관측지 개략 지도">
            <defs>
              <pattern id="map-grid" width="45" height="45" patternUnits="userSpaceOnUse">
                <path d="M 45 0 L 0 0 0 45" fill="none" stroke="#24446a" strokeWidth="0.5" />
              </pattern>
              <radialGradient id="land-fill">
                <stop stopColor="#173852" />
                <stop offset="1" stopColor="#0b2038" />
              </radialGradient>
            </defs>
            <rect width="550" height="580" fill="url(#map-grid)" opacity=".5" />
            <g
              transform={`translate(275 290) scale(${zoom}) translate(${-center[0]} ${-center[1]})`}
            >
              <polygon points={outline} fill="url(#land-fill)" stroke="#47617f" strokeWidth="1.5" />
              <ellipse
                cx={project(33.4, 126.55)[0]}
                cy={project(33.4, 126.55)[1]}
                rx="32"
                ry="12"
                transform={`rotate(-15 ${project(33.4, 126.55).join(" ")})`}
                fill="url(#land-fill)"
                stroke="#47617f"
              />
              {markers.map((site) => {
                const [x, y] = project(site.lat!, site.lng!);
                const active = site.lat === location.lat && site.lng === location.lng;
                return (
                  <g
                    key={site.campingId}
                    transform={`translate(${x} ${y})`}
                    role="button"
                    tabIndex={0}
                    aria-label={`${site.name}, ${displayValue(site.totalScore)}점`}
                    aria-pressed={active}
                    onClick={() => select(site)}
                    onKeyDown={(e) => {
                      if (e.key === "Enter" || e.key === " ") {
                        e.preventDefault();
                        select(site);
                      }
                    }}
                    className={styles.marker}
                  >
                    <title>
                      {site.name} · {displayValue(site.totalScore)}점
                    </title>
                    <circle r="12" fill={scoreColor(site.totalScore)} opacity=".12" />
                    <circle
                      r={active ? 7 : 4}
                      fill={scoreColor(site.totalScore)}
                      stroke={active ? "white" : "#092139"}
                      strokeWidth="1.5"
                    />
                  </g>
                );
              })}
            </g>
            <text x="415" y="250" fill="#647d9d" fontSize="13">
              동해
            </text>
            <text x="65" y="300" fill="#647d9d" fontSize="13">
              서해
            </text>
          </svg>
          <div className={styles.mapControls}>
            <button
              aria-label="지도 확대"
              disabled={zoom >= 3}
              onClick={() => setZoom(Math.min(3, zoom + 0.5))}
            >
              +
            </button>
            <button
              aria-label="지도 축소"
              disabled={zoom <= 1}
              onClick={() => setZoom(Math.max(1, zoom - 0.5))}
            >
              −
            </button>
            <button
              aria-label="지도 초기화"
              onClick={() => {
                setZoom(1);
                setSelectedId(null);
              }}
            >
              ◎
            </button>
          </div>
          <span className={styles.mapCaption}>위경도 기반 개략도</span>
        </div>
      )}
      {!markers.length && <p className={styles.notice}>표시할 관측지 위치가 없습니다.</p>}
      {selected && (
        <div className={styles.mapSelection}>
          {selected.name}
          <strong style={{ color: scoreColor(selected.totalScore) }}>
            {displayValue(selected.totalScore)}점 · {selected.grade}
          </strong>
        </div>
      )}
      <div className={styles.legend}>
        {[
          [80, "80+ 최상"],
          [65, "65–79 좋음"],
          [50, "50–64 보통"],
          [35, "35–49 나쁨"],
          [0, "35 미만"],
        ].map(([score, label]) => (
          <span key={score} style={{ color: scoreColor(Number(score)) }}>
            ● {label}
          </span>
        ))}
      </div>
    </>
  );
}
