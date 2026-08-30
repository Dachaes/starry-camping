"use client";

import { useState } from "react";

import ConstellationAudio from "@/components/constellation/ConstellationAudio";
import Constellations from "@/components/constellation/Constellations";
import ConstellationShape from "@/components/constellation/ConstellationShape";
import MoonCalendar from "@/components/constellation/MoonCalendar";
import ObservationTip from "@/components/constellation/ObservationTip";
import OptimalObservation from "@/components/constellation/OptimalObservation";
import RecommendedGear from "@/components/constellation/RecommendedGear";

import styles from "./page.module.scss";

import type { ConstellationItem } from "@/api/constellations";

export default function ConstellationsPage() {
  const [selectedConstellation, setSelectedConstellation] =
    useState<ConstellationItem | null>(null);

  return (
    <section className={styles.page}>
      <div className={styles.pageName}>
        <p>별자리 도감</p>
        <p>계절과 추천 관측 월을 기준으로 별자리를 쉽게 비교해 보세요.</p>
      </div>

      <div className={styles.contents}>
        <div className={styles.sectionColumn}>
          <div className={styles.sectionRow}>
            <div className={styles.shapeArea}>
              <ConstellationShape constellation={selectedConstellation} />
            </div>

            <div className={styles.listArea}>
              <Constellations
                selectedCode={selectedConstellation?.code ?? null}
                onSelect={setSelectedConstellation}
              />
            </div>
          </div>

          <div className={styles.sectionRow}>
            <ConstellationAudio constellation={selectedConstellation} />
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
