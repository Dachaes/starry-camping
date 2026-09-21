"use client";

import Image from "next/image";
import { useCallback, useEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";

import styles from "./CampgroundGallery.module.scss";

const PLACEHOLDER = "/images/campsite-placeholder.svg";
/** 카드 안에 미리 보여줄 장수. 나머지는 마지막 칸에 +N 으로 */
const PREVIEW_COUNT = 3;

type CampgroundGalleryProps = {
  images: string[] | null;
  name: string;
};

export default function CampgroundGallery({ images, name }: CampgroundGalleryProps) {
  const photos = [...new Set((images ?? []).filter((url) => /^https?:\/\//.test(url)))];
  const [openIndex, setOpenIndex] = useState<number | null>(null);
  const [failed, setFailed] = useState<Set<string>>(() => new Set());

  const markFailed = useCallback((url: string) => {
    setFailed((prev) => (prev.has(url) ? prev : new Set(prev).add(url)));
  }, []);

  // 고캠핑에 사진이 없는 캠핑장이 15% 정도라 그때는 칸 자체를 숨긴다
  if (photos.length === 0) return null;

  const preview = photos.slice(0, PREVIEW_COUNT);
  const rest = photos.length - preview.length;

  return (
    <div className={styles.gallery}>
      <span className={styles.label}>사진 {photos.length}장</span>

      <ul className={styles.thumbs}>
        {preview.map((url, index) => {
          const isLast = index === preview.length - 1 && rest > 0;

          return (
            <li key={url}>
              <button
                type="button"
                className={styles.thumb}
                onClick={() => setOpenIndex(index)}
                aria-label={
                  isLast ? `사진 ${rest}장 더 보기` : `${name} 사진 ${index + 1} 크게 보기`
                }
              >
                <Image
                  src={failed.has(url) ? PLACEHOLDER : url}
                  alt=""
                  fill
                  sizes="160px"
                  onError={() => markFailed(url)}
                />
                {isLast ? <span className={styles.more}>+{rest}</span> : null}
              </button>
            </li>
          );
        })}
      </ul>

      {openIndex !== null ? (
        <Lightbox
          photos={photos}
          index={openIndex}
          name={name}
          failed={failed}
          onFail={markFailed}
          onChange={setOpenIndex}
          onClose={() => setOpenIndex(null)}
        />
      ) : null}
    </div>
  );
}

type LightboxProps = {
  photos: string[];
  index: number;
  name: string;
  failed: Set<string>;
  onFail: (url: string) => void;
  onChange: (index: number) => void;
  onClose: () => void;
};

function Lightbox({ photos, index, name, failed, onFail, onChange, onClose }: LightboxProps) {
  const closeRef = useRef<HTMLButtonElement>(null);
  const total = photos.length;
  const url = photos[index];

  const prev = useCallback(() => onChange((index - 1 + total) % total), [index, total, onChange]);
  const next = useCallback(() => onChange((index + 1) % total), [index, total, onChange]);

  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      if (event.key === "Escape") onClose();
      else if (event.key === "ArrowLeft") prev();
      else if (event.key === "ArrowRight") next();
    };

    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [onClose, prev, next]);

  // 열려 있는 동안 뒤 페이지 스크롤을 막고, 닫히면 원래 누르던 썸네일로 포커스를 돌려준다
  useEffect(() => {
    const opener = document.activeElement as HTMLElement | null;
    const { overflow } = document.body.style;

    document.body.style.overflow = "hidden";
    closeRef.current?.focus();

    return () => {
      document.body.style.overflow = overflow;
      opener?.focus();
    };
  }, []);

  return createPortal(
    <div
      className={styles.backdrop}
      role="dialog"
      aria-modal="true"
      aria-label={`${name} 사진 크게 보기`}
      onClick={onClose}
    >
      <div className={styles.viewer} onClick={(event) => event.stopPropagation()}>
        <div className={styles.frame}>
          <Image
            key={url}
            src={failed.has(url) ? PLACEHOLDER : url}
            alt={`${name} 사진 ${index + 1}`}
            fill
            sizes="(max-width: 900px) 100vw, 900px"
            onError={() => onFail(url)}
          />
        </div>

        {total > 1 ? (
          <>
            <button
              type="button"
              className={`${styles.nav} ${styles.prev}`}
              onClick={prev}
              aria-label="이전 사진"
            >
              ‹
            </button>
            <button
              type="button"
              className={`${styles.nav} ${styles.next}`}
              onClick={next}
              aria-label="다음 사진"
            >
              ›
            </button>
          </>
        ) : null}

        <div className={styles.bar}>
          <span className={styles.counter} aria-live="polite">
            {index + 1} / {total}
          </span>
          <button
            ref={closeRef}
            type="button"
            className={styles.close}
            onClick={onClose}
            aria-label="닫기"
          >
            ✕
          </button>
        </div>
      </div>
    </div>,
    document.body,
  );
}
