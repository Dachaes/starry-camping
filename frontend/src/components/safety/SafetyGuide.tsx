"use client";

import { useState } from "react";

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

type PanelProps = {
  label: string;
  description: string;
  items: SafetyGuideItem[];
};

/** 왼쪽 목록에서 고른 항목의 내용을 오른쪽에 보여줍니다. 접히지 않고 내용만 바뀝니다. */
function GuidePanel({ label, description, items }: PanelProps) {
  const [selectedId, setSelectedId] = useState(items[0].id);

  // 데이터가 갱신되어 고른 항목이 사라지면 첫 항목으로 되돌립니다.
  const selected = items.find((item) => item.id === selectedId) ?? items[0];
  const { intro, steps } = splitContent(selected.content);

  return (
    <div className={styles.group}>
      <div className={styles.groupHead}>
        <h3 className={styles.groupTitle}>{label}</h3>
        <p className={styles.groupDescription}>{description}</p>
      </div>

      <div className={styles.groupBody}>
        <ul className={styles.list} role="tablist" aria-label={label}>
          {items.map((item) => {
            const isActive = item.id === selected.id;

            return (
              <li key={item.id}>
                <button
                  className={`${styles.listItem} ${isActive ? styles.activeItem : ""}`}
                  type="button"
                  role="tab"
                  aria-selected={isActive}
                  aria-controls={`guide-panel-${selected.id}`}
                  onClick={() => setSelectedId(item.id)}
                >
                  <span className={styles.listIcon} aria-hidden="true">
                    {item.icon ?? "🛟"}
                  </span>
                  <span className={styles.listTitle}>{item.title}</span>
                </button>
              </li>
            );
          })}
        </ul>

        <div className={styles.detail} role="tabpanel" id={`guide-panel-${selected.id}`}>
          <div className={styles.detailHead}>
            <span className={styles.detailIcon} aria-hidden="true">
              {selected.icon ?? "🛟"}
            </span>

            <div>
              <p className={styles.detailTitle}>{selected.title}</p>
              {selected.summary ? <p className={styles.detailSummary}>{selected.summary}</p> : null}
            </div>
          </div>

          {intro ? <p className={styles.intro}>{intro}</p> : null}

          {steps.length > 0 ? (
            <ol className={styles.steps}>
              {steps.map((step) => (
                <li key={step}>{step}</li>
              ))}
            </ol>
          ) : null}

          {selected.source ? <p className={styles.source}>출처 · {selected.source}</p> : null}
        </div>
      </div>
    </div>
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

    return (
      <div className={styles.groups}>
        {GROUPS.map((group) => {
          const items = guides
            .filter((guide) => guide.category === group.category)
            .sort((a, b) => a.displayOrder - b.displayOrder);

          if (items.length === 0) {
            return null;
          }

          return (
            <GuidePanel
              key={group.category}
              label={group.label}
              description={group.description}
              items={items}
            />
          );
        })}
      </div>
    );
  };

  return (
    <section className={styles.section} aria-label="안전 가이드 · 행동요령">
      <div className={styles.header}>
        <h2 className={styles.sectionTitle}>안전 가이드 · 행동요령</h2>
        <p className={styles.hint}>왼쪽 목록을 누르면 오른쪽 내용이 바뀝니다.</p>
      </div>

      {renderBody()}
    </section>
  );
}
