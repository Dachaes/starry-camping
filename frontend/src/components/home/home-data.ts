export type WeatherHour = {
  time: string;
  temp: string;
  rain: string;
};

export type StarIndexMetric = {
  label: string;
  value: string;
  percentage: string;
};

export type MapMarker = {
  left: string;
  top: string;
};

import type { CampingItem } from "@/api/campings";

export const weatherHours: WeatherHour[] = [
  { time: "21시", temp: "16°", rain: "0%" },
  { time: "22시", temp: "15°", rain: "0%" },
  { time: "23시", temp: "14°", rain: "0%" },
  { time: "00시", temp: "13°", rain: "0%" },
  { time: "01시", temp: "12°", rain: "0%" },
  { time: "02시", temp: "12°", rain: "0%" },
];

export const starIndexMetrics: StarIndexMetric[] = [
  { label: "구름량", value: "10%", percentage: "10%" },
  { label: "미세먼지", value: "18㎍/㎥", percentage: "24%" },
  { label: "달 밝기", value: "28%", percentage: "28%" },
  { label: "빛 공해", value: "22%", percentage: "22%" },
  { label: "습도", value: "56%", percentage: "56%" },
];

export const mapMarkers: MapMarker[] = [
  { left: "54%", top: "28%" },
  { left: "62%", top: "42%" },
  { left: "48%", top: "56%" },
  { left: "70%", top: "66%" },
  { left: "40%", top: "74%" },
];

export const campsiteRecommendations: CampingItem[] = [
  {
    id: 1,
    contentId: "home-1",
    name: "가평 호명산 잣나무 캠핑장",
    lineIntro: null,
    doNm: "경기",
    sigunguNm: "가평군",
    addr1: "경기 가평군 청평면",
    mapX: 127.427,
    mapY: 37.763,
    indutyList: "일반야영장,자동차야영장",
    facilityDivNm: "글램핑",
    sbrsCl: null,
    animalCmgCl: null,
    resveCl: null,
    thumbnailUrl: null,
  },
  {
    id: 2,
    contentId: "home-2",
    name: "청평호반 오토캠핑장",
    lineIntro: null,
    doNm: "경기",
    sigunguNm: "가평군",
    addr1: "경기 가평군 청평면",
    mapX: 127.419,
    mapY: 37.733,
    indutyList: "자동차야영장",
    facilityDivNm: "카라반",
    sbrsCl: null,
    animalCmgCl: null,
    resveCl: null,
    thumbnailUrl: null,
  },
  {
    id: 3,
    contentId: "home-3",
    name: "연인산 계곡 캠핑장",
    lineIntro: null,
    doNm: "경기",
    sigunguNm: "가평군",
    addr1: "경기 가평군 북면",
    mapX: 127.46,
    mapY: 37.861,
    indutyList: "일반야영장",
    facilityDivNm: "글램핑",
    sbrsCl: null,
    animalCmgCl: null,
    resveCl: null,
    thumbnailUrl: null,
  },
];
