"use client";

import { useQuery } from "@tanstack/react-query";
import { useState } from "react";

import { getCampings, getNearbyCampings } from "@/api/campings";
import styles from "@/app/map/page.module.scss";
import { getRegionCoordinates } from "@/data/regionCoordinates";
import { useLocation } from "@/hooks/use-location";

import Campsite from "./Campsite";
import Filter from "./Filter";
import Map from "./Map";
import TouristSpot from "./TouristSpot";

export default function CampingResults({
  region,
  nearby = false,
}: {
  region?: string;
  nearby?: boolean;
}) {
  const [page, setPage] = useState(0);
  const { latitude, longitude, status, error, requestLocation } = useLocation();
  const regionCoordinates = getRegionCoordinates(region);
  const hasLocation = latitude !== null && longitude !== null;
  const locationError = nearby && !hasLocation && (status === "error" || status === "unsupported");
  const { data, isPending, isFetching, isError, refetch } = useQuery({
    queryKey: nearby
      ? ["campings-nearby", latitude, longitude, 30, 20]
      : ["campings", region, page],
    enabled: !nearby || hasLocation,
    queryFn: async ({ signal }) => {
      if (!nearby) return getCampings(region, page, signal);
      if (latitude === null || longitude === null) throw new Error("현재 위치가 필요합니다.");
      const content = await getNearbyCampings(latitude, longitude, signal);
      return {
        content,
        number: 0,
        totalElements: content.length,
        totalPages: content.length ? 1 : 0,
      };
    },
  });
  return (
    <>
      <div className={styles.sectionRow}>
        <Filter />
        <div className={styles.sectionColumn}>
          <Map
            campsites={data?.content ?? []}
            isLoading={isFetching || (isPending && !locationError)}
          />
          <Campsite
            campsites={data?.content ?? []}
            totalElements={data?.totalElements ?? 0}
            totalPages={data?.totalPages ?? 0}
            page={page}
            isLoading={isFetching || (isPending && !locationError)}
            isError={isError || locationError}
            loadingMessage={nearby && !hasLocation ? "현재 위치를 확인하는 중입니다." : undefined}
            errorMessage={
              locationError
                ? (error ?? "현재 위치를 사용할 수 없습니다. 위치 권한을 확인해 주세요.")
                : undefined
            }
            description={nearby ? "현재 위치 반경 30km · 가까운 순 최대 20개" : undefined}
            onPageChange={setPage}
            onRetry={locationError ? requestLocation : () => void refetch()}
          />
        </div>
      </div>
      <div className={styles.sectionRow}>
        <TouristSpot
          latitude={
            nearby ? latitude : (regionCoordinates?.latitude ?? data?.content[0]?.mapY ?? null)
          }
          longitude={
            nearby ? longitude : (regionCoordinates?.longitude ?? data?.content[0]?.mapX ?? null)
          }
          waiting={nearby ? !hasLocation && !locationError : !regionCoordinates && isPending}
          unavailableMessage={
            nearby
              ? "현재 위치를 확인해야 주변 관광지를 조회할 수 있습니다."
              : "지역 또는 첫 번째 캠핑장의 좌표가 없어 주변 관광지를 조회할 수 없습니다."
          }
          distanceLabel={nearby ? "현재 위치에서" : "기준 위치에서"}
        />
      </div>
    </>
  );
}
