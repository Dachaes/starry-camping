"use client";

import Spinner from "@/components/common/Spinner";
import { useSafetyGuides } from "@/hooks/use-safety";

import styles from "./SafetyGuide.module.scss";

import type { GuideCategory, SafetyGuideItem } from "@/api/safety";

const GROUPS: { category: GuideCategory; label: string; description: string }[] = [
  {
    category: "GUIDE",
    label: "캠핑 안전 가이드",
    description: "떠나기 전에 한 번씩 확인하세요.",
  },
  {
    category: "ACTION",
    label: "안전 행동 요령",
    description: "캠핑 중에 지키면 좋은 습관입니다.",
  },
];

/**
 * 본문에 "1) ... 2) ..." 형태의 번호 목록이 섞여 있어 읽기 어렵습니다.
 * 번호 앞의 설명과 각 항목을 나눠서 목록으로 보여줍니다.
 * 번호가 없는 글(행동 요령 등)은 그대로 한 문단으로 둡니다.
 */
function splitContent(content: string) {
  const firstStep = content.search(/\s1\)\s/);

  if (firstStep === -1) {
    return { intro: content.trim(), steps: [] as string[] };
  }

  const steps = content
    .slice(firstStep)
    .split(/\s*\d+\)\s*/)
    .map((step) => step.trim())
    .filter(Boolean);

  return { intro: content.slice(0, firstStep).trim(), steps };
}

function GuideCard({ guide }: { guide: SafetyGuideItem }) {
  const { intro, steps } = splitContent(guide.content);

  return (
    <li className={styles.card}>
      <details className={styles.details}>
        <summary className={styles.summary}>
          <span className={styles.icon} aria-hidden="true">
            {guide.icon ?? "🛟"}
          </span>

          <span className={styles.summaryText}>
            <span className={styles.title}>{guide.title}</span>
            {guide.summary ? <span className={styles.subtitle}>{guide.summary}</span> : null}
          </span>

          <span className={styles.chevron} aria-hidden="true" />
        </summary>

        <div className={styles.body}>
          {intro ? <p className={styles.intro}>{intro}</p> : null}

          {steps.length > 0 ? (
            <ol className={styles.steps}>
              {steps.map((step) => (
                <li key={step}>{step}</li>
              ))}
            </ol>
          ) : null}

          {guide.source ? <p className={styles.source}>출처 · {guide.source}</p> : null}
        </div>
      </details>
    </li>
  );
}

export default function SafetyGuide() {
  const { data, isPending, isError, error } = useSafetyGuides();

  const renderBody = () => {
    if (isPending) {
      return (
        <div className={styles.message}>
          <Spinner label="안전 가이드를 불러오는 중" />
        </div>
      );
    }

    if (isError) {
      return (
        <p className={styles.message}>
          {error instanceof Error ? error.message : "안전 가이드를 불러오지 못했습니다."}
        </p>
      );
    }

    const guides = data ?? [];

    if (guides.length === 0) {
      return <p className={styles.message}>등록된 안전 가이드가 없습니다.</p>;
    }

    return GROUPS.map((group) => {
      const items = guides
        .filter((guide) => guide.category === group.category)
        .sort((a, b) => a.displayOrder - b.displayOrder);

      if (items.length === 0) {
        return null;
      }

      return (
        <div className={styles.group} key={group.category}>
          <div className={styles.groupHead}>
            <h3 className={styles.groupTitle}>{group.label}</h3>
            <p className={styles.groupDescription}>{group.description}</p>
          </div>

          <ul className={styles.list}>
            {items.map((guide) => (
              <GuideCard key={guide.id} guide={guide} />
            ))}
          </ul>
        </div>
      );
    });
  };

  return (
    <section className={styles.section} aria-label="안전 가이드 · 행동요령">
      <div className={styles.header}>
        <h2 className={styles.sectionTitle}>안전 가이드 · 행동요령</h2>
        <p className={styles.hint}>제목을 누르면 자세한 내용이 펼쳐집니다.</p>
      </div>

      {renderBody()}
    </section>
  );
}
