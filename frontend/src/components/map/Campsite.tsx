import Spinner from "@/components/common/Spinner";

import styles from "./Campsite.module.scss";
import CampsiteCard from "./CampsiteCard";

import type { CampingItem } from "@/api/campings";

type CampsiteProps = {
  campsites: CampingItem[];
  totalElements: number;
  totalPages: number;
  page: number;
  isLoading: boolean;
  isError: boolean;
  loadingMessage?: string;
  errorMessage?: string;
  description?: string;
  onPageChange: (page: number) => void;
  onRetry: () => void;
};

export default function Campsite({
  campsites,
  totalElements,
  totalPages,
  page,
  isLoading,
  isError,
  loadingMessage = "캠핑장을 불러오는 중입니다.",
  errorMessage = "캠핑장을 불러오지 못했습니다.",
  description,
  onPageChange,
  onRetry,
}: CampsiteProps) {
  return (
    <section className={styles.section} aria-label="캠핑장 검색 결과" aria-busy={isLoading}>
      <div className={styles.sectionHeader}>
        <b className={styles.sectionTitle}>캠핑장 검색</b>
        {!isLoading && !isError ? (
          <span className={styles.resultCount}>결과 {totalElements}개</span>
        ) : null}
      </div>
      {description && <p>{description}</p>}
      {isLoading ? (
        <div className={styles.loading}>
          <Spinner label={loadingMessage} />
        </div>
      ) : isError ? (
        <div role="alert">
          <p>{errorMessage}</p>
          <button onClick={onRetry}>다시 시도</button>
        </div>
      ) : campsites.length === 0 ? (
        <p>검색 결과가 없습니다.</p>
      ) : (
        <>
          <ul className={styles.list}>
            {campsites.map((item) => (
              <CampsiteCard key={item.id} campsite={item} />
            ))}
          </ul>
          {totalPages > 1 && (
            <nav className={styles.pagination} aria-label="검색 결과 페이지">
              <button disabled={page === 0} onClick={() => onPageChange(page - 1)}>
                이전
              </button>
              <span>
                {page + 1} / {totalPages}
              </span>
              <button disabled={page + 1 >= totalPages} onClick={() => onPageChange(page + 1)}>
                다음
              </button>
            </nav>
          )}
        </>
      )}
    </section>
  );
}
