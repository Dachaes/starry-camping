import styles from "./page.module.scss";

export default function ConstellationsPage() {
  return (
    <section className={styles.page}>
      <div className={styles.pageName}>
        <p>실시간 별자리</p>
        <p>현재 시간과 위치에서 볼 수 있는 별자리를 안내해 드려요.</p>
      </div>
      <div className={styles.contents}>
      </div>
    </section>
  );
}
