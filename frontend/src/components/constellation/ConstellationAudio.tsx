"use client";

import Spinner from "@/components/common/Spinner";
import { useConstellationDetail } from "@/hooks/use-constellation-detail";

import styles from "./ConstellationAudio.module.scss";

import type { ConstellationItem } from "@/api/constellations";

type ConstellationAudioProps = {
  constellation: ConstellationItem | null;
};

const TITLE = "선택한 별자리";
const EMPTY_MESSAGE =
  "별자리 카드를 선택하면 상세 설명과 오디오 가이드를 보여드려요.";
const LOAD_ERROR = "별자리 상세 정보를 불러오지 못했습니다.";
const NO_AUDIO_MESSAGE = "아직 준비된 오디오 가이드가 없습니다.";

const SEASON_LABELS: Record<string, string> = {
  SPRING: "봄",
  SUMMER: "여름",
  AUTUMN: "가을",
  FALL: "가을",
  WINTER: "겨울",
  ALL_YEAR: "사계절",
};

function formatSeason(season: string | null) {
  if (!season) {
    return "계절 정보 없음";
  }

  return SEASON_LABELS[season] ?? season;
}

function formatMonths(months: number[]) {
  if (months.length === 0) {
    return "추천 관측 월 정보 없음";
  }

  return months.map((month) => `${month}월`).join(", ");
}

export default function ConstellationAudio({
  constellation,
}: ConstellationAudioProps) {
  const { data: detail, isLoading, isError, error } = useConstellationDetail(
    constellation?.code,
  );
  const displayData = detail ?? constellation;

  return (
    <section className={styles.section}>
      <div className={styles.header}>
        <span className={styles.eyebrow}>{TITLE}</span>
        <h3 className={styles.title}>
          {displayData?.koreanName ?? "별자리 오디오"}
        </h3>
      </div>

      {!constellation && <p className={styles.empty}>{EMPTY_MESSAGE}</p>}

      {constellation && isLoading && <Spinner label="" />}

      {constellation && isError && (
        <p className={styles.error}>
          {LOAD_ERROR} {error instanceof Error ? error.message : ""}
        </p>
      )}

      {constellation && !isLoading && !isError && displayData && (
        <>
          <div className={styles.summary}>
            <div className={styles.nameGroup}>
              <strong className={styles.name}>{displayData.englishName}</strong>
              <span className={styles.latinName}>
                {detail?.latinName ?? displayData.englishName} · {displayData.code}
              </span>
            </div>

            <div className={styles.metaGrid}>
              <div className={styles.metaItem}>
                <span>관측 적기</span>
                <strong>{formatSeason(displayData.bestSeason)}</strong>
              </div>
              <div className={styles.metaItem}>
                <span>추천 월</span>
                <strong>{formatMonths(displayData.bestMonths)}</strong>
              </div>
            </div>
          </div>

          {detail?.descriptionKo && (
            <p className={styles.description}>{detail.descriptionKo}</p>
          )}

          {detail?.observationTipKo && (
            <div className={styles.tipBox}>
              <span>관측 팁</span>
              <p>{detail.observationTipKo}</p>
            </div>
          )}

          <div className={styles.audioBox}>
            <span className={styles.audioLabel}>
              오디오 가이드
            </span>
            {detail?.audioUrl ? (
              <audio className={styles.audio} controls src={detail.audioUrl}>
                {NO_AUDIO_MESSAGE}
              </audio>
            ) : (
              <p className={styles.noAudio}>{NO_AUDIO_MESSAGE}</p>
            )}
          </div>
        </>
      )}
    </section>
  );
}
