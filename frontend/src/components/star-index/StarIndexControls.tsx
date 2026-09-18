"use client";

import { useQuery } from "@tanstack/react-query";
import { useState, useSyncExternalStore } from "react";

import { getApi, validCoordinates } from "./star-index-api";
import styles from "./StarIndexDashboard.module.scss";

import type { Campsite, Location } from "./star-index-api";

const subscribe = (listener: () => void) => {
  window.addEventListener("storage", listener);
  window.addEventListener("star-index-storage", listener);
  return () => {
    window.removeEventListener("storage", listener);
    window.removeEventListener("star-index-storage", listener);
  };
};

export function useSavedSetting<T>(
  key: string,
  fallback: T,
  validate: (value: unknown) => value is T,
) {
  const [error, setError] = useState("");
  const raw = useSyncExternalStore(
    subscribe,
    () => {
      try {
        return localStorage.getItem(key);
      } catch {
        return null;
      }
    },
    () => null,
  );
  let value = fallback;
  try {
    const parsed: unknown = raw ? JSON.parse(raw) : null;
    if (validate(parsed)) value = parsed;
  } catch {
    /* Use defaults for damaged storage. */
  }
  const save = (next: T) => {
    try {
      localStorage.setItem(key, JSON.stringify(next));
      window.dispatchEvent(new Event("star-index-storage"));
      setError("");
    } catch {
      setError("브라우저 저장 공간을 사용할 수 없어 설정을 저장하지 못했습니다.");
    }
  };
  return [value, save, error] as const;
}

export function LocationPicker({
  onSelect,
  id,
}: {
  onSelect: (location: Location) => void;
  id?: string;
}) {
  const [input, setInput] = useState("");
  const [keyword, setKeyword] = useState("");
  const [page, setPage] = useState(0);
  const [locating, setLocating] = useState(false);
  const [error, setError] = useState("");
  const search = useQuery({
    queryKey: ["star-index", "search", keyword, page],
    enabled: !!keyword,
    retry: 1,
    queryFn: ({ signal }) =>
      getApi<{ content: Campsite[]; totalPages: number }>(
        `campings/search?${new URLSearchParams({ keyword, page: String(page), size: "10" })}`,
        signal,
      ),
  });
  function locate() {
    if (!navigator.geolocation) {
      setError("이 브라우저는 위치 조회를 지원하지 않습니다. 캠핑장을 검색해 주세요.");
      return;
    }
    setLocating(true);
    setError("");
    navigator.geolocation.getCurrentPosition(
      ({ coords }) => {
        setLocating(false);
        onSelect({ name: "기기 위치", lat: coords.latitude, lng: coords.longitude });
      },
      () => {
        setLocating(false);
        setError("위치를 확인할 수 없습니다. 위치 권한을 확인하거나 캠핑장을 검색해 주세요.");
      },
      { timeout: 10000, maximumAge: 60000 },
    );
  }
  return (
    <div id={id} className={styles.locationPicker}>
      <button type="button" onClick={locate} disabled={locating}>
        {locating ? "위치 확인 중…" : "◎ 기기 위치 사용"}
      </button>
      <form
        onSubmit={(event) => {
          event.preventDefault();
          setKeyword(input.trim());
          setPage(0);
        }}
      >
        <label htmlFor="site-search">캠핑장 또는 지역 검색</label>
        <div className={styles.inline}>
          <input
            id="site-search"
            value={input}
            onChange={(event) => setInput(event.target.value)}
            placeholder="예: 가평, 영월"
            maxLength={100}
          />
          <button disabled={!input.trim()}>검색</button>
        </div>
      </form>
      <p role="status">{error || (search.isFetching ? "캠핑장을 찾고 있어요…" : "")}</p>
      {search.isError && (
        <p role="alert">
          검색에 실패했습니다. <button onClick={() => void search.refetch()}>다시 시도</button>
        </p>
      )}
      {search.data && (
        <>
          <ul className={styles.searchResults}>
            {search.data.content.map((site) => (
              <li key={site.id}>
                <button
                  disabled={!validCoordinates(site.mapY, site.mapX)}
                  onClick={() =>
                    onSelect({
                      name: `${site.doNm ?? ""} ${site.sigunguNm ?? ""} · ${site.name}`,
                      lat: site.mapY!,
                      lng: site.mapX!,
                    })
                  }
                >
                  {site.name}
                  <small>
                    {site.doNm} {site.sigunguNm}
                    {!validCoordinates(site.mapY, site.mapX) && " · 위치 정보 없음"}
                  </small>
                </button>
              </li>
            ))}
          </ul>
          {!search.data.content.length && <p>검색 결과가 없습니다.</p>}
          {search.data.totalPages > 1 && (
            <div className={styles.inline}>
              <button disabled={page === 0} onClick={() => setPage(page - 1)}>
                이전
              </button>
              <span>
                {page + 1} / {search.data.totalPages}
              </span>
              <button
                disabled={page + 1 >= search.data.totalPages}
                onClick={() => setPage(page + 1)}
              >
                다음
              </button>
            </div>
          )}
        </>
      )}
    </div>
  );
}

