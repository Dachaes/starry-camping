import { useMemo, useState } from "react";

import { regions } from "@/data/regionCoordinates";

import styles from "./Filter.module.scss";

import type { CampingFilterSort } from "@/api/campings";

const INDUTY_OPTIONS = ["일반야영장", "자동차야영장", "글램핑", "카라반", "캠프닉"];
const SBRS_OPTIONS = ["전기", "온수", "무선인터넷", "장작판매"];

export type CampingConditionValues = {
  doNm?: string;
  sigunguNm?: string;
  lat?: number;
  lng?: number;
  radiusKm?: number;
  induty: string[];
  sbrs: string[];
  minStarScore?: number;
  sort: CampingFilterSort;
  size: number;
};

type FilterProps = {
  keyword: string;
  initialRegion?: string;
  initialType?: string;
  initialRadius?: number;
  onKeywordSearch: (keyword: string) => void;
  onConditionSearch: (values: CampingConditionValues) => void;
};

function numberOrUndefined(value: FormDataEntryValue | null) {
  const trimmed = String(value ?? "").trim();
  if (!trimmed) return undefined;
  const numberValue = Number(trimmed);
  return Number.isFinite(numberValue) ? numberValue : undefined;
}

export default function Filter({
  keyword,
  initialRegion,
  initialType,
  initialRadius,
  onKeywordSearch,
  onConditionSearch,
}: FilterProps) {
  const [regionProvince, ...regionDistrict] = initialRegion?.trim().split(/\s+/) ?? [];
  const validProvince = Object.hasOwn(regions, regionProvince ?? "") ? regionProvince : "";
  const district = regionDistrict.join(" ");
  const validCity =
    validProvince &&
    (regions[validProvince as keyof typeof regions] as readonly string[]).includes(district)
      ? district
      : "";
  const mappedType = initialType === "오토캠핑" ? "자동차야영장" : initialType;
  const [keywordInput, setKeywordInput] = useState(keyword);
  const [province, setProvince] = useState(validProvince);
  const [city, setCity] = useState(validCity);
  const [selectedTypes, setSelectedTypes] = useState<string[]>(
    mappedType && INDUTY_OPTIONS.includes(mappedType) ? [mappedType] : [],
  );
  const [radiusInput, setRadiusInput] = useState(
    String(
      initialRadius !== undefined &&
        Number.isInteger(initialRadius) &&
        initialRadius >= 1 &&
        initialRadius <= 300
        ? initialRadius
        : 100,
    ),
  );
  const [latInput, setLatInput] = useState("");
  const [lngInput, setLngInput] = useState("");

  const provinces = useMemo(() => Object.keys(regions), []);
  const cities = province ? [...regions[province as keyof typeof regions]] : [];
  const hasRegion = Boolean(province || city);
  const hasCoordinates = Boolean(latInput.trim() || lngInput.trim());

  return (
    <section className={styles.section} aria-label="캠핑장 검색 필터">
      <form
        className={`${styles.form} ${styles.keywordForm}`}
        onSubmit={(event) => {
          event.preventDefault();
          onKeywordSearch(keywordInput.trim());
        }}
      >
        <label className={styles.label} htmlFor="camping-keyword">
          키워드 검색
        </label>
        <div className={styles.searchRow}>
          <input
            id="camping-keyword"
            name="keyword"
            type="search"
            value={keywordInput}
            onChange={(event) => setKeywordInput(event.target.value)}
            placeholder="캠핑장명, 주소, 시군구"
            className={styles.input}
          />
          <button className={styles.primaryButton} type="submit">
            검색
          </button>
        </div>
      </form>

      <form
        className={`${styles.form} ${styles.conditionForm}`}
        onSubmit={(event) => {
          event.preventDefault();
          const formData = new FormData(event.currentTarget);
          setKeywordInput("");
          onConditionSearch({
            doNm: province || undefined,
            sigunguNm: city || undefined,
            lat: hasRegion ? undefined : numberOrUndefined(formData.get("lat")),
            lng: hasRegion ? undefined : numberOrUndefined(formData.get("lng")),
            radiusKm: hasRegion ? undefined : numberOrUndefined(formData.get("radiusKm")),
            induty: formData.getAll("induty").map(String),
            sbrs: formData.getAll("sbrs").map(String),
            minStarScore: numberOrUndefined(formData.get("minStarScore")),
            sort: String(formData.get("sort") ?? "STAR_SCORE") as CampingFilterSort,
            size: numberOrUndefined(formData.get("size")) ?? 100,
          });
        }}
      >
        <div className={styles.formHeader}>
          <b>조건 검색</b>
          <button
            className={styles.secondaryButton}
            type="reset"
            onClick={() => {
              setProvince("");
              setCity("");
              setLatInput("");
              setLngInput("");
              setSelectedTypes([]);
              setRadiusInput("100");
            }}
          >
            초기화
          </button>
        </div>

        <div className={styles.fieldGroup}>
          <label className={styles.label} htmlFor="camping-province">
            도
          </label>
          <select
            id="camping-province"
            name="doNm"
            value={province}
            disabled={hasCoordinates}
            className={styles.input}
            onChange={(event) => {
              setProvince(event.target.value);
              setCity("");
            }}
          >
            <option value="">도 선택</option>
            {provinces.map((item) => (
              <option key={item} value={item}>
                {item}
              </option>
            ))}
          </select>
        </div>

        <div className={styles.fieldGroup}>
          <label className={styles.label} htmlFor="camping-city">
            시군구
          </label>
          <select
            id="camping-city"
            name="sigunguNm"
            value={city}
            disabled={hasCoordinates || !province}
            className={styles.input}
            onChange={(event) => setCity(event.target.value)}
          >
            <option value="">시군구 선택</option>
            {cities.map((item) => (
              <option key={item} value={item}>
                {item}
              </option>
            ))}
          </select>
        </div>

        <div className={styles.twoColumns}>
          <div className={styles.fieldGroup}>
            <label className={styles.label} htmlFor="camping-lat">
              위도
            </label>
            <input
              id="camping-lat"
              name="lat"
              type="number"
              step="any"
              value={latInput}
              disabled={hasRegion}
              className={styles.input}
              onChange={(event) => setLatInput(event.target.value)}
            />
          </div>
          <div className={styles.fieldGroup}>
            <label className={styles.label} htmlFor="camping-lng">
              경도
            </label>
            <input
              id="camping-lng"
              name="lng"
              type="number"
              step="any"
              value={lngInput}
              disabled={hasRegion}
              className={styles.input}
              onChange={(event) => setLngInput(event.target.value)}
            />
          </div>
        </div>

        <div className={styles.twoColumns}>
          <div className={styles.fieldGroup}>
            <label className={styles.label} htmlFor="camping-radius">
              반경 km
            </label>
            <input
              id="camping-radius"
              name="radiusKm"
              type="number"
              min="1"
              max="300"
              value={radiusInput}
              onChange={(event) => setRadiusInput(event.target.value)}
              disabled={hasRegion}
              className={styles.input}
            />
          </div>
          <div className={styles.fieldGroup}>
            <label className={styles.label} htmlFor="camping-star-score">
              별보기 하한
            </label>
            <input
              id="camping-star-score"
              name="minStarScore"
              type="number"
              min="0"
              max="100"
              placeholder="0-100"
              className={styles.input}
            />
          </div>
        </div>

        <div className={`${styles.checkGroup} ${styles.indutyGroup} ${styles.label}`}>
          <legend>야영장 구분</legend>
          {INDUTY_OPTIONS.map((item) => (
            <label key={item} className={styles.checkItem}>
              <input
                type="checkbox"
                name="induty"
                value={item}
                checked={selectedTypes.includes(item)}
                onChange={(event) => {
                  setSelectedTypes((current) =>
                    event.target.checked
                      ? [...current, item]
                      : current.filter((value) => value !== item),
                  );
                }}
              />
              <span>{item}</span>
            </label>
          ))}
        </div>

        <div className={`${styles.checkGroup} ${styles.sbrsGroup}`}>
          <legend>부대시설</legend>
          {SBRS_OPTIONS.map((item) => (
            <label key={item} className={styles.checkItem}>
              <input type="checkbox" name="sbrs" value={item} />
              <span>{item}</span>
            </label>
          ))}
        </div>

        <div className={styles.twoColumns}>
          <div className={styles.fieldGroup}>
            <label className={styles.label} htmlFor="camping-sort">
              정렬
            </label>
            <select
              id="camping-sort"
              name="sort"
              defaultValue="STAR_SCORE"
              className={styles.input}
            >
              <option value="STAR_SCORE">별보기 지수</option>
              <option value="DISTANCE" disabled={!hasCoordinates}>
                거리순
              </option>
              <option value="NAME">이름순</option>
            </select>
          </div>
          <div className={styles.fieldGroup}>
            <label className={styles.label} htmlFor="camping-size">
              최대 개수
            </label>
            <input
              id="camping-size"
              name="size"
              type="number"
              min="1"
              max="200"
              defaultValue="100"
              className={styles.input}
            />
          </div>
        </div>

        <button className={`${styles.primaryButton} ${styles.conditionButton}`} type="submit">
          조건 검색
        </button>
      </form>
    </section>
  );
}
