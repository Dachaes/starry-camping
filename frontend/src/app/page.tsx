import CampsiteRecommendations from "@/components/home/CampsiteRecommendations";
import HeroSection from "@/components/home/HeroSection";
import { campsiteRecommendations, mapMarkers } from "@/components/home/home-data";
import LightPollutionMap from "@/components/home/LightPollutionMap";
import StarIndexCard from "@/components/home/StarIndexCard";
import WeatherForecastCard from "@/components/home/WeatherForecastCard";

import styles from "./page.module.scss";

export default function Home() {
  return (
    <main className={styles.page}>
      <HeroSection />

      <section className={styles.dashboard} aria-label="별 보기 대시보드">
        <div className={styles.leftStack}>
          <StarIndexCard />
          <WeatherForecastCard />
        </div>

        <LightPollutionMap markers={mapMarkers} />
      </section>

      <CampsiteRecommendations campsites={campsiteRecommendations} />
    </main>
  );
}
