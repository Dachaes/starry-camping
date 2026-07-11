import styles from "@/app/page.module.scss";

import type { CampsiteRecommendation } from "@/components/home/home-data";

type CampsiteRecommendationsProps = {
  campsites: CampsiteRecommendation[];
};

export default function CampsiteRecommendations({
  campsites,
}: CampsiteRecommendationsProps) {
  return (
    <section className={`${styles.card} ${styles.recommendSection}`}>
      <div className={styles.cardHeader}>
        <div>
          <p className={styles.sectionLabel}>현재 위치 캠핑장 추천</p>
          <h2>별 보기 좋은 주변 캠핑장</h2>
        </div>
        <button type="button">더보기</button>
      </div>

      <div className={styles.campsiteGrid}>
        {campsites.map((site) => (
          <article key={site.name} className={styles.campsiteCard}>
            <div className={styles.campsiteImage}>
              <span>{site.tag}</span>
            </div>
            <div className={styles.campsiteInfo}>
              <div>
                <p>{site.location}</p>
                <span>{site.distance}</span>
              </div>
              <h3>{site.name}</h3>
              <strong>{site.score}</strong>
              <small>별 보기 조건 좋음 · 예약 가능</small>
            </div>
          </article>
        ))}
      </div>
    </section>
  );
}
