import { splitCodeList, textOrNull, type CampingDetail } from "@/api/campings";

import styles from "./CampgroundIntro.module.scss";

type Row = { label: string; value: string };

/** "20250301" 형태의 운영일을 "03.01"로 */
function formatDate(value: string | null) {
  const digits = textOrNull(value)?.replace(/\D/g, "");
  if (!digits) return null;
  if (digits.length !== 8) return digits;

  return `${digits.slice(4, 6)}.${digits.slice(6, 8)}`;
}

function siteCountRow(camping: CampingDetail): Row | null {
  const sites = [
    { label: "일반", count: camping.gnrlSiteCo },
    { label: "자동차", count: camping.autoSiteCo },
    { label: "글램핑", count: camping.glampSiteCo },
    { label: "카라반", count: camping.caravSiteCo },
  ].filter((site) => (site.count ?? 0) > 0);

  if (sites.length === 0) return null;

  const total = sites.reduce((sum, site) => sum + (site.count as number), 0);
  const detail = sites.map((site) => `${site.label} ${site.count}`).join(" · ");

  return { label: "사이트 수", value: `총 ${total}개 (${detail})` };
}

function closedRow(camping: CampingDetail): Row | null {
  const begin = formatDate(camping.hvofBgnde);
  const end = formatDate(camping.hvofEnddle);
  if (!begin && !end) return null;

  return { label: "휴장 기간", value: `${begin ?? "-"} ~ ${end ?? "-"}` };
}

function programRow(camping: CampingDetail): Row | null {
  const items = [
    camping.clturEventAt === "Y" ? "문화행사" : null,
    camping.exprnProgrmAt === "Y" ? "체험프로그램" : null,
  ].filter(Boolean);

  if (items.length === 0) return null;

  return { label: "프로그램", value: items.join(" · ") };
}

/** 쉼표로 오는 값을 가운뎃점으로 바꿔 한 줄로 */
function joinRow(label: string, value: string | null): Row | null {
  const items = splitCodeList(value);
  if (items.length === 0) return null;

  return { label, value: items.join(" · ") };
}

function textRow(label: string, value: string | null): Row | null {
  const text = textOrNull(value);
  return text ? { label, value: text } : null;
}

export default function CampgroundIntro({ camping }: { camping: CampingDetail }) {
  const operator = [textOrNull(camping.facilityDivNm), textOrNull(camping.manageDivNm)]
    .filter(Boolean)
    .join(" · ");

  const rows = [
    siteCountRow(camping),
    joinRow("사이트 유형", camping.siteBottomCl),
    joinRow("운영 기간", camping.operPdCl),
    textRow("운영일", camping.operDeCl),
    closedRow(camping),
    operator ? { label: "운영 주체", value: operator } : null,
    textRow("반려동물", camping.animalCmgCl),
    textRow("화로대", camping.brazierCl),
    programRow(camping),
  ].filter((row): row is Row => row !== null);

  // 상세소개가 없는 캠핑장이 70%라 특징이라도 대신 보여준다
  const description = textOrNull(camping.intro) ?? textOrNull(camping.featureNm);
  // 테마는 35%만 채워져 있어, 없으면 항상 내려오는 야영장구분·입지구분으로 대체
  const themes = splitCodeList(camping.themaEnvrnCl);
  const fallback = [...splitCodeList(camping.indutyList), ...splitCodeList(camping.lctCl)].filter(
    (item, index, all) => all.indexOf(item) === index,
  );

  const chips = themes.length > 0 ? themes : fallback;
  const chipLabel = themes.length > 0 ? "캠핑 테마" : "분류";

  return (
    <section className={styles.section} aria-label="캠핑장 소개">
      <h2 className={styles.title}>캠핑장 소개</h2>

      {chips.length > 0 ? (
        <div className={styles.themeRow}>
          <span className={styles.rowLabel}>{chipLabel}</span>
          <ul className={styles.themes}>
            {chips.map((chip) => (
              <li className={styles.theme} key={chip}>
                {chip}
              </li>
            ))}
          </ul>
        </div>
      ) : null}

      {rows.length > 0 ? (
        <dl className={styles.rows}>
          {rows.map((row) => (
            <div className={styles.row} key={row.label}>
              <dt className={styles.rowLabel}>{row.label}</dt>
              <dd className={styles.rowValue}>{row.value}</dd>
            </div>
          ))}
        </dl>
      ) : null}

      {description ? <p className={styles.description}>{description}</p> : null}

      {rows.length === 0 && chips.length === 0 && !description ? (
        <p className={styles.empty}>등록된 소개 정보가 없습니다.</p>
      ) : null}
    </section>
  );
}
