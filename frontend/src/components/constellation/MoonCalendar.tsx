"use client";

import { useMemo } from "react";

import Spinner from "@/components/common/Spinner";
import { useMoonInfo } from "@/hooks/use-moon";

import styles from "./MoonCalendar.module.scss";

export default function MoonCalendar() {
  const params = useMemo(
    () => ({
      lat: 37.5665,
      lng: 126.978,
      start: "2026-07-18",
      end: "2026-07-24",
    }),
    [],
  );

  const { data, isLoading, isError, error } = useMoonInfo(params);

  const items = Array.isArray(data)
    ? data
    : data?.items ?? [];

  return (
    <section className={styles.container}>
      <h3>달 위상·출몰시각</h3>

      {isLoading && <Spinner label="" />}
      {isError && <p>데이터를 불러오지 못했습니다. {error instanceof Error ? error.message : ""}</p>}

      {!isLoading && !isError && items.length === 0 && <p>표시할 데이터가 없습니다.</p>}

      <ul>
        {items.map((item, index) => (
          <li key={`${item.date}-${index}`}>
            <strong>{item.date}</strong> / {item.phase} / 일출 {item.riseTime ?? "-"} / 일몰 {item.setTime ?? "-"}
          </li>
        ))}
      </ul>
    </section>
  );
}
