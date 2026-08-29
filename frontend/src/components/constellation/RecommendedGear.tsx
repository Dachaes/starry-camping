import Image from "next/image";

import styles from "./RecommendedGear.module.scss";

const TITLE = "장비 추천";
const DESCRIPTION = "오늘 보이는 천체를 더 선명하게 관측해 보세요.";

const GEARS = [
  {
    description: "넓은 하늘을 가볍게 훑어볼 때 좋아요.",
    image: "/images/binoculars.png",
    name: "쌍안경",
  },
  {
    description: "달, 행성, 성단처럼 좁은 대상을 자세히 볼 때 좋아요.",
    image: "/images/telescope.png",
    name: "망원경",
  },
  {
    description: "쌍안경이나 카메라를 흔들림 없이 고정할 때 좋아요.",
    image: "/images/tripod.png",
    name: "삼각대",
  },
  {
    description: "오래 하늘을 바라볼 때 편하게 자세를 유지할 수 있어요.",
    image: "/images/chair.png",
    name: "접이식 의자",
  },
];

export default function RecommendedGear() {
  return (
    <section className={styles.section}>
      <div className={styles.header}>
        <h3 className={styles.title}>{TITLE}</h3>
        <p className={styles.description}>{DESCRIPTION}</p>
      </div>

      <div className={styles.gearList}>
        {GEARS.map((gear) => (
          <article className={styles.gearCard} key={gear.name}>
            <span aria-hidden="true" className={styles.gearIcon}>
              <Image
                alt=""
                className={styles.gearImage}
                height={24}
                src={gear.image}
                width={24}
              />
            </span>
            <span className={styles.gearText}>
              <strong className={styles.gearName}>{gear.name}</strong>
              <span className={styles.gearDescription}>{gear.description}</span>
            </span>
          </article>
        ))}
      </div>
    </section>
  );
}
