import Constellation from "@/components/constellation/Constellation";
import ConstellationAudio from "@/components/constellation/ConstellationAudio";
import MoonCalendar from "@/components/constellation/MoonCalendar";
import ObservationTip from "@/components/constellation/ObservationTip";
import OptimalObservation from "@/components/constellation/OptimalObservation";
import RecommendedGear from "@/components/constellation/RecommendedGear";

import styles from "./page.module.scss";

export default function ConstellationsPage() {
  return (
    <section className={styles.page}>
      <div className={styles.pageName}>
        <p>실시간 별자리</p>
        <p>현재 시간과 위치에서 볼 수 있는 별자리를 안내해 드려요.</p>
      </div>

      <div className={styles.contents}>
        <div className={styles.sectionColumn}>
          {/* 별자리 카드 리스트 */}
          <div className={styles.sectionRow}>
            <Constellation />
            <Constellation />
            <Constellation />
          </div>

          {/* 별자리 카드 상세 1개 + 오디오 설명 */}
          <div className={styles.sectionRow}>
            <Constellation />
            <ConstellationAudio />
          </div>

          <MoonCalendar />

          <div className={styles.sectionRow}>
            <OptimalObservation />
            <RecommendedGear />
            <ObservationTip />
          </div>
        </div>
      </div>
    </section>
  );
}
