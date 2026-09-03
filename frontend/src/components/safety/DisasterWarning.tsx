"use client";

import Spinner from "@/components/common/Spinner";
import { useLocation } from "@/hooks/use-location";
import { useSafetyAlerts } from "@/hooks/use-safety";

import styles from "./DisasterWarning.module.scss";

import type { AlertLevel, SafetyAlert } from "@/api/safety";

// 심각한 것부터 위에 오도록 정렬할 때 쓰는 순서입니다.
const LEVEL_ORDER: Record<AlertLevel, number> = {
  DANGER: 0,
  WARNING: 1,
  CAUTION: 2,
  INFO: 3,
};

const CATEGORY_LABEL: Record<SafetyAlert["category"], string> = {
  WEATHER: "기상특보",
  EARTHQUAKE: "지진",
  FOREST_FIRE: "산불",
};

/**
 * 기상청 특보 목록에는 "발표" 건과 "해제" 건이 함께 들어옵니다.
 * 이미 풀린 특보를 발효 중인 것처럼 보여주면 안 되므로 요약문으로 구분합니다.
 * (예: "[특보] 제09-3호 : ... / 폭염주의보 해제 (*)")
 */
function isCancelled(alert: SafetyAlert) {
  return (alert.summary ?? "").includes("해제");
}

/**
 * 발표 시각을 읽기 좋은 형태로 바꿉니다.
 * 출처마다 형식이 달라(기상청 20260831024920, 산림청 2026-09-03 17)
 * 알아볼 수 있는 형식만 변환하고 나머지는 원문을 그대로 보여줍니다.
 */
function formatAnnouncedAt(value: string | null) {
  if (!value) {
    return null;
  }

  const digits = value.replace(/\D/g, "");

  if (digits.length >= 10) {
    const year = digits.slice(0, 4);
    const month = digits.slice(4, 6);
    const day = digits.slice(6, 8);
    const hour = digits.slice(8, 10);
    const minute = digits.slice(10, 12);

    return `${year}.${month}.${day} ${hour}시${minute ? ` ${minute}분` : ""}`;
  }

  return value;
}

export default function DisasterWarning() {
  const { latitude, longitude, status: locationStatus, error: locationError } = useLocation();
  const { data, isPending, isError, error } = useSafetyAlerts({ latitude, longitude });

  const isWaitingForLocation = latitude === null || longitude === null;

  // 발효 중인 것을 먼저, 그중에서도 심각한 것을 위에 둡니다.
  // 해제된 특보는 참고용이라 맨 아래로 내립니다. (원본 배열은 건드리지 않습니다)
  const alerts = [...(data ?? [])].sort((a, b) => {
    const cancelledDiff = Number(isCancelled(a)) - Number(isCancelled(b));

    if (cancelledDiff !== 0) {
      return cancelledDiff;
    }

    return LEVEL_ORDER[a.level] - LEVEL_ORDER[b.level];
  });

  const renderBody = () => {
    if (locationStatus === "error" || locationStatus === "unsupported") {
      return (
        <p className={styles.message}>
          {locationError ?? "위치를 확인할 수 없어 재난 정보를 불러오지 못했습니다."}
        </p>
      );
    }

    if (isWaitingForLocation || isPending) {
      return (
        <div className={styles.message}>
          <Spinner label="재난·기상 정보를 확인하고 있어요" />
        </div>
      );
    }

    if (isError) {
      return (
        <p className={styles.message}>
          {error instanceof Error ? error.message : "재난·기상 정보를 불러오지 못했습니다."}
        </p>
      );
    }

    if (alerts.length === 0) {
      return <p className={styles.message}>현재 발효 중인 특보가 없습니다.</p>;
    }

    return (
      <ul className={styles.list}>
        {alerts.map((alert) => {
          const announcedAt = formatAnnouncedAt(alert.announcedAt);
          const cancelled = isCancelled(alert);

          return (
            <li
              key={`${alert.category}-${alert.title}-${alert.announcedAt}`}
              className={`${styles.card} ${
                cancelled ? styles.cancelled : styles[alert.level.toLowerCase()]
              }`}
            >
              <div className={styles.cardHead}>
                <span className={styles.icon} aria-hidden="true">
                  {alert.icon ?? "⚠️"}
                </span>
                <div className={styles.headText}>
                  <p className={styles.category}>{CATEGORY_LABEL[alert.category]}</p>
                  <p className={styles.title}>{alert.title}</p>
                </div>
                {cancelled ? (
                  <span className={styles.badge}>해제</span>
                ) : alert.levelLabel ? (
                  <span className={styles.badge}>{alert.levelLabel}</span>
                ) : null}
              </div>

              {alert.summary ? <p className={styles.summary}>{alert.summary}</p> : null}

              <p className={styles.meta}>
                {alert.region ? <span>{alert.region}</span> : null}
                {announcedAt ? <span>{announcedAt}</span> : null}
                {alert.source ? <span>{alert.source}</span> : null}
              </p>
            </li>
          );
        })}
      </ul>
    );
  };

  return (
    <section className={styles.section} aria-label="재난 및 기상 특보">
      <div className={styles.header}>
        <h2 className={styles.sectionTitle}>재난 및 기상 특보</h2>
        <p className={styles.hint}>현재 위치를 기준 기상특보·지진·산불 정보</p>
      </div>

      {renderBody()}
    </section>
  );
}
