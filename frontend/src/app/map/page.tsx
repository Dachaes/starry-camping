import Filter from "@/components/map/Filter";
import Map from "@/components/map/Map";
import Campsite from "@/components/card/Campsite";
import TouristSpot from "@/components/card/TouristSpot";

import styles from "./page.module.scss";

export default function MapPage() {
  return (
    <section className={styles.page}>
      <div className={styles.pageName}>
        <p>캠핑장 지도</p>
        <p>검색을 통해 여행 갈 최적의 캠핑장을 찾아보세요.</p>
      </div>
      <div className={styles.contents}>
        <div className={styles.sectionRow}>
          <Filter />          
          <div className={styles.sectionColumn}>
            <Map />
            <Campsite />
          </div>
        </div>        
        <div className={styles.sectionRow}>
          <TouristSpot />
        </div>
      </div>
    </section>
  );
}
