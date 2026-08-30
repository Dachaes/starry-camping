import ConstellationAudio from "@/components/constellation/ConstellationAudio";
import Constellations from "@/components/constellation/Constellations";
import MoonCalendar from "@/components/constellation/MoonCalendar";
import ObservationTip from "@/components/constellation/ObservationTip";
import OptimalObservation from "@/components/constellation/OptimalObservation";
import RecommendedGear from "@/components/constellation/RecommendedGear";

import styles from "./page.module.scss";

export default function ConstellationsPage() {
  return (
    <section className={styles.page}>
      <div className={styles.pageName}>
        <p>{"\uBCC4\uC790\uB9AC \uB3C4\uAC10"}</p>
        <p>
          {
            "\uACC4\uC808\uACFC \uCD94\uCC9C \uAD00\uCE21 \uC6D4\uC744 \uAE30\uC900\uC73C\uB85C \uBCC4\uC790\uB9AC\uB97C \uC27D\uAC8C \uBE44\uAD50\uD574 \uBCF4\uC138\uC694."
          }
        </p>
      </div>

      <div className={styles.contents}>
        <div className={styles.sectionColumn}>
          <div className={styles.sectionRow}>
            <Constellations />
          </div>

          <div className={styles.sectionRow}>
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
