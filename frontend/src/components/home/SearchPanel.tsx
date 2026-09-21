"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";

import styles from "@/app/home/page.module.scss";
import { regions } from "@/data/regionCoordinates";

import type { Province } from "@/data/regionCoordinates";

export default function SearchPanel() {
  const router = useRouter();

  const [province, setProvince] = useState<Province>("경기도");
  const [city, setCity] = useState("가평군");
  const [type, setType] = useState("전체");
  const [radius, setRadius] = useState("30");

  const handleProvinceChange = (e: React.ChangeEvent<HTMLSelectElement>) => {
    const newProvince = e.target.value as Province;

    setProvince(newProvince);
    setCity(regions[newProvince][0]);
  };

  const handleSubmit = (e: React.SyntheticEvent<HTMLFormElement>) => {
    e.preventDefault();

    const region = `${province} ${city}`;

    const params = new URLSearchParams({
      region,
      type,
      radius,
    });

    router.push(`/map?${params.toString()}`);
  };

  return (
    <form className={styles.searchPanel} onSubmit={handleSubmit}>
      {/* 시/도 */}
      <label>
        <span>시/도</span>
        <select value={province} onChange={handleProvinceChange}>
          {(Object.keys(regions) as Province[]).map((item) => (
            <option key={item} value={item}>
              {item}
            </option>
          ))}
        </select>
      </label>

      {/* 시/군/구 */}
      <label>
        <span>시/군/구</span>
        <select value={city} onChange={(e) => setCity(e.target.value)}>
          {regions[province].map((item) => (
            <option key={item} value={item}>
              {item}
            </option>
          ))}
        </select>
      </label>

      {/* 캠핑장 유형 */}
      <label>
        <span>캠핑장 유형</span>
        <select value={type} onChange={(e) => setType(e.target.value)}>
          <option>전체</option>
          <option>오토캠핑</option>
          <option>글램핑</option>
          <option>차박</option>
        </select>
      </label>

      {/* 반경 */}
      <label>
        <span>반경</span>
        <select value={radius} onChange={(e) => setRadius(e.target.value)}>
          <option value="30">30km</option>
          <option value="50">50km</option>
          <option value="100">100km</option>
        </select>
      </label>

      <button type="submit">검색하기</button>
    </form>
  );
}
