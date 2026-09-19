import styles from "./ObservationTip.module.scss";

const TITLE = "관측 팁";
const DESCRIPTION =
  "별을 더 잘 찾고 편안하게 관측할 수 있는 준비 사항을 확인해 보세요.";

const TIPS = [
  "주변 불빛이 적은 장소 고르기",
  "달빛이 강한 날은 피하기",
  "눈이 어둠에 적응할 시간을 주기",
  "시야가 트인 방향 확인하기",
  "구름과 습도 체크하기",
  "따뜻한 옷과 담요 챙기기",
  "관측할 별자리 위치를 미리 확인하기",
];

export default function ObservationTip() {
  return (
    <section className={styles.section}>
      <div className={styles.header}>
        <h3 className={styles.title}>{TITLE}</h3>
        <p className={styles.description}>{DESCRIPTION}</p>
      </div>

      <ul className={styles.tipList}>
        {TIPS.map((tip) => (
          <li className={styles.tipItem} key={tip}>
            {tip}
          </li>
        ))}
      </ul>
    </section>
  );
}
