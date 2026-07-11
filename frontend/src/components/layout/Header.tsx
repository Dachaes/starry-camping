"use client";

import Image from "next/image";
import Link from "next/link";
import { usePathname } from "next/navigation";

import styles from "./Header.module.scss";

const navigationItems = [
  { href: "/campgrounds", label: "\uCEA0\uD551\uC7A5" },
  { href: "/star-index", label: "\uBCC4 \uBCF4\uAE30 \uC9C0\uC218" },
  { href: "/constellations", label: "\uBCC4\uC790\uB9AC" },
  { href: "/map", label: "\uC9C0\uB3C4" },
  { href: "/safety", label: "\uC548\uC804" },
];

export default function Header() {
  const pathname = usePathname();

  return (
    <header className={styles.header}>
      <nav className={styles.nav} aria-label="main navigation">
        <Link href="/" className={styles.logoLink} aria-label="home">
          <Image
            src="/starry-camping-logo.svg"
            alt=""
            width={136}
            height={36}
            priority
          />
        </Link>

        <div className={styles.menu}>
          {navigationItems.map((item) => {
            const isActive =
              pathname === item.href || pathname.startsWith(`${item.href}/`);

            return (
              <Link
                key={item.href}
                href={item.href}
                className={`${styles.menuLink} ${
                  isActive ? styles.activeMenuLink : ""
                }`}
                aria-current={isActive ? "page" : undefined}
              >
                {item.label}
              </Link>
            );
          })}
        </div>

        <form className={styles.searchForm} action="/search" role="search">
          <label className={styles.searchLabel} htmlFor="header-search">
            {"\uAC80\uC0C9"}
          </label>
          <input
            id="header-search"
            className={styles.searchInput}
            name="q"
            type="search"
            placeholder={"\uCEA0\uD551\uC7A5, \uC9C0\uC5ED \uAC80\uC0C9"}
            autoComplete="off"
          />
          <button
            className={styles.searchButton}
            type="submit"
            aria-label="search"
          >
            <svg
              aria-hidden="true"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              strokeWidth="2"
              strokeLinecap="round"
              strokeLinejoin="round"
            >
              <circle cx="11" cy="11" r="7" />
              <path d="m21 21-4.3-4.3" />
            </svg>
          </button>
        </form>

        <button className={styles.iconButton} type="button" aria-label="alerts">
          <svg
            aria-hidden="true"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
            strokeLinejoin="round"
          >
            <path d="M10.3 21a2 2 0 0 0 3.4 0" />
            <path d="M18 8a6 6 0 1 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9" />
          </svg>
        </button>
      </nav>
    </header>
  );
}
