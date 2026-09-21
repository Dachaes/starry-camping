"use client";

import { useEffect, useState } from "react";

import Spinner from "@/components/common/Spinner";
import searchStyles from "@/components/layout/Header.module.scss";
import { useConstellations } from "@/hooks/use-constellations";

import styles from "./Constellations.module.scss";

import type { ConstellationItem } from "@/api/constellations";

const TITLE = "별자리 도감";
const DESCRIPTION = "계절별로 관측하기 좋은 별자리를 한눈에 살펴보세요.";
const LOAD_ERROR = "별자리 도감을 불러오지 못했습니다.";
const EMPTY_MESSAGE = "표시할 별자리가 없습니다.";
const DEFAULT_CONSTELLATION_CODE = "AND";

const SEASON_LABELS: Record<string, string> = {
  SPRING: "봄",
  SUMMER: "여름",
  AUTUMN: "가을",
  FALL: "가을",
  WINTER: "겨울",
};

function formatSeason(season: string | null) {
  if (!season) {
    return "계절 정보 없음";
  }

  return SEASON_LABELS[season] ?? season;
}

function formatMonths(months: number[]) {
  if (months.length === 0) {
    return "";
  }

  return months.map((month) => `${month}월`).join(", ");
}

type ConstellationsProps = {
  selectedCode?: string | null;
  onSelect?: (constellation: ConstellationItem) => void;
};

export default function Constellations({ selectedCode = null, onSelect }: ConstellationsProps) {
  const { data = [], isLoading, isError, error } = useConstellations();
  const [searchInput, setSearchInput] = useState("");
  const [keyword, setKeyword] = useState("");
  const normalizedKeyword = keyword.replace(/\s+/g, "").toLowerCase();
  const filteredConstellations = data.filter((constellation) =>
    [constellation.koreanName, constellation.englishName, constellation.code].some((value) =>
      value.replace(/\s+/g, "").toLowerCase().includes(normalizedKeyword),
    ),
  );

  useEffect(() => {
    if (selectedCode || data.length === 0) {
      return;
    }

    const defaultConstellation = data.find(
      (constellation) =>
        constellation.code === DEFAULT_CONSTELLATION_CODE ||
        constellation.koreanName.includes("안드로메다") ||
        constellation.englishName.toLowerCase() === "andromeda",
    );

    if (defaultConstellation) {
      onSelect?.(defaultConstellation);
    }
  }, [data, onSelect, selectedCode]);

  return (
    <section className={styles.section}>
      <div className={styles.header}>
        <h3 className={styles.title}>{TITLE}</h3>
        <p className={styles.description}>{DESCRIPTION}</p>
      </div>

      <form
        className={styles.searchForm}
        role="search"
        aria-label="별자리 도감 검색"
        onSubmit={(event) => {
          event.preventDefault();
          setKeyword(searchInput.trim());
        }}
      >
        <label className={searchStyles.searchLabel} htmlFor="constellation-search">
          별자리 이름 또는 약어 검색
        </label>
        <input
          id="constellation-search"
          type="search"
          className={searchStyles.searchInput}
          placeholder="별자리 검색"
          value={searchInput}
          onChange={(event) => {
            setSearchInput(event.target.value);
            if (!event.target.value.trim()) setKeyword("");
          }}
        />
        <button className={searchStyles.searchButton} type="submit">
          검색
        </button>
      </form>

      {isLoading && <Spinner label="" />}
      {isError && (
        <p className={styles.error}>
          {LOAD_ERROR} {error instanceof Error ? error.message : ""}
        </p>
      )}

      {!isLoading && !isError && filteredConstellations.length === 0 && (
        <p className={styles.empty} role="status">
          {data.length === 0 ? EMPTY_MESSAGE : "검색 결과가 없습니다. 다른 이름으로 검색해 주세요."}
        </p>
      )}

      {!isLoading && !isError && filteredConstellations.length > 0 && (
        <div className={styles.cardList} aria-label={TITLE}>
          {filteredConstellations.map((constellation) => (
            <button
              className={`${styles.card} ${
                selectedCode === constellation.code ? styles.selectedCard : ""
              }`}
              key={constellation.code}
              type="button"
              aria-pressed={selectedCode === constellation.code}
              onClick={() => onSelect?.(constellation)}
            >
              <div className={styles.cardTop}>
                <span className={styles.code}>{constellation.code}</span>
                {constellation.featured && <span className={styles.badge}>추천</span>}
              </div>

              <div className={styles.nameGroup}>
                <h4 className={styles.koreanName}>{constellation.koreanName}</h4>
                <p className={styles.englishName}>{constellation.englishName}</p>
              </div>

              <p className={styles.season}>
                <strong>{formatSeason(constellation.bestSeason)}</strong>
                {formatMonths(constellation.bestMonths) && (
                  <span>{formatMonths(constellation.bestMonths)}</span>
                )}
              </p>
            </button>
          ))}
        </div>
      )}
    </section>
  );
}
