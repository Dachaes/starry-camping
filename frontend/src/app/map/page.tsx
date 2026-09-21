"use client";

import { useSearchParams } from "next/navigation";
import { Suspense } from "react";
import CampingResults from "@/components/map/CampingResults";

import styles from "./page.module.scss";

function getFirstValue(value: string | null) {
  return value?.trim() || undefined;
}

export default function MapPage() {
  return (
    <Suspense fallback={null}>
      <MapContent />
    </Suspense>
  );
}

function MapContent() {
  const searchParams = useSearchParams();
  const region = getFirstValue(searchParams.get("region"));
  const keyword = getFirstValue(searchParams.get("keyword"));
  const type = getFirstValue(searchParams.get("type"));
  const radiusValue = Number(getFirstValue(searchParams.get("radius")));
  const radius = Number.isFinite(radiusValue) && radiusValue > 0 ? radiusValue : undefined;

  return (
    <section className={styles.page} data-region={region} data-type={type} data-radius={radius}>
      <div className={styles.pageName}>
        <p>캠핑장 지도</p>
        <p>카테고리와 별 보기 환경을 고려하여 최적의 캠핑장을 찾아보세요.</p>
      </div>
      <div className={styles.contents}>
        <CampingResults
          key={JSON.stringify([region, keyword, type, radius, searchParams.size === 0])}
          region={region}
          initialType={type}
          initialRadius={radius}
          initialKeyword={keyword}
          nearby={searchParams.size === 0}
        />
      </div>
    </section>
  );
}
