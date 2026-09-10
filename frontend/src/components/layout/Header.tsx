"use client";

import Image from "next/image";
import Link from "next/link";
import { usePathname } from "next/navigation";

import styles from "./Header.module.scss";

const navigationItems = [
  { href: "/map", label: "캠핑장" },
  { href: "/star-index", label: "별 보기 지수" },
  { href: "/constellations", label: "별자리" },
  { href: "/safety", label: "안전" },
];

export default function Header() {
  const pathname = usePathname();

  return (
    <header className={styles.header}>
      <nav className={styles.nav} aria-label="main navigation">
        <Link href="/" className={styles.logoLink} aria-label="home">
          <Image src="/starry-camping-logo.svg" alt="" width={136} height={36} priority />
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
      </nav>
    </header>
  );
}
