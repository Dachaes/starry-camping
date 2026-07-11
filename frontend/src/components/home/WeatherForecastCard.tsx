import styles from "@/app/page.module.scss";

import type { WeatherHour } from "@/components/home/home-data";

type WeatherForecastCardProps = {
  hours: WeatherHour[];
};

export default function WeatherForecastCard({ hours }: WeatherForecastCardProps) {
  return (
    <article className={`${styles.card} ${styles.forecastCard}`}>
      <div className={styles.cardHeader}>
        <div>
          <p className={styles.sectionLabel}>별 보기 날씨 예보</p>
          <h2>가평군 상면</h2>
        </div>
        <span>더보기</span>
      </div>

      <div className={styles.forecastBody}>
        <div className={styles.currentWeather}>
          <div className={styles.moonIcon} />
          <div>
            <strong>16°C</strong>
            <p>맑음</p>
            <span>체감 15°C · 습도 56% · 북동 2.1m/s</span>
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
