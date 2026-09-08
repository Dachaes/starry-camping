"use client";

import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { Suspense } from "react";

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
    <section data-camping-id={validId ? id : undefined}>
      <h1>캠핑장</h1>
      <p>{validId ? "캠핑장 상세 정보를 준비 중입니다." : "지도에서 캠핑장을 선택해 주세요."}</p>
      <Link href="/map">캠핑장 지도 보기</Link>
    </section>
  );
}
