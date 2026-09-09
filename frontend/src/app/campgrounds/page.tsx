"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { Suspense } from "react";

import CampgroundDetail from "@/components/campground/CampgroundDetail";

import styles from "./page.module.scss";

export default function CampgroundsPage() {
  return (
    <Suspense fallback={null}>
      <CampgroundsContent />
    </Suspense>
  );
}

function CampgroundsContent() {
  const searchParams = useSearchParams();
  const rawId = searchParams.get("id");
  const id = Number(rawId);
  const validId = Number.isSafeInteger(id) && id > 0;

  return (
    <section className={styles.page}>
      {validId ? (
        <CampgroundDetail campingId={id} />
      ) : (
        <div className={styles.state}>
          <p className={styles.stateText}>지도에서 캠핑장을 선택해 주세요.</p>
          <Link className={styles.stateLink} href="/map">
            캠핑장 지도 보기
          </Link>
        </div>
      )}
    </section>
  );
}
