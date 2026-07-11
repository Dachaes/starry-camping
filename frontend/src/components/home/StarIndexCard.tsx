import styles from "@/app/page.module.scss";

import type { CSSProperties } from "react";
import type { StarIndexMetric } from "@/components/home/home-data";

type StarIndexCardProps = {
  metrics: StarIndexMetric[];
};

export default function StarIndexCard({ metrics }: StarIndexCardProps) {
  return (
    <article className={`${styles.card} ${styles.starIndexCard}`}>
      <div className={styles.cardHeader}>
        <div>
          <p className={styles.sectionLabel}>실시간 별 보기 지수</p>
          <h2>현재 위치: 경기도 가평군</h2>
        </div>
        <span>업데이트 20:32</span>
      </div>

      <div className={styles.indexBody}>
        <div className={styles.scoreGauge}>
          <div className={styles.gaugeArc}>
            <strong>86</strong>
            <span>점</span>
          </div>
          <p>매우 좋음</p>
          <small>별 보기 최적의 조건이에요.</small>
        </div>

        <div className={styles.indexMetrics}>
          {metrics.map((metric) => (
            <div key={metric.label}>
              <span>{metric.label}</span>
              <strong>{metric.value}</strong>
              <i style={{ "--value": metric.percentage } as CSSProperties} />
            </div>
          ))}
        </div>
      </div>
    </article>
  );
}
