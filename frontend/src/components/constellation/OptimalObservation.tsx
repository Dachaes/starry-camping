"use client";

import { useMemo } from "react";

import Spinner from "@/components/common/Spinner";
import { useLocation } from "@/hooks/use-location";
import { useMoonInfo } from "@/hooks/use-moon";

import styles from "./OptimalObservation.module.scss";

const TITLE = "최적 관측 시간";
const DESCRIPTION = "오늘 밤 별을 보기 좋은 시간대를 확인해 보세요.";
const OBSERVATION_TIME = "21:00 ~ 02:00";
const LOAD_ERROR = "달 위치 데이터를 불러오지 못했습니다.";

type MoonTransitItem = {
  moontransit: string | null;
};

type MoonTransitResponse =
  | MoonTransitItem[]
  | {
      calendar?: MoonTransitItem[];
      items?: MoonTransitItem[];
    };

function formatDate(date: Date) {
  const year = date.getFullYear();
  const month = `${date.getMonth() + 1}`.padStart(2, "0");
  const day = `${date.getDate()}`.padStart(2, "0");

  return `${year}-${month}-${day}`;
}

export default function OptimalObservation() {
  const { latitude, longitude } = useLocation();

  const params = useMemo(() => {
    const endDate = new Date();
    endDate.setDate(endDate.getDate() + 14);

    return {
      lat: latitude ?? undefined,
      lng: longitude ?? undefined,
      end: formatDate(endDate),
    };
  }, [latitude, longitude]);

  const { data, isLoading, isError, error } = useMoonInfo(params);
  const moonData = data as MoonTransitResponse | undefined;
  const moonItems = Array.isArray(moonData)
    ? moonData
    : (moonData?.calendar ?? moonData?.items ?? []);
  const moonTransit = moonItems[0]?.moontransit ?? "-";

  return (
    <section className={styles.section}>
      <div className={styles.header}>
        <h3 className={styles.title}>{TITLE}</h3>
        <p className={styles.description}>{DESCRIPTION}</p>
      </div>

      <div className={styles.cardList}>
        <div className={styles.timeCard}>
          <span aria-hidden="true" className={styles.cardIcon}>
            ★
          </span>
          <div className={styles.cardText}>
            <span className={styles.cardLabel}>추천 시간</span>
            <strong className={styles.cardValue}>{OBSERVATION_TIME}</strong>
            <span className={styles.cardDescription}>
              달이 가장 높은 시간:{" "}
              {isLoading ? (
                <Spinner label="" size={16} />
              ) : (
                <>
                  {isError ? LOAD_ERROR : moonTransit}
                  {isError && error instanceof Error ? ` ${error.message}` : ""}
                </>
              )}
            </span>
          </div>
        </div>

        <div className={styles.timeCard}>
          <span aria-hidden="true" className={styles.cardIcon}>
            ☾
          </span>
          <div className={styles.cardText}>
            <span className={styles.cardLabel}>시간 관측 팁</span>
            <ul className={styles.tipList}>
              <li>달이 뜨기 전이나 달이 진 뒤의 시간대를 활용하기</li>
              <li>달이 가장 높은 시간 전후에는 어두운 별 관측을 피하기</li>
              <li>관측 전 20분 정도 눈이 어둠에 적응하도록 기다리기</li>
            </ul>
          </div>
        </div>
      </div>
    </section>
  );
}
