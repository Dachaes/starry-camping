import Link from "next/link";

import { splitCodeList, textOrNull, type CampingDetail } from "@/api/campings";

import styles from "./CampgroundHero.module.scss";

// 지도 카드와 같은 대체 이미지. 대표 이미지 보유율이 55%뿐이라 절반 가까이 여기로 옴
const DEFAULT_IMAGE = "/images/campsite-placeholder.svg";

// 태그가 많으면 제목 영역이 지저분해져 앞쪽 몇 개만 노출
const MAX_TAGS = 5;

function buildTags(camping: CampingDetail) {
  return [
    ...splitCodeList(camping.indutyList),
    ...splitCodeList(camping.lctCl),
    ...splitCodeList(camping.themaEnvrnCl),
  ]
    .filter((tag, index, all) => all.indexOf(tag) === index)
    .slice(0, MAX_TAGS);
}

export default function CampgroundHero({ camping }: { camping: CampingDetail }) {
  const region = [camping.doNm, camping.sigunguNm].filter(Boolean).join(" ");
  const address = [camping.addr1, camping.addr2].map(textOrNull).filter(Boolean).join(" ");
  const lineIntro = textOrNull(camping.lineIntro);
  const tel = textOrNull(camping.tel);
  const resveCl = textOrNull(camping.resveCl);
  const reserveUrl = textOrNull(camping.resveUrl) ?? textOrNull(camping.homepage);
  const tags = buildTags(camping);

  const image = textOrNull(camping.mainImageUrl);
  const hasPhoto = image !== null;
  const closed = camping.manageSttus === "휴장";

  const directionsUrl =
    camping.mapY !== null && camping.mapX !== null
      ? `https://map.kakao.com/link/to/${encodeURIComponent(camping.name)},${camping.mapY},${camping.mapX}`
      : null;

  return (
    <header className={styles.hero} style={{ backgroundImage: `url(${image ?? DEFAULT_IMAGE})` }}>
      {/* 대체 이미지는 원래 어두워서 사진과 같은 농도로 덮으면 뭉개짐 */}
      <div className={`${styles.overlay} ${hasPhoto ? styles.photoOverlay : styles.artOverlay}`} />

      <div className={styles.body}>
        <Link className={styles.back} href="/map">
          <span aria-hidden="true">←</span> 목록으로 돌아가기
        </Link>

        <div className={styles.titleRow}>
          {region ? <p className={styles.region}>{region}</p> : null}
          {closed ? <span className={styles.closedBadge}>휴장 중</span> : null}
        </div>

        <h1 className={styles.name}>{camping.name}</h1>

        {lineIntro ? <p className={styles.lineIntro}>{lineIntro}</p> : null}

        {tags.length > 0 ? (
          <ul className={styles.tags}>
            {tags.map((tag) => (
              <li className={styles.tag} key={tag}>
                {tag}
              </li>
            ))}
          </ul>
        ) : null}

        <dl className={styles.meta}>
          {address ? (
            <div className={styles.metaItem}>
              <dt>주소</dt>
              <dd>{address}</dd>
            </div>
          ) : null}
          {tel ? (
            <div className={styles.metaItem}>
              <dt>문의</dt>
              <dd>{tel}</dd>
            </div>
          ) : null}
          {resveCl ? (
            <div className={styles.metaItem}>
              <dt>예약</dt>
              <dd>{resveCl}</dd>
            </div>
          ) : null}
        </dl>

        <div className={styles.actions}>
          {reserveUrl ? (
            <a
              className={`${styles.action} ${styles.primaryAction}`}
              href={reserveUrl}
              target="_blank"
              rel="noreferrer"
            >
              예약 링크
            </a>
          ) : null}

          {directionsUrl ? (
            <a className={styles.action} href={directionsUrl} target="_blank" rel="noreferrer">
              길찾기
            </a>
          ) : null}
        </div>
      </div>
    </header>
  );
}
