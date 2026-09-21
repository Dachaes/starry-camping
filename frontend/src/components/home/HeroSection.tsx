import styles from "@/app/home/page.module.scss";
import SearchPanel from "@/components/home/SearchPanel";

export default function HeroSection() {
  return (
    <section className={styles.hero} aria-labelledby="hero-title">
      <div className={styles.heroContent}>
        <p className={styles.eyebrow}>별 헤는 캠핑</p>
        <h1 id="hero-title">
          오늘 밤,
          <br />
          <span className={styles.heroTitlePhrase}>
            <span className={styles.heroTitleHighlight}>별이 잘 보이는 캠핑장</span>을
          </span>
          <br />
          찾아보세요
        </h1>
        <p className={styles.heroDescription}>
          실시간 별 보기 지수와 날씨 데이터로 완벽한 밤하늘을 안내해 드릴게요.
        </p>

        <SearchPanel />
      </div>
    </section>
  );
}
