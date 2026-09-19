"use client";

import Link from "next/link";

import Spinner from "@/components/common/Spinner";
import { displayValue, scoreColor, weatherIcon } from "@/components/star-index/star-index-api";
import { useCurrentWeather, useLightPollution, useMoonToday } from "@/hooks/use-sky";
import { useStarIndex } from "@/hooks/use-star-index";

import styles from "./CampgroundStarIndex.module.scss";

// 아래가 트인 270도 게이지. 중심 (100,100), 반지름 78
const RADIUS = 78;
const SWEEP = 270;
const START_DEG = 225;
const ARC_LENGTH = 2 * Math.PI * RADIUS * (SWEEP / 360);

// 12시를 0도로 두고 시계 방향으로 재는 좌표
function polar(deg: number) {
  const rad = ((deg - 90) * Math.PI) / 180;
  return [100 + RADIUS * Math.cos(rad), 100 + RADIUS * Math.sin(rad)];
}

const [ARC_X1, ARC_Y1] = polar(START_DEG);
const [ARC_X2, ARC_Y2] = polar(START_DEG + SWEEP);
const ARC_PATH = `M ${ARC_X1.toFixed(2)} ${ARC_Y1.toFixed(2)} A ${RADIUS} ${RADIUS} 0 1 1 ${ARC_X2.toFixed(2)} ${ARC_Y2.toFixed(2)}`;

const CAPTION: Record<string, string> = {
  최상: "별 보기 최적의 조건이에요!",
  좋음: "별 보기 좋은 밤이에요.",
  보통: "무난하게 볼 수 있어요.",
  나쁨: "조건이 아쉬운 밤이에요.",
  매우나쁨: "오늘은 별 보기 어려워요.",
};

function ArcGauge({ score, color, id }: { score: number; color: string; id: string }) {
  const ratio = Math.min(100, Math.max(0, score)) / 100;

  return (
    <svg className={styles.arc} viewBox="0 0 200 200" role="img" aria-label={`${score}점`}>
      <defs>
        {/* 채운 구간을 따라 색이 흐르도록 좌하단 → 우하단 방향으로 건다 */}
        <linearGradient id={id} x1="0" y1="1" x2="1" y2="0">
          <stop offset="0%" stopColor={color} />
          <stop offset="100%" stopColor="#7fb7ff" />
        </linearGradient>
      </defs>

      <path d={ARC_PATH} className={styles.arcTrack} />
      <path
        d={ARC_PATH}
        className={styles.arcFill}
        stroke={`url(#${id})`}
        strokeDasharray={`${ARC_LENGTH * ratio} ${ARC_LENGTH}`}
      />
    </svg>
  );
}

type Props = {
  latitude: number | null;
  longitude: number | null;
};

export default function CampgroundStarIndex({ latitude, longitude }: Props) {
  const index = useStarIndex({ latitude, longitude });
  const weather = useCurrentWeather({ latitude, longitude });
  const moon = useMoonToday({ latitude, longitude });
  const light = useLightPollution({ latitude, longitude });

  const hasCoordinates = latitude !== null && longitude !== null;
  const stalled = index.isPending && index.fetchStatus !== "fetching";

  const renderScore = () => {
    if (!hasCoordinates) {
      return <p className={styles.message}>좌표가 없어 계산할 수 없습니다.</p>;
    }

    if (index.isPending && !stalled) {
      return (
        <div className={styles.message}>
          <Spinner label="별 보기 지수를 계산하는 중" />
        </div>
      );
    }

    if (index.isError || stalled || !index.data) {
      return <p className={styles.message}>별 보기 지수를 불러오지 못했습니다.</p>;
    }

    const total = index.data.totalScore;
    const color = scoreColor(total);

    return (
      <div className={styles.gauge}>
        <div className={styles.arcWrap}>
          <ArcGauge score={total} color={color} id="campground-star-arc" />

          <div className={styles.gaugeText}>
            <p className={styles.score}>
              <strong>{displayValue(total)}</strong>
              <span>점</span>
            </p>
            <p className={styles.grade} style={{ color }}>
              {index.data.grade}
            </p>
          </div>
        </div>

        <small className={styles.gaugeNote}>
          {CAPTION[index.data.grade] ?? "이 캠핑장 좌표 기준"}
        </small>
      </div>
    );
  };

  const w = weather.data;
  const m = moon.data;
  const l = light.data;

  return (
    <section className={styles.section} aria-label="오늘 밤 별 보기 지수">
      <div className={styles.header}>
        <h2 className={styles.title}>오늘 밤 별 보기 지수</h2>
        <Link className={styles.moreLink} href="/star-index">
          자세히 보기 <span aria-hidden="true">›</span>
        </Link>
      </div>

      <div className={styles.body}>
        {renderScore()}

        <div className={styles.cards}>
          <article className={styles.card}>
            <p className={styles.cardTitle}>날씨</p>
            <span className={styles.cardIcon} aria-hidden="true">
              {weatherIcon(w?.weatherCode)}
            </span>
            <p className={styles.cardValue}>
              {displayValue(w?.temperature)}
              <span className={styles.cardUnit}>°C</span>
            </p>
            <p className={styles.cardSub}>{w?.weatherDescription ?? "—"}</p>
            <div className={styles.cardRule} />
            <p className={styles.cardFoot}>
              체감 {displayValue(w?.feelsLike, "°C")} · 습도 {displayValue(w?.humidity, "%")}
            </p>
            <p className={styles.cardFoot}>
              {w?.windDirection ?? "바람"} {displayValue(w?.windSpeed, " m/s")}
            </p>
          </article>

          <article className={styles.card}>
            <p className={styles.cardTitle}>달 밝기</p>
            <span className={styles.cardIcon} aria-hidden="true">
              {m?.phaseEmoji ?? "☾"}
            </span>
            <p className={styles.cardValue}>
              {displayValue(m?.illumination)}
              <span className={styles.cardUnit}>%</span>
            </p>
            <p className={styles.cardSub}>{m?.phaseName ?? "—"}</p>
            <div className={styles.cardRule} />
            <p className={styles.cardFoot}>월령 {displayValue(m?.moonAge, "일")}</p>
            <p className={styles.cardFoot}>달 짐 {m?.moonset ?? "—"}</p>
          </article>

          <article className={styles.card}>
            <p className={styles.cardTitle}>빛 공해</p>
            <span className={styles.cardIcon} aria-hidden="true">
              ◔
            </span>
            <p className={styles.cardValue}>
              {displayValue(l?.bortle)}
              <span className={styles.cardUnit}>등급</span>
            </p>
            <p className={styles.cardSub}>{l?.bortleDescription ?? "—"}</p>
            <div className={styles.cardRule} />
            <p className={styles.cardFoot}>SQM {displayValue(l?.mpsas)}</p>
            <p className={styles.cardFoot}>낮을수록 어두운 하늘</p>
          </article>
        </div>
      </div>
    </section>
  );
}
