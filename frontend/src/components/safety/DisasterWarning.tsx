import styles from "./Placeholder.module.scss";

export default function DisasterWarning() {
  return (
    <section className={styles.section}>
      <p className={styles.title}>재난 및 기상 특보</p>
      <p className={styles.note}>준비 중입니다.</p>
    </section>
  );
}
