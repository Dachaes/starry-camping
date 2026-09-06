import CampingResults from "@/components/map/CampingResults";

import styles from "./page.module.scss";

type MapPageProps = {
  searchParams: Promise<{
    region?: string | string[];
    type?: string | string[];
    radius?: string | string[];
  }>;
};

function getFirstValue(value: string | string[] | undefined) {
  return (Array.isArray(value) ? value[0] : value)?.trim() || undefined;
}

export default async function MapPage({ searchParams }: MapPageProps) {
  const params = await searchParams;
  const region = getFirstValue(params.region);
  const type = getFirstValue(params.type);
  const radiusValue = Number(getFirstValue(params.radius));
  const radius = Number.isFinite(radiusValue) && radiusValue > 0 ? radiusValue : undefined;

  return (
    <section className={styles.page} data-region={region} data-type={type} data-radius={radius}>
      <div className={styles.pageName}>
        <p>캠핑장 지도</p>
        <p>카테고리와 별 보기 환경을 고려하여 최적의 캠핑장을 찾아보세요.</p>
      </div>
      <div className={styles.contents}>
        <CampingResults
          key={`${region ?? "all"}-${Object.keys(params).length === 0}`}
          region={region}
          nearby={Object.keys(params).length === 0}
        />
      </div>
    </section>
  );
}
