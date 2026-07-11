import styles from "@/app/page.module.scss";

import type { CSSProperties } from "react";
import type { MapMarker } from "@/components/home/home-data";

type LightPollutionMapProps = {
  markers: MapMarker[];
};

export default function LightPollutionMap({ markers }: LightPollutionMapProps) {
  return (
    <article className={`${styles.card} ${styles.lightMapCard}`}>
      <div className={styles.cardHeader}>
        <div>
          <p className={styles.sectionLabel}>빛 공해 지도</p>
          <h2>한국 야간 관측 환경</h2>
        </div>
        <button type="button">전체 화면</button>
      </div>

      <div className={styles.lightMap}>
        <div className={styles.koreaShape} />
        {markers.map((marker) => (
          <span
            key={`${marker.left}-${marker.top}`}
            className={styles.mapMarker}
            style={marker as CSSProperties}
          />
        ))}
        <div className={styles.mapControls}>
          <button type="button">+</button>
          <button type="button">−</button>
        </div>
      </div>

      <div className={styles.legend}>
        <p>빛 공해 등급 (SQM)</p>
        <span className={styles.legendBest}>17.5+ 매우 어두움</span>
        <span className={styles.legendGood}>16.0 - 17.5 좋음</span>
        <span className={styles.legendNormal}>15.0 - 16.0 보통</span>
        <span className={styles.legendBad}>15.0 미만 밝음</span>
      </div>
    </article>
  );
}
