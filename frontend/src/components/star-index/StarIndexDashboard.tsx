"use client";

import { useQuery } from "@tanstack/react-query";
import { useEffect, useState } from "react";

import ObservationMap from "./ObservationMap";
import {
  coordinates,
  DEFAULT_LOCATION,
  displayValue,
  forecastTime,
  forecastWindow,
  getApi,
  kstDate,
  scoreColor,
  validCoordinates,
  weatherIcon,
} from "./star-index-api";
import { LocationPicker, useSavedSetting } from "./StarIndexControls";
import styles from "./StarIndexDashboard.module.scss";

import type {
  CurrentWeather,
  HourlyWeather,
  LightPollution,
  Location,
  Moon,
  RankedSite,
  StarIndex,
  WeatherFactor,
} from "./star-index-api";

type QueryState = {
  isPending: boolean;
  isError: boolean;
  isFetching: boolean;
  refetch: () => unknown;
};
function QueryStatus({ query, label }: { query: QueryState; label: string }) {
  if (query.isPending)
    return (
      <p className={styles.status} role="status">
        {label} 불러오는 중<span className={styles.loadingDots}>…</span>
      </p>
    );
  if (query.isError)
    return (
      <p className={styles.status} role="alert">
        {label}를 불러오지 못했어요.{" "}
        <button disabled={query.isFetching} onClick={() => query.refetch()}>
          다시 시도
        </button>
      </p>
    );
  return null;
}

const axes = [
  ["cloudCover", "구름"],
  ["lightPollution", "빛 공해"],
  ["moonBrightness", "달 밝기"],
  ["weather", "날씨"],
  ["humidity", "습도"],
  ["airQuality", "미세먼지"],
] as const;
function Radar({ data }: { data: StarIndex | undefined }) {
  // Trigonometric results can differ by a few ULPs between Node and browsers.
  // Serialize SVG coordinates at a stable, sub-pixel precision for hydration.
  const point = (index: number, radius: number) => [
    Number((150 + Math.sin((index * Math.PI) / 3) * radius).toFixed(3)),
    Number((125 - Math.cos((index * Math.PI) / 3) * radius).toFixed(3)),
  ];
  const complete =
    data && axes.every(([key]) => data[key] != null && Number.isFinite(data[key]?.score));
  return (
    <svg
      className={styles.radar}
      viewBox="0 0 300 260"
      role="img"
      aria-label={
        complete
          ? axes.map(([key, label]) => `${label} ${data[key]?.score}점`).join(", ")
          : "구성 요소 데이터 대기 중"
      }
    >
      {[25, 50, 75, 100].map((r) => (
        <polygon
          key={r}
          points={axes.map((_, i) => point(i, r).join(",")).join(" ")}
          fill="none"
          stroke="#304667"
          strokeWidth="1"
        />
      ))}
      {axes.map(([key, label], i) => (
        <g key={key}>
          <line x1="150" y1="125" x2={point(i, 100)[0]} y2={point(i, 100)[1]} stroke="#304667" />
          <text
            x={point(i, 122)[0]}
            y={point(i, 116)[1] + 4}
            textAnchor="middle"
            fill="#a6b6cf"
            fontSize="12"
          >
            {label}
          </text>
        </g>
      ))}
      {complete && (
        <polygon
          points={axes
            .map(([key], i) => point(i, Math.min(100, Math.max(0, data[key]!.score))).join(","))
            .join(" ")}
          fill="#30ccbe"
          fillOpacity=".27"
          stroke="#61e1d0"
          strokeWidth="2"
        />
      )}
      {complete &&
        axes.map(([key], i) => (
          <circle
            key={key}
            cx={point(i, data[key]!.score)[0]}
            cy={point(i, data[key]!.score)[1]}
            r="3"
            fill="#b1fff0"
          />
        ))}
    </svg>
  );
}

