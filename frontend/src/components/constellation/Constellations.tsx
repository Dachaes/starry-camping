"use client";

import Spinner from "@/components/common/Spinner";
import { useConstellations } from "@/hooks/use-constellations";

import styles from "./Constellations.module.scss";

const TITLE = "\uBCC4\uC790\uB9AC \uB3C4\uAC10";
const DESCRIPTION =
  "\uACC4\uC808\uBCC4\uB85C \uAD00\uCE21\uD558\uAE30 \uC88B\uC740 \uBCC4\uC790\uB9AC\uB97C \uD55C\uB208\uC5D0 \uC0B4\uD3B4\uBCF4\uC138\uC694.";
const LOAD_ERROR =
  "\uBCC4\uC790\uB9AC \uB3C4\uAC10\uC744 \uBD88\uB7EC\uC624\uC9C0 \uBABB\uD588\uC2B5\uB2C8\uB2E4.";
const EMPTY_MESSAGE = "\uD45C\uC2DC\uD560 \uBCC4\uC790\uB9AC\uAC00 \uC5C6\uC2B5\uB2C8\uB2E4.";

const SEASON_LABELS: Record<string, string> = {
  SPRING: "\uBD04",
  SUMMER: "\uC5EC\uB984",
  AUTUMN: "\uAC00\uC744",
  FALL: "\uAC00\uC744",
  WINTER: "\uACA8\uC6B8",
};

function formatSeason(season: string | null) {
  if (!season) {
    return "\uACC4\uC808 \uC815\uBCF4 \uC5C6\uC74C";
  }

  return SEASON_LABELS[season] ?? season;
}

function formatMonths(months: number[]) {
  if (months.length === 0) {
    return "";
  }

  return months.map((month) => `${month}\uC6D4`).join(", ");
}

export default function Constellations() {
  const { data = [], isLoading, isError, error } = useConstellations();

  return (
    <section className={styles.section}>
      <div className={styles.header}>
        <h3 className={styles.title}>{TITLE}</h3>
        <p className={styles.description}>{DESCRIPTION}</p>
      </div>

      {isLoading && <Spinner label="" />}
      {isError && (
        <p className={styles.error}>
          {LOAD_ERROR} {error instanceof Error ? error.message : ""}
        </p>
      )}

      {!isLoading && !isError && data.length === 0 && (
        <p className={styles.empty}>{EMPTY_MESSAGE}</p>
      )}

      {!isLoading && !isError && data.length > 0 && (
        <div className={styles.cardList} aria-label={TITLE}>
          {data.map((constellation) => (
            <article className={styles.card} key={constellation.code}>
              <div className={styles.cardTop}>
                <span className={styles.code}>{constellation.code}</span>
                {constellation.featured && (
                  <span className={styles.badge}>{"\uCD94\uCC9C"}</span>
                )}
              </div>

              <div className={styles.nameGroup}>
                <h4 className={styles.koreanName}>
                  {constellation.koreanName}
                </h4>
                <p className={styles.englishName}>
                  {constellation.englishName}
                </p>
              </div>

              <p className={styles.season}>
                <strong>{formatSeason(constellation.bestSeason)}</strong>
                {formatMonths(constellation.bestMonths) && (
                  <span>{formatMonths(constellation.bestMonths)}</span>
                )}
              </p>
            </article>
          ))}
        </div>
      )}
    </section>
  );
}
