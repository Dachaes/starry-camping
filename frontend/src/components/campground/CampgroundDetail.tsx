"use client";

import styles from "@/app/campgrounds/page.module.scss";
import CampgroundHero from "@/components/campground/CampgroundHero";
import CampgroundIntro from "@/components/campground/CampgroundIntro";
import CampgroundLocation from "@/components/campground/CampgroundLocation";
import CampgroundStarIndex from "@/components/campground/CampgroundStarIndex";
import CampgroundTips from "@/components/campground/CampgroundTips";
import Spinner from "@/components/common/Spinner";
import TouristSpot from "@/components/map/TouristSpot";
import { useCampingDetail } from "@/hooks/use-camping-detail";

export default function CampgroundDetail({ campingId }: { campingId: number }) {
  const { data, isPending, isError, error, fetchStatus } = useCampingDetail(campingId);

  // fetchStatus가 fetching이 아닌 pending은 더 진행되지 않는 상태.
  // 오프라인 판정으로 재시도가 paused 되거나 요청이 취소된 경우가 여기 해당.
  // 그냥 두면 없는 id로 들어왔을 때 스피너만 무한정 돎
  const stalled = isPending && fetchStatus !== "fetching";

  if (isPending && !stalled) {
    return (
      <div className={styles.state}>
        <Spinner label="캠핑장 정보를 불러오는 중" />
      </div>
    );
  }

  if (isError || stalled || !data) {
    return (
      <p className={styles.state}>
        {error instanceof Error ? error.message : "캠핑장 정보를 불러오지 못했습니다."}
      </p>
    );
  }

  return (
    <div className={styles.contents}>
      <CampgroundHero camping={data} />

      <div className={styles.sectionRow}>
        <CampgroundStarIndex latitude={data.mapY} longitude={data.mapX} />
        <CampgroundTips lctCl={data.lctCl} latitude={data.mapY} longitude={data.mapX} />
      </div>

      <div className={styles.sectionRow}>
        <CampgroundIntro camping={data} />
        <CampgroundLocation
          name={data.name}
          addr1={data.addr1}
          addr2={data.addr2}
          direction={data.direction}
          latitude={data.mapY}
          longitude={data.mapX}
        />
      </div>

      <div className={styles.sectionRow}>
        <TouristSpot
          latitude={data.mapY}
          longitude={data.mapX}
          waiting={false}
          unavailableMessage="캐핑장 좌표가 없어 주변 관광지를 조회할 수 없습니다."
          distanceLabel="캐핑장에서"
        />
      </div>
    </div>
  );
}
