import SafetyFacilities from "../../components/safety/SafetyFacilities";
import SafetyMap from "../../components/safety/SafetyMap";
import DisasterWarning from "../../components/safety/DisasterWarning";
import SafetyGuide from "../../components/safety/SafetyGuide";

import styles from "./page.module.scss";

export default function SafetyPage() {
  return (
    <section className={styles.page}>
      <div className={styles.pageName}>
        <span>안전 및 긴급 대피 정보</span>
        <p>캠핑 중 발생할 수 있는 위급 상황에 대비하세요.</p>
        <p>현재 위치 기반으로 꼭 필요한 안전 정보를 제공합니다.</p>
      </div>
      <div className={styles.contents}>
        <div className={styles.sectionRow}>
          <SafetyFacilities />
          <SafetyMap />
        </div>
        <div className={styles.sectionRow}>
          <DisasterWarning />
        </div>
        <div className={styles.sectionRow}>
          <SafetyGuide />
        </div>
      </div>
    </section>
  );
}
