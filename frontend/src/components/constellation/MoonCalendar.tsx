"use client";

import { useMemo } from "react";

import Spinner from "@/components/common/Spinner";
import { useLocation } from "@/hooks/use-location";
import { useMoonInfo } from "@/hooks/use-moon";

import styles from "./MoonCalendar.module.scss";

const TITLE = "달 밝기 캘린더";
const DESCRIPTION = "이번 달, 달의 모양과 밝기 변화를 확인해 보세요.";
const LOAD_ERROR = "데이터를 불러오지 못했습니다.";
const EMPTY_MESSAGE = "표시할 데이터가 없습니다.";

type MoonCalendarItem = {
  astronomicalTwilightEvening: string | null;
  date: string;
  illumination: number;
  moonAge: number;
  moonrise: string | null;
  moonset: string | null;
  moontransit: string | null;
  phaseEmoji: string;
  phaseName: string;
  weekday: string;
};

type MoonCalendarResponse =
  | MoonCalendarItem[]
  | {
      calendar?: MoonCalendarItem[];
      items?: MoonCalendarItem[];
    };

function formatDate(date: Date) {
  const year = date.getFullYear();
  const month = `${date.getMonth() + 1}`.padStart(2, "0");
  const day = `${date.getDate()}`.padStart(2, "0");

  return `${year}-${month}-${day}`;
}

function formatMonthDay(date: string) {
  const [, month, day] = date.split("-");

  return `${month}.${day}`;
}

export default function MoonCalendar() {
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
  const moonData = data as MoonCalendarResponse | undefined;

  const calendar = Array.isArray(moonData)
    ? moonData
    : (moonData?.calendar ?? moonData?.items ?? []);
  const moonCards = calendar.slice(0, 14);
  const todayMoon = moonCards[0];

  const detailItems = todayMoon
    ? [
        {
          icon: "◐",
          label: "달의 나이",
          value: `${todayMoon.moonAge}일`,
        },
        {
          icon: "↗",
          label: "달 뜨는 시간",
          value: todayMoon.moonrise ?? "-",
        },
        {
          icon: "↘",
          label: "달 지는 시간",
          value: todayMoon.moonset ?? "-",
        },
        {
          icon: "✦",
          label: "하늘이 어두워지는 시간",
          value: todayMoon.astronomicalTwilightEvening ?? "-",
        },
        {
          icon: "⌃",
          label: "달이 가장 높은 시간",
          value: todayMoon.moontransit ?? "-",
        },
      ]
    : [];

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

      {!isLoading && !isError && moonCards.length === 0 && (
        <p className={styles.empty}>{EMPTY_MESSAGE}</p>
      )}

      {!isLoading && !isError && moonCards.length > 0 && (
        <>
          <div className={styles.cardList}>
            {moonCards.map((item) => (
              <div className={styles.moonCard} key={item.date}>
                <span className={styles.weekday}>{item.weekday}</span>
                <strong className={styles.date}>{formatMonthDay(item.date)}</strong>
                <span aria-label={item.phaseName} className={styles.moonEmoji}>
                  {item.phaseEmoji}
                </span>
                <span className={styles.illumination}>{item.illumination}%</span>
              </div>
            ))}
          </div>

          <div className={styles.detailList}>
            {detailItems.map((item) => (
              <div className={styles.detailCard} key={item.label}>
                <span aria-hidden="true" className={styles.detailIcon}>
                  {item.icon}
                </span>
                <span className={styles.detailText}>
                  <span className={styles.detailLabel}>{item.label}</span>
                  <strong className={styles.detailValue}>{item.value}</strong>
                </span>
              </div>
            ))}
          </div>
        </>
      )}
    </section>
  );
}
