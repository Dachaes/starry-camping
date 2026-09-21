"use client";

import Image from "next/image";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useState } from "react";

import styles from "./Header.module.scss";

import type { FormEvent } from "react";

const navigationItems = [
  { href: "/map", label: "캠핑장" },
  { href: "/star-index", label: "별 보기 지수" },
  { href: "/constellations", label: "별자리" },
  { href: "/safety", label: "안전" },
];

export default function Header() {
  const pathname = usePathname();
  const router = useRouter();
  const [keyword, setKeyword] = useState("");

  const handleSearch = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    const trimmedKeyword = keyword.trim();
    if (!trimmedKeyword) return;

    const params = new URLSearchParams({ keyword: trimmedKeyword });
    router.push(`/map?${params.toString()}`);
  };

  return (
    <header className={styles.header}>
      <nav className={styles.nav} aria-label="main navigation">
        <Link href="/home" className={styles.logoLink} aria-label="home">
          <Image
            src="/logo.png"
            alt=""
            width={36}
            height={36}
            className={styles.logoImage}
            priority
          />
          <span className={styles.logoText}>별 헤는 캠핑</span>
        </Link>

        <div className={styles.menu}>
          {navigationItems.map((item) => {
            const isActive = pathname === item.href || pathname.startsWith(`${item.href}/`);

            return (
              <Link
                key={item.href}
                href={item.href}
                className={`${styles.menuLink} ${isActive ? styles.activeMenuLink : ""}`}
                aria-current={isActive ? "page" : undefined}
              >
                {item.label}
              </Link>
            );
          })}
        </div>

        <form className={styles.searchForm} onSubmit={handleSearch}>
          <label className={styles.searchLabel} htmlFor="header-camping-search">
            캠핑장 키워드 검색
          </label>
          <input
            id="header-camping-search"
            type="search"
            value={keyword}
            onChange={(event) => setKeyword(event.target.value)}
            placeholder="캠핑장 검색"
            className={styles.searchInput}
          />
          <button className={styles.searchButton} type="submit">
            검색
          </button>
        </form>
      </nav>
    </header>
  );
}
