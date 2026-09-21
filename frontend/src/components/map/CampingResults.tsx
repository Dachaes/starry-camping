"use client";

import { useQuery } from "@tanstack/react-query";
import { useState } from "react";

import { filterCampings, getCampings, getNearbyCampings, searchCampings } from "@/api/campings";
import styles from "@/app/map/page.module.scss";
import { getRegionCoordinates } from "@/data/regionCoordinates";
import { useLocation } from "@/hooks/use-location";

import Campsite from "./Campsite";
import Filter, { type CampingConditionValues } from "./Filter";
import Map from "./Map";
import TouristSpot from "./TouristSpot";

export default function CampingResults({
  region,
  initialKeyword = "",
  initialType,
  initialRadius,
  nearby = false,
}: {
  region?: string;
  initialKeyword?: string;
  initialType?: string;
  initialRadius?: number;
  nearby?: boolean;
}) {
  const [page, setPage] = useState(0);
  const [keyword, setKeyword] = useState(initialKeyword);
  const [conditions, setConditions] = useState<CampingConditionValues | null>(null);
  const { latitude, longitude, status, error, requestLocation } = useLocation();
  const regionCoordinates = getRegionCoordinates(region);
  const hasFilter = conditions !== null;
  const hasKeyword = keyword.length > 0 && !hasFilter;
  const hasLocation = latitude !== null && longitude !== null;
  const useNearby = nearby && !hasKeyword && !hasFilter;
  const locationError =
    useNearby && !hasLocation && (status === "error" || status === "unsupported");

  const { data, isPending, isFetching, isError, refetch } = useQuery({
    queryKey: hasFilter
      ? ["campings-filter", conditions]
      : hasKeyword
        ? ["campings-search", keyword, page]
        : useNearby
          ? ["campings-nearby", latitude, longitude, 30, 20]
          : ["campings", region, page],
    enabled: hasFilter || hasKeyword || !useNearby || hasLocation,
    queryFn: async ({ signal }) => {
      if (conditions) {
        const content = await filterCampings(conditions, signal);
        return {
          content,
          number: 0,
          totalElements: content.length,
          totalPages: content.length ? 1 : 0,
        };
      }

      if (hasKeyword) return searchCampings(keyword, page, signal);
      if (!useNearby) return getCampings(region, page, signal);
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

  const handleKeywordSearch = (nextKeyword: string) => {
    setPage(0);
    setConditions(null);
    setKeyword(nextKeyword);
  };

  const handleConditionSearch = (nextConditions: CampingConditionValues) => {
    setPage(0);
    setKeyword("");
    setConditions(nextConditions);
  };

  const filterRegionCoordinates =
    conditions?.doNm && conditions.sigunguNm
      ? getRegionCoordinates(`${conditions.doNm} ${conditions.sigunguNm}`)
      : null;
  const filterLatitude = conditions?.lat ?? filterRegionCoordinates?.latitude ?? null;
  const filterLongitude = conditions?.lng ?? filterRegionCoordinates?.longitude ?? null;
  const filterHasLocation = filterLatitude !== null && filterLongitude !== null;

  const touristLatitude =
    hasKeyword || (hasFilter && !filterHasLocation)
      ? null
      : hasFilter
        ? filterLatitude
        : useNearby
          ? latitude
          : (regionCoordinates?.latitude ?? data?.content[0]?.mapY ?? null);
  const touristLongitude =
    hasKeyword || (hasFilter && !filterHasLocation)
      ? null
      : hasFilter
        ? filterLongitude
        : useNearby
          ? longitude
          : (regionCoordinates?.longitude ?? data?.content[0]?.mapX ?? null);
  const touristHasNoSharedLocation = hasKeyword || (hasFilter && !filterHasLocation);

  return (
    <>
      <div className={styles.sectionRow}>
        <Filter
          keyword={keyword}
          initialRegion={region}
          initialType={initialType}
          initialRadius={initialRadius}
          onKeywordSearch={handleKeywordSearch}
          onConditionSearch={handleConditionSearch}
        />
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
            loadingMessage={
              useNearby && !hasLocation ? "현재 위치를 확인하는 중입니다." : undefined
            }
            errorMessage={
              locationError
                ? (error ?? "현재 위치를 사용할 수 없습니다. 위치 권한을 확인해 주세요.")
                : undefined
            }
            description={
              hasFilter
                ? "조건 검색 결과"
                : hasKeyword
                  ? `"${keyword}" 검색 결과`
                  : useNearby
                    ? "현재 위치 반경 30km 안의 가까운 캠핑장 최대 20개"
                    : undefined
            }
            onPageChange={setPage}
            onRetry={locationError ? requestLocation : () => void refetch()}
          />
        </div>
      </div>
      <div className={styles.sectionRow}>
        <TouristSpot
          latitude={touristLatitude}
          longitude={touristLongitude}
          waiting={
            touristHasNoSharedLocation
              ? false
              : hasFilter
                ? false
                : useNearby
                  ? !hasLocation && !locationError
                  : !regionCoordinates && isPending
          }
          unavailableMessage={
            touristHasNoSharedLocation
              ? "검색 결과는 공통 기준 위치가 없어 주변 관광지를 조회할 수 없습니다."
              : useNearby
                ? "현재 위치를 확인해야 주변 관광지를 조회할 수 있습니다."
                : "지역 또는 검색된 캠핑장의 좌표가 없어 주변 관광지를 조회할 수 없습니다."
          }
          distanceLabel={useNearby ? "현재 위치에서" : "기준 위치에서"}
        />
      </div>
    </>
  );
}
