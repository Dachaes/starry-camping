"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import styles from "@/app/page.module.scss";

export default function SearchPanel() {
  const router = useRouter();

  const [region, setRegion] = useState("경기도 가평군");
  const [type, setType] = useState("전체");
  const [radius, setRadius] = useState("50");

  const handleSubmit = (e: React.SyntheticEvent<HTMLFormElement>) => {
    e.preventDefault();

    const params = new URLSearchParams({ region, type, radius });
    router.push(`/map?${params.toString()}`);
  };

  return (
    <form className={styles.searchPanel} onSubmit={handleSubmit}>
      <label>
        <span>지역 선택</span>
        <select value={region} onChange={(e) => setRegion(e.target.value)}>
          <option>경기도 가평군</option>
          <option>강원도 영월군</option>
          <option>충청북도 제천시</option>
        </select>
      </label>
      <label>
        <span>캠핑장 유형</span>
        <select value={type} onChange={(e) => setType(e.target.value)}>
          <option>전체</option>
          <option>오토캠핑</option>
          <option>글램핑</option>
          <option>차박</option>
        </select>
      </label>
      <label>
        <span>반경</span>
        <select value={radius} onChange={(e) => setRadius(e.target.value)}>
          <option>30km</option>
          <option>50km</option>
          <option>100km</option>
        </select>
      </label>
      <button type="submit">검색하기</button>
    </form>
  );
}
