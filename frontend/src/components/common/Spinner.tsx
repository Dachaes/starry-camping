import styles from "./Spinner.module.scss";

export default function Spinner({ size = 24, label = "로딩 중" }: { size?: number; label?: string }) {
  return (
    <div className={styles.wrapper} role="status" aria-live="polite" aria-label={label}>
      <div className={styles.spinner} style={{ width: size, height: size }} />
      <span className={styles.label}>{label}</span>
    </div>
  );
}
