"use client";

import { useEffect, useState } from "react";

import { getHourlyWeather, type WeatherItem } from "@/api/weather";
import styles from "@/app/home/page.module.scss";
import { useLocation } from "@/hooks/use-location";
import { useLocationStore } from "@/stores/use-location-store";

type WeatherHour = {
  time: string;
  temp: string;
  rain: string;
};

export default function WeatherForecastCard() {
  const { latitude, longitude } = useLocation();
  const sigungu = useLocationStore((state) => state.sigungu);
  const eupmyeondong = useLocationStore((state) => state.eupmyeondong);
  const regionError = useLocationStore((state) => state.regionError);

  const [weather, setWeather] = useState<WeatherItem[]>([]);
  const [isLoading, setIsLoading] = useState(false);

  useEffect(() => {
    if (latitude === null || longitude === null) return;

    const fetchWeather = async () => {
      try {
        setIsLoading(true);

        const data = await getHourlyWeather(latitude, longitude, 1);

        // console.log("[weather] 조회 성공", data);

        setWeather(data);
      } catch {
        // console.error("[weather] 조회 실패", error);
      } finally {
        setIsLoading(false);
      }
    };

    fetchWeather();
  }, [latitude, longitude]);

  const hours: WeatherHour[] = weather
    .filter((item) => new Date(item.dateTime) >= new Date())
    .slice(0, 6)
    .map((item) => ({
      time: formatHour(item.dateTime),
      temp: `${item.temperature}°`,
      rain: `${item.precipProbability}%`,
    }));
  function getRegionName(sigungu: string | null, eupmyeondong: string | null) {
    if (regionError) return "지역명을 불러오지 못했어요.";
    if (!sigungu) return "위치를 확인하고 있어요.";

    if (!eupmyeondong) {
      return sigungu;
    }

    return `${sigungu} ${eupmyeondong}`;
  }
  return (
    <article className={`${styles.card} ${styles.forecastCard}`}>
      <div className={styles.cardHeader}>
        <div>
          <p className={styles.sectionLabel}>별 보기 날씨 예보</p>
          <h2>{getRegionName(sigungu, eupmyeondong)}</h2>
        </div>
        <span>더보기</span>
      </div>

      <div className={styles.forecastBody}>
        <div className={styles.currentWeather}>
          <div className={styles.moonIcon} />
          <div>
            <strong>{isLoading ? "-" : weather[0] ? `${weather[0].temperature}°C` : "-"}</strong>
            <p>{weather[0]?.weatherDescription ?? "불러오는 중..."}</p>
            <span>
              체감 - · 습도 {weather[0]?.humidity ?? "-"}% · {weather[0]?.windDirection ?? "-"}{" "}
              {weather[0]?.windSpeed ?? "-"}m/s
            </span>
          </div>
        </div>

        <div className={styles.hourlyList}>
          {hours.map((hour) => (
            <div key={hour.time}>
              <span>{hour.time}</span>
              <strong>{hour.temp}</strong>
              <small>{hour.rain}</small>
            </div>
          ))}
        </div>
      </div>

      <div className={styles.chartLine} aria-hidden="true">
        {hours.map((hour, index) => (
          <span key={hour.time} style={{ left: `${index * 19}%` }} />
        ))}
      </div>
    </article>
  );
}

function formatHour(dateTime: string) {
  const hour = Number(dateTime.slice(11, 13));

  return `${hour.toString().padStart(2, "0")}시`;
}