type AlertSettings = {
  enabled: boolean;
  threshold: number;
  start: string;
  end: string;
  channels: string[];
};
const channels = ["앱 푸시", "이메일", "카카오톡", "SMS"];
const defaults: AlertSettings = {
  enabled: false,
  threshold: 80,
  start: "18:00",
  end: "06:00",
  channels: ["앱 푸시"],
};
function isAlertSettings(value: unknown): value is AlertSettings {
  if (!value || typeof value !== "object") return false;
  const v = value as AlertSettings;
  return (
    typeof v.enabled === "boolean" &&
    Number.isInteger(v.threshold) &&
    v.threshold >= 0 &&
    v.threshold <= 100 &&
    typeof v.start === "string" &&
    typeof v.end === "string" &&
    /^([01]\d|2[0-3]):[0-5]\d$/.test(v.start) &&
    /^([01]\d|2[0-3]):[0-5]\d$/.test(v.end) &&
    Array.isArray(v.channels) &&
    v.channels.every((channel) => channels.includes(channel))
  );
}
export function AlertPreferences() {
  const [settings, save, error] = useSavedSetting(
    "star-index:alerts:v1",
    defaults,
    isAlertSettings,
  );
  return (
    <section className={styles.panel} aria-labelledby="alerts-title">
      <div className={styles.sectionHeading}>
        <h2 id="alerts-title">별 보기 지수 알림 설정</h2>
      </div>
      <p className={styles.muted}>원하는 관측 조건을 이 브라우저에 저장하세요.</p>
      <div className={styles.alertFields}>
        <label className={styles.inline}>
          설정 저장{" "}
          <input
            type="checkbox"
            role="switch"
            checked={settings.enabled}
            onChange={(e) => save({ ...settings, enabled: e.target.checked })}
          />
        </label>
        <label>
          별 보기 지수{" "}
          <select
            aria-label="알림 기준 지수"
            value={settings.threshold}
            onChange={(e) => save({ ...settings, threshold: Number(e.target.value) })}
          >
            {[0, 35, 50, 65, 80, 90, 100].map((n) => (
              <option key={n} value={n}>
                {n}점 이상
              </option>
            ))}
          </select>
        </label>
        <div className={styles.inline}>
          <label>
            시작{" "}
            <input
              type="time"
              value={settings.start}
              onChange={(e) => {
                if (e.target.value) save({ ...settings, start: e.target.value });
              }}
            />
          </label>
          <label>
            종료{" "}
            <input
              type="time"
              value={settings.end}
              onChange={(e) => {
                if (e.target.value) save({ ...settings, end: e.target.value });
              }}
            />
          </label>
        </div>
      </div>
      <fieldset className={styles.channels}>
        <legend>희망 알림 채널</legend>
        {channels.map((channel) => (
          <label key={channel}>
            <input
              type="checkbox"
              checked={settings.channels.includes(channel)}
              onChange={(e) =>
                save({
                  ...settings,
                  channels: e.target.checked
                    ? [...settings.channels, channel]
                    : settings.channels.filter((c) => c !== channel),
                })
              }
            />{" "}
            {channel}
          </label>
        ))}
      </fieldset>
      <p className={styles.notice}>ⓘ 설정만 저장되며 실제 알림은 발송되지 않습니다.</p>
      {error && <p role="alert">{error}</p>}
    </section>
  );
}
