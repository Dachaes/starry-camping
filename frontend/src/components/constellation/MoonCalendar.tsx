"use client";

import { useMemo } from "react";

import Spinner from "@/components/common/Spinner";
import { useLocation } from "@/hooks/use-location";
import { useMoonInfo } from "@/hooks/use-moon";

import styles from "./MoonCalendar.module.scss";

const TITLE = "\uB2EC \uBC1D\uAE30 \uCE98\uB9B0\uB354";
const DESCRIPTION =
  "\uC774\uBC88 \uB2EC, \uB2EC\uC758 \uBAA8\uC591\uACFC \uBC1D\uAE30 \uBCC0\uD654\uB97C \uD655\uC778\uD574 \uBCF4\uC138\uC694.";
const LOAD_ERROR =
  "\uB370\uC774\uD130\uB97C \uBD88\uB7EC\uC624\uC9C0 \uBABB\uD588\uC2B5\uB2C8\uB2E4.";
const EMPTY_MESSAGE = "\uD45C\uC2DC\uD560 \uB370\uC774\uD130\uAC00 \uC5C6\uC2B5\uB2C8\uB2E4.";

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
          icon: "\u25D0",
          label: "\uB2EC\uC758 \uB098\uC774",
          value: `${todayMoon.moonAge}\uC77C`,
        },
        {
          icon: "\u2197",
          label: "\uB2EC \uB728\uB294 \uC2DC\uAC04",
          value: todayMoon.moonrise ?? "-",
        },
        {
          icon: "\u2198",
          label: "\uB2EC \uC9C0\uB294 \uC2DC\uAC04",
          value: todayMoon.moonset ?? "-",
        },
        {
          icon: "\u2726",
          label: "\uD558\uB298\uC774 \uC5B4\uB450\uC6CC\uC9C0\uB294 \uC2DC\uAC04",
          value: todayMoon.astronomicalTwilightEvening ?? "-",
        },
        {
          icon: "\u2303",
          label: "\uB2EC\uC774 \uAC00\uC7A5 \uB192\uC740 \uC2DC\uAC04",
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