function useLocationQuery<T>(path: string, location: Location, extra = "") {
  return useQuery({
    queryKey: ["star-index", path, location.lat, location.lng, extra],
    queryFn: ({ signal }) => getApi<T>(`${path}?${coordinates(location)}${extra}`, signal),
    staleTime: 5 * 60000,
    retry: 1,
  });
}
const isFavorites = (value: unknown): value is number[] =>
  Array.isArray(value) && value.every((id) => typeof id === "number" && Number.isFinite(id));

export default function StarIndexDashboard() {
  const [location, setLocation] = useState<Location>(DEFAULT_LOCATION);
  const [pickerOpen, setPickerOpen] = useState(false);
  const [expanded, setExpanded] = useState(false);
  const [region, setRegion] = useState("");
  const [rankingPage, setRankingPage] = useState(0);
  const [now, setNow] = useState(() => Date.now());
  const [favorites, saveFavorites, storageError] = useSavedSetting(
    "star-index:favorites:v1",
    [] as number[],
    isFavorites,
  );
  useEffect(() => {
    const timer = window.setInterval(() => setNow(Date.now()), 60000);
    return () => window.clearInterval(timer);
  }, []);
  useEffect(() => {
    if (!navigator.geolocation) return;
    navigator.geolocation.getCurrentPosition(
      ({ coords }) => {
        setLocation({ name: "내 위치", lat: coords.latitude, lng: coords.longitude });
      },
      () => {
        // Keep the default observation location when permission is denied or unavailable.
      },
      { maximumAge: 300000, timeout: 10000 },
    );
  }, []);
  const index = useLocationQuery<StarIndex>("star-index", location);
  const current = useLocationQuery<CurrentWeather>("weather/current", location);
  const hourly = useLocationQuery<HourlyWeather[]>("weather/hourly", location, "&days=3");
  const factors = useLocationQuery<WeatherFactor[]>("weather/star-factors", location);
  const moon = useLocationQuery<Moon>("moon", location);
  const light = useLocationQuery<LightPollution>("light-pollution", location);
  const top = useQuery({
    queryKey: ["star-index", "top", 50],
    queryFn: ({ signal }) => getApi<RankedSite[]>("star-index/top?n=50", signal),
    staleTime: 5 * 60000,
    retry: 1,
  });
  const sites = top.data ?? [];
  const filtered = sites.filter((site) => !region || site.doNm === region);
  const hours = forecastWindow(hourly.data ?? [], now, expanded);
  const nearestFactor = factors.data
    ?.filter((factor) => factor.date && factor.time)
    .map((factor) => ({
      ...factor,
      timestamp: forecastTime(
        `${factor.date.slice(0, 4)}-${factor.date.slice(4, 6)}-${factor.date.slice(6, 8)}T${factor.time.slice(0, 2)}:${factor.time.slice(2, 4)}`,
      ),
    }))
    .sort((a, b) => Math.abs(a.timestamp - now) - Math.abs(b.timestamp - now))[0];
  const today = kstDate(now);
  const days = [0, 1, 2].map((offset) =>
    kstDate(Date.parse(`${today}T12:00:00+09:00`) + offset * 86400000),
  );
  function selectLocation(next: Location) {
    setLocation(next);
    setPickerOpen(false);
  }
  function selectSite(site: RankedSite) {
    if (validCoordinates(site.lat, site.lng))
      selectLocation({
        name: `${site.doNm ?? ""} ${site.sigunguNm ?? ""} · ${site.name}`,
        lat: site.lat!,
        lng: site.lng!,
      });
  }
  const metrics = [
    {
      title: "빛 공해 등급",
      icon: "◔",
      value: displayValue(light.data?.bortle, " 등급"),
      detail: light.data?.bortleDescription,
      sub: `SQM ${displayValue(light.data?.mpsas)} mag/arcsec²`,
      query: light,
    },
    {
      title: "현재 하늘 상태",
      icon: weatherIcon(current.data?.weatherCode),
      value: current.data?.weatherDescription ?? "—",
      detail: "기상청 하늘 상태",
      sub: "구름량 백분율은 미제공",
      query: current,
    },
    {
      title: "미세먼지 (PM10)",
      icon: "≋",
      value: displayValue(current.data?.pm10),
      detail: current.data?.pm10Grade,
      sub: "μg/m³",
      query: current,
    },
    {
      title: "초미세먼지 (PM2.5)",
      icon: "≋",
      value: displayValue(current.data?.pm25),
      detail: current.data?.pm25Grade,
      sub: "μg/m³",
      query: current,
    },
    {
      title: "달 밝기 / 월령",
      icon: moon.data?.today?.phaseEmoji ?? "☾",
      value: displayValue(moon.data?.today?.illumination, "%"),
      detail: moon.data?.today?.phaseName,
      sub: `월령 ${displayValue(moon.data?.today?.moonAge, "일")}`,
      query: moon,
    },
    {
      title: "습도",
      icon: "💧",
      value: displayValue(current.data?.humidity, "%"),
      detail: "현재 상대습도",
      sub: "낮을수록 맑은 관측 환경",
      query: current,
    },
    {
      title: "강수 확률",
      icon: "☂",
      value: displayValue(nearestFactor?.precipProbability, "%"),
      detail: "가장 가까운 시간 예보",
      sub: nearestFactor
        ? `${nearestFactor.time.slice(0, 2)}:${nearestFactor.time.slice(2, 4)} 기준`
        : "예보 자료 없음",
      query: factors,
    },
  ];

  return (
    <div className={styles.page}>
      <div className={styles.container}>
        <header className={styles.intro}>
          <h1>
            별 보기 지수 <span>✧</span>
          </h1>
          <p>별을 보기 좋은지 한눈에 확인하세요.</p>
          <div className={styles.scenery} aria-hidden="true">
            <span>✦</span>
            <i />
            <b>⌁</b>
          </div>
        </header>
        <section className={styles.heroGrid} aria-label="현재 별 보기 지수">
          <div className={`${styles.panel} ${styles.scorePanel}`}>
            <div className={styles.scoreContent}>
              <div className={styles.locationLine}>
                <strong>선택 위치</strong>
                <span>⌾ {location.name}</span>
                <span className={styles.locationAction}>
                  <button
                    aria-expanded={pickerOpen}
                    aria-controls="location-picker"
                    onClick={() => setPickerOpen(!pickerOpen)}
                  >
                  위치 변경
                  </button>
                  {pickerOpen && <LocationPicker id="location-picker" onSelect={selectLocation} />}
                </span>
              </div>
              <QueryStatus query={index} label="별 보기 지수" />
              <div className={styles.score}>
                <strong>{displayValue(index.data?.totalScore)}</strong>
                <span>점</span>
                <b style={{ color: scoreColor(index.data?.totalScore) }}>
                  {index.data?.grade ?? "—"}
                </b>
              </div>
              <p>
                {index.data
                  ? "오늘의 하늘을 확인하고 관측을 준비하세요."
                  : "현재 관측 조건을 확인하고 있어요."}
              </p>
              <small className={styles.muted}>
                {index.dataUpdatedAt
                  ? `조회 ${new Intl.DateTimeFormat("ko-KR", { timeZone: "Asia/Seoul", hour: "2-digit", minute: "2-digit", hour12: false }).format(index.dataUpdatedAt)} · 한국 시간`
                  : "위치별 실시간 관측 조건"}
              </small>
            </div>
            <Radar data={index.data} />
          </div>
          <aside className={`${styles.panel} ${styles.explainer}`}>
            <span className={styles.eyebrow}>A BETTER NIGHT OUT</span>
            <h2>별 보기 지수란?</h2>
            <p>
              구름, 빛 공해, 달 밝기, 날씨, 습도, 미세먼지를 종합해 100점으로 평가한 관측
              지수입니다.
            </p>
            <details>
              <summary>지수 계산 기준 보기</summary>
              <p>구름 35% · 빛 공해 25% · 달 밝기 15% · 날씨 10% · 습도 8% · 미세먼지 7%</p>
              <p>
                80점 이상 최상 · 65점 이상 좋음 · 50점 이상 보통 · 35점 이상 나쁨 · 그 미만 매우나쁨
              </p>
            </details>
          </aside>
        </section>
        <section className={styles.section} aria-labelledby="metrics-title">
          <div className={styles.sectionHeading}>
            <h2 id="metrics-title">지수 구성 요소 상세</h2>
          </div>
          <div className={styles.metrics}>
            {metrics.map((metric) => (
              <article className={`${styles.panel} ${styles.metric}`} key={metric.title}>
                <h3>{metric.title}</h3>
                <span className={styles.metricIcon} aria-hidden="true">
                  {metric.icon}
                </span>
                <strong>{metric.value}</strong>
                <p>{metric.detail ?? "—"}</p>
                <div className={styles.metricRule} />
                <small>{metric.sub}</small>
                {(metric.query.isPending || metric.query.isError) && (
                  <QueryStatus query={metric.query} label="자료" />
                )}
              </article>
            ))}
          </div>
        </section>

        <div className={styles.forecastGrid}>
          <section className={styles.section} aria-labelledby="hourly-title">
            <div className={`${styles.panel} ${styles.tablePanel}`}>
              <div className={styles.sectionHeading}>
                <h2 id="hourly-title">{expanded ? "3일 시간별 예보" : "오늘 밤 시간별 예보"}</h2>
                <button onClick={() => setExpanded(!expanded)}>
                  {expanded ? "오늘 밤만" : "3일 예보 더보기"} ›
                </button>
              </div>
              <QueryStatus query={hourly} label="시간별 예보" />
              {hourly.data &&
                (hours.length ? (
                  <div
                    className={styles.tableScroll}
                    tabIndex={0}
                    role="region"
                    aria-label="시간별 날씨 표"
                  >
                    <table className={styles.forecastTable}>
                      <thead>
                        <tr>
                          <th scope="col">한국 시간</th>
                          {hours.map((hour) => (
                            <th scope="col" key={hour.dateTime}>
                              {expanded && (
                                <small>
                                  {kstDate(forecastTime(hour.dateTime)).slice(5)}
                                  <br />
                                </small>
                              )}
                              {new Intl.DateTimeFormat("ko-KR", {
                                timeZone: "Asia/Seoul",
                                hour: "2-digit",
                                hour12: false,
                              }).format(forecastTime(hour.dateTime))}
                            </th>
                          ))}
                        </tr>
                      </thead>
                      <tbody>
                        <tr>
                          <th scope="row">날씨</th>
                          {hours.map((hour) => (
                            <td key={hour.dateTime}>
                              <span className={styles.weatherIcon} aria-hidden="true">
                                {weatherIcon(
                                  hour.weatherCode,
                                  Number(hour.dateTime.slice(11, 13)) >= 18 ||
                                    Number(hour.dateTime.slice(11, 13)) < 6,
                                )}
                              </span>
                              <small>{hour.weatherDescription ?? "—"}</small>
                              <span>{displayValue(hour.temperature, "°")}</span>
                            </td>
                          ))}
                        </tr>
                        <tr>
                          <th scope="row">별 보기 지수</th>
                          {hours.map((hour) => (
                            <td key={hour.dateTime} className={styles.muted}>
                              미제공
                            </td>
                          ))}
                        </tr>
                        <tr>
                          <th scope="row">습도</th>
                          {hours.map((hour) => (
                            <td key={hour.dateTime}>{displayValue(hour.humidity, "%")}</td>
                          ))}
                        </tr>
                        <tr>
                          <th scope="row">강수 확률</th>
                          {hours.map((hour) => (
                            <td key={hour.dateTime}>{displayValue(hour.precipProbability, "%")}</td>
                          ))}
                        </tr>
                        <tr>
                          <th scope="row">풍속 (m/s)</th>
                          {hours.map((hour) => (
                            <td key={hour.dateTime}>{displayValue(hour.windSpeed)}</td>
                          ))}
                        </tr>
                      </tbody>
                    </table>
                  </div>
                ) : (
                  <p className={styles.notice}>해당 시간대의 예보가 없습니다.</p>
                ))}
            </div>
            <p className={styles.footnote}>기상청 예보 · 미래 별 보기 지수는 제공되지 않습니다.</p>
          </section>
          <section className={styles.section} aria-labelledby="daily-title">
            <div className={`${styles.panel} ${styles.dailyPanel}`}>
              <div className={styles.sectionHeading}>
                <h2 id="daily-title">3일 미리보기</h2>
              </div>
              <QueryStatus query={hourly} label="3일 예보" />
              {hourly.data && (
                <div className={styles.days}>
                  {days.map((day, i) => {
                    const entries = hourly.data.filter(
                      (hour) => kstDate(forecastTime(hour.dateTime)) === day,
                    );
                    const target = Date.parse(`${day}T21:00:00+09:00`);
                    const representative = [...entries].sort(
                      (a, b) =>
                        Math.abs(forecastTime(a.dateTime) - target) -
                        Math.abs(forecastTime(b.dateTime) - target),
                    )[0];
                    return (
                      <article key={day}>
                        <h3>{["오늘", "내일", "모레"][i]}</h3>
                        <small>{day.slice(5).replace("-", ".")}</small>
                        <span className={styles.dailyIcon} aria-hidden="true">
                          {weatherIcon(representative?.weatherCode)}
                        </span>
                        <strong>{displayValue(representative?.temperature, "°")}</strong>
                        <p>{representative?.weatherDescription ?? "예보 없음"}</p>
                        <small>강수 {displayValue(representative?.precipProbability, "%")}</small>
                        <small>
                          {representative ? `${representative.dateTime.slice(11, 16)} 예보` : "—"}
                        </small>
                        <span className={styles.unavailable}>지수 미제공</span>
                      </article>
                    );
                  })}
                </div>
              )}
              <button className={styles.fullButton} onClick={() => setExpanded(!expanded)}>
                {expanded ? "오늘 밤 예보로 돌아가기" : "3일 시간별 예보 펼치기"} ›
              </button>
            </div>
          </section>
        </div>

        <div className={styles.twoColumns}>
          <section className={styles.panel} aria-labelledby="ranking-title">
            <div className={styles.sectionHeading}>
              <h2 id="ranking-title">
                관측지 비교 <small>별 보기 좋은 캠핑장</small>
              </h2>
            </div>
            <div className={styles.filters}>
              <label>
                지역{" "}
                <select
                  aria-label="지역"
                  value={region}
                  onChange={(e) => {
                    setRegion(e.target.value);
                    setRankingPage(0);
                  }}
                >
                  <option value="">전국</option>
                  {Array.from(new Set(sites.map((site) => site.doNm).filter(Boolean)))
                    .sort()
                    .map((name) => (
                      <option key={name}>{name}</option>
                    ))}
                </select>
              </label>
              <span>전국 상위 50개 결과 내 필터</span>
            </div>
            <QueryStatus query={top} label="관측지 순위" />
            {top.data && (
              <>
                <div
                  className={styles.tableScroll}
                  tabIndex={0}
                  role="region"
                  aria-label="추천 관측지 순위 표"
                >
                  <table className={styles.rankingTable}>
                    <thead>
                      <tr>
                        <th scope="col">순위</th>
                        <th scope="col">관측지</th>
                        <th scope="col">지수</th>
                        <th scope="col">등급</th>
                        <th scope="col">저장</th>
                      </tr>
                    </thead>
                    <tbody>
                      {filtered.slice(rankingPage * 5, rankingPage * 5 + 5).map((site) => (
                        <tr key={site.campingId}>
                          <td>
                            <span className={site.rank <= 3 ? styles.medal : ""}>{site.rank}</span>
                          </td>
                          <td>
                            <button
                              className={styles.siteButton}
                              disabled={!validCoordinates(site.lat, site.lng)}
                              onClick={() => selectSite(site)}
                            >
                              {site.name}
                              <small>
                                {site.doNm} {site.sigunguNm}
                              </small>
                            </button>
                          </td>
                          <td>
                            <strong style={{ color: scoreColor(site.totalScore) }}>
                              {displayValue(site.totalScore)}
                            </strong>
                          </td>
                          <td>{site.grade}</td>
                          <td>
                            <button
                              className={styles.bookmark}
                              aria-label={`${site.name} 즐겨찾기`}
                              aria-pressed={favorites.includes(site.campingId)}
                              onClick={() =>
                                saveFavorites(
                                  favorites.includes(site.campingId)
                                    ? favorites.filter((id) => id !== site.campingId)
                                    : [...favorites, site.campingId],
                                )
                              }
                            >
                              {favorites.includes(site.campingId) ? "★" : "☆"}
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
                {!filtered.length && (
                  <p className={styles.notice}>조건에 맞는 관측지가 없습니다.</p>
                )}
                {filtered.length > 5 && (
                  <div className={styles.pagination}>
                    <button
                      disabled={rankingPage === 0}
                      onClick={() => setRankingPage((page) => page - 1)}
                    >
                      이전
                    </button>
                    <span>
                      {rankingPage + 1} / {Math.ceil(filtered.length / 5)}
                    </span>
                    <button
                      disabled={(rankingPage + 1) * 5 >= filtered.length}
                      onClick={() => setRankingPage((page) => page + 1)}
                    >
                      다음
                    </button>
                  </div>
                )}
              </>
            )}
            {storageError && <p role="alert">{storageError}</p>}
          </section>
          <section className={`${styles.panel} ${styles.mapPanel}`} aria-label="추천 관측지 지도">
            <QueryStatus query={top} label="지도 관측지" />
            <ObservationMap sites={sites} location={location} onSelect={selectSite} />
          </section>
        </div>
        <section className={`${styles.panel} ${styles.comparisonPanel}`} aria-labelledby="comparison-title">
            <div className={styles.sectionHeading}>
              <h2 id="comparison-title">주요 관측지 별 보기 지수 비교</h2>
            </div>
            <QueryStatus query={top} label="비교 관측지" />
            <div
              className={styles.comparison}
              tabIndex={0}
              role="region"
              aria-label="관측지 비교 카드"
            >
              <article className={`${styles.compareCard} ${styles.selectedCard}`}>
                <span className={styles.eyebrow}>선택 위치</span>
                <h3>{location.name}</h3>
                <span className={styles.dailyIcon}>☾</span>
                <strong>{displayValue(index.data?.totalScore)}</strong>
                <p style={{ color: scoreColor(index.data?.totalScore) }}>
                  {index.data?.grade ?? "—"}
                </p>
                <small>습도 {displayValue(current.data?.humidity, "%")}</small>
              </article>
              {sites.slice(0, 4).map((site) => (
                <article className={styles.compareCard} key={site.campingId}>
                  <span className={styles.eyebrow}>
                    {site.doNm} {site.sigunguNm}
                  </span>
                  <h3>{site.name}</h3>
                  <span className={styles.dailyIcon}>✧</span>
                  <strong>{displayValue(site.totalScore)}</strong>
                  <p style={{ color: scoreColor(site.totalScore) }}>{site.grade}</p>
                  <button
                    disabled={!validCoordinates(site.lat, site.lng)}
                    onClick={() => selectSite(site)}
                  >
                    상세 보기 ›
                  </button>
                </article>
              ))}
            </div>
        </section>
      </div>
    </div>
  );
}
