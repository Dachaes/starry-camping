"use client";

import { useState } from "react";

import { splitCodeList } from "@/api/campings";
import { useLightPollution, useMoonToday } from "@/hooks/use-sky";

import styles from "./CampgroundTips.module.scss";

import type { LightPollution, MoonToday } from "@/api/sky";

/**
 * 입지구분(lctCl)별 관측 팁. 캠핑장 개별 데이터가 아니라 지형 공통 팁
 *
 * 실데이터 토큰 8종 중 도심은 제외. Bortle 등급 팁과 내용이 겹침
 */
const TERRAIN_TIPS: Record<string, string[]> = {
  해변: [
    "수평선 방향은 가리는 것이 없어 낮은 고도의 별자리까지 보입니다.",
    "해무가 끼면 시야가 급격히 나빠지니 습도를 미리 확인하세요.",
    "염분과 모래가 장비에 들어가지 않도록 커버를 씌우세요.",
  ],
  섬: [
    "육지에서 멀어 광공해가 적고 사방이 트여 있습니다.",
    "바람이 강한 편이라 삼각대는 낮게 세우고 무게를 더하세요.",
    "배 시간 때문에 철수 시각이 정해져 있으니 관측 계획을 미리 짜세요.",
  ],
  호수: [
    "수면 반영으로 별 사진을 찍기 좋습니다.",
    "바람이 잔잔한 새벽이 반영 촬영에 가장 좋습니다.",
    "수변 데크는 이슬이 많이 맺히니 장비 아래에 깔개를 두세요.",
  ],
  계곡: [
    "계곡 바닥은 안개가 자주 끼니 조금 높은 자리가 유리합니다.",
    "물소리가 있어 야간에 소음 걱정이 적은 편입니다.",
    "숲보다 시야가 트인 물가 쪽에서 남쪽 하늘을 확인해 보세요.",
  ],
  강: [
    "수면 위로 시야가 트여 낮은 고도의 별자리까지 볼 수 있습니다.",
    "새벽에 물안개가 올라올 수 있으니 자정 전후를 노려보세요.",
    "강바람이 차가우니 바람막이와 담요를 준비하세요.",
  ],
  숲: [
    "나무가 주변 불빛을 가려줘 눈이 어둠에 빨리 적응합니다.",
    "머리 위가 트인 공터를 찾으면 천정 부근 별자리를 보기 좋습니다.",
    "습기가 많아 렌즈에 김이 서리기 쉬우니 성에 방지 밴드를 챙기세요.",
  ],
  산: [
    "능선 쪽은 시야가 트여 은하수 관측에 유리합니다.",
    "고도가 높아 기온이 빨리 떨어지니 방한 준비를 넉넉히 하세요.",
    "산그림자에 남쪽 하늘이 가리지 않는 자리를 고르세요.",
  ],
};

/**
 * 여러 지형이 함께 오는 경우("산,숲")가 많아 하나만 골라 보여줌.
 * 조언이 크게 갈리는 지형을 앞에 두고, 흔해서 변별력이 낮은 산·숲을 뒤로 뺐음
 */
const PRIORITY = ["해변", "섬", "호수", "계곡", "강", "숲", "산"];

// lctCl이 비어 있는 캠핑장이 18%
const DEFAULT_TERRAIN_TIPS = [
  "도착하면 먼저 주변에서 가장 어두운 방향을 찾아 두세요.",
  "눈이 어둠에 적응하는 데 20~30분이 걸립니다. 조명 사용을 줄이세요.",
  "손전등은 붉은 빛으로 바꾸면 암순응이 덜 깨집니다.",
];

/** 오늘 밤 조건에서 뽑아내는 팁. 값이 없으면 그 줄은 건너뜀 */
function tonightTips(moon: MoonToday | null | undefined, light: LightPollution | null | undefined) {
  const tips: string[] = [];

  if (moon?.astronomicalTwilightEvening) {
    tips.push(`${moon.astronomicalTwilightEvening} 이후 하늘이 완전히 어두워집니다.`);
  }

  const illum = moon?.illumination;
  const phase = moon?.phaseName;
  if (illum != null && illum <= 20) {
    tips.push(`달 밝기 ${illum}%${phase ? `(${phase})` : ""}로 달빛 방해는 적은 편입니다.`);
  } else if (moon?.moonset) {
    tips.push(`달이 ${moon.moonset}에 지고 나면 달빛 방해가 줄어듭니다.`);
  } else if (illum != null) {
    tips.push(`달 밝기 ${illum}%${phase ? `(${phase})` : ""}를 감안해 시간을 잡으세요.`);
  }

  const bortle = light?.bortle;
  if (bortle != null) {
    if (bortle <= 2) tips.push("빛 공해가 거의 없는 지역입니다.");
    else if (bortle <= 4) tips.push("교외 수준의 빛 공해입니다.");
    else if (bortle <= 6)
      tips.push(`${light?.bortleDescription ?? "밝은 하늘"} 수준이라 어두운 천체는 어렵습니다.`);
    else tips.push("빛 공해가 강해 밝은 별 위주로 보입니다.");
  }

  const month = new Date().getMonth() + 1;
  if (month >= 9 || month <= 2) {
    tips.push("가을·겨울(9~2월)은 대기가 맑아 관측에 유리합니다.");
  } else if (month >= 6) {
    tips.push("여름은 습도가 높아 투명도가 떨어지는 편입니다.");
  } else {
    tips.push("봄은 황사·미세먼지가 잦으니 대기질을 확인하세요.");
  }

  return tips;
}

type Props = {
  lctCl: string | null;
  latitude: number | null;
  longitude: number | null;
};

export default function CampgroundTips({ lctCl, latitude, longitude }: Props) {
  // 별 보기 지수 카드와 같은 queryKey라 추가 호출은 일어나지 않음
  const moon = useMoonToday({ latitude, longitude });
  const light = useLightPollution({ latitude, longitude });
  const [tab, setTab] = useState<"tonight" | "terrain">("tonight");

  const found = splitCodeList(lctCl);
  const category = PRIORITY.find((item) => found.includes(item));
  const terrain = category ? TERRAIN_TIPS[category] : DEFAULT_TERRAIN_TIPS;
  const tonight = tonightTips(moon.data, light.data);

  const tabs = [
    { key: "tonight" as const, label: "오늘 밤", tips: tonight },
    { key: "terrain" as const, label: category ? `${category} 지형` : "기본 준비", tips: terrain },
  ].filter((item) => item.tips.length > 0);

  // 오늘 밤 자료가 아직 없으면 지형 탭이 첫 번째가 된다
  const active = tabs.find((item) => item.key === tab) ?? tabs[0];

  return (
    <section className={styles.section} aria-label="별 관측 팁">
      <h2 className={styles.title}>별 관측 팁</h2>

      {tabs.length > 1 ? (
        <div className={styles.tabs} role="tablist" aria-label="관측 팁 종류">
          {tabs.map((item) => (
            <button
              key={item.key}
              className={`${styles.tab} ${active?.key === item.key ? styles.activeTab : ""}`}
              type="button"
              role="tab"
              aria-selected={active?.key === item.key}
              onClick={() => setTab(item.key)}
            >
              {item.label}
            </button>
          ))}
        </div>
      ) : null}

      <ul className={styles.list} role="tabpanel">
        {(active?.tips ?? []).map((tip) => (
          <li
            className={`${styles.item} ${active?.key === "tonight" ? styles.tonight : ""}`}
            key={tip}
          >
            {tip}
          </li>
        ))}
      </ul>
    </section>
  );
}
