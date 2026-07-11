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

export type CampsiteRecommendation = {
  name: string;
  location: string;
  distance: string;
  score: string;
  tag: string;
};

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

export const campsiteRecommendations: CampsiteRecommendation[] = [
  {
    name: "가평 호명산 잣나무 캠핑장",
    location: "경기 가평군",
    distance: "12.4km",
    score: "92점",
    tag: "BEST",
  },
  {
    name: "청평호반 오토캠핑장",
    location: "경기 가평군",
    distance: "18.7km",
    score: "88점",
    tag: "추천",
  },
  {
    name: "연인산 계곡 캠핑장",
    location: "경기 가평군",
    distance: "22.1km",
    score: "83점",
    tag: "신규",
  },
];
