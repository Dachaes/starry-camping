import Image from "next/image";
import Link from "next/link";

import styles from "./Footer.module.scss";

const footerGroups = [
  {
    title: "서비스",
    links: [
      { href: "/campgrounds", label: "캠핑장 검색" },
      { href: "/star-index", label: "별 보기 지수" },
      { href: "/constellations", label: "별자리" },
      { href: "/map", label: "지도" },
    ],
  },
  {
    title: "고객센터",
    links: [
      { href: "/notice", label: "공지사항" },
      { href: "/faq", label: "자주 묻는 질문" },
      { href: "/contact", label: "문의하기" },
    ],
  },
  {
    title: "안전",
    links: [
      { href: "/safety/rules", label: "안전 수칙" },
      { href: "/weather", label: "응급 대처 방안" },
      { href: "/safety/report", label: "재난 정보" },
    ],
  },
];

const policyLinks = [
  { href: "/terms", label: "이용약관" },
  {
    href: "/privacy",
    label: "개인정보처리방침",
  },
  {
    href: "/location-terms",
    label: "위치기반서비스 이용약관",
  },
];

const socialLinks = [
  { href: "/social/instagram", label: "Instagram", text: "I" },
  { href: "/social/youtube", label: "YouTube", text: "Y" },
  { href: "/social/facebook", label: "Facebook", text: "F" },
  { href: "/social/profile", label: "Profile", text: "P" },
];

export default function Footer() {
  return (
    <footer className={styles.footer}>
      <div className={styles.inner}>
        <div className={styles.top}>
          <section className={styles.brand} aria-label="Starry Camping">
            <Link href="/" className={styles.logoLink} aria-label="home">
              <Image
                src="/starry-camping-logo.svg"
                alt=""
                width={136}
                height={36}
              />
            </Link>
            <p>
              {
                "\uB370\uC774\uD130\uB85C \uB354 \uC548\uC804\uD558\uACE0, \uBCC4\uBE5B\uC73C\uB85C \uB354 \uD2B9\uBCC4\uD55C \uCEA0\uD551\uC744"
              }
              <br />
              {
                "\uBCC4 \uD5E4\uB294 \uCEA0\uD551\uC774 \uD568\uAED8\uD569\uB2C8\uB2E4."
              }
            </p>
          </section>

          <nav className={styles.linkColumns} aria-label="footer navigation">
            {footerGroups.map((group) => (
              <div key={group.title} className={styles.linkGroup}>
                <h2>{group.title}</h2>
                {group.links.map((link) => (
                  <Link key={link.href} href={link.href}>
                    {link.label}
                  </Link>
                ))}
              </div>
            ))}
          </nav>

          <section className={styles.download} aria-label="app download">
            <h2>{"\uC571 \uB2E4\uC6B4\uB85C\uB4DC"}</h2>
            <div className={styles.storeButtons}>
              <Link href="/download/app-store" className={styles.storeButton}>
                <svg aria-hidden="true" viewBox="0 0 24 24" fill="currentColor">
                  <path d="M16.3 12.4c0-2.3 1.9-3.4 2-3.5-1.1-1.6-2.8-1.8-3.4-1.8-1.4-.1-2.8.8-3.5.8-.8 0-1.9-.8-3.1-.7-1.6 0-3.1.9-3.9 2.4-1.7 2.9-.4 7.2 1.2 9.6.8 1.2 1.8 2.5 3.1 2.4 1.2-.1 1.7-.8 3.2-.8s1.9.8 3.2.8 2.2-1.2 3-2.4c.9-1.4 1.3-2.7 1.3-2.8-.1-.1-2.6-1.1-2.6-4Z" />
                  <path d="M14 5.5c.7-.8 1.1-1.9 1-3-1 .1-2.1.7-2.8 1.5-.6.7-1.2 1.9-1 2.9 1.1.1 2.1-.5 2.8-1.4Z" />
                </svg>
                <span>App Store</span>
              </Link>
              <Link href="/download/google-play" className={styles.storeButton}>
                <svg aria-hidden="true" viewBox="0 0 24 24" fill="none">
                  <path d="M4 3.8v16.4l9-8.2L4 3.8Z" fill="#50D890" />
                  <path d="m13 12 2.7-2.4L6 3.8 13 12Z" fill="#4CA7FF" />
                  <path d="m13 12-7 8.2 9.7-5.8L13 12Z" fill="#FFD15C" />
                  <path
                    d="m15.7 9.6-2.7 2.4 2.7 2.4 3.4-2c.9-.5.9-1.3 0-1.8l-3.4-2Z"
                    fill="#FF5C7A"
                  />
                </svg>
                <span>Google Play</span>
              </Link>
            </div>
          </section>
        </div>

        <div className={styles.bottom}>
          <nav className={styles.policyLinks} aria-label="policy links">
            {policyLinks.map((link) => (
              <Link key={link.href} href={link.href}>
                {link.label}
              </Link>
            ))}
          </nav>

          <p className={styles.copyright}>
            {
              "\u00A9 2026 \uBCC4 \uD5E4\uB294 \uCEA0\uD551. All rights reserved."
            }
          </p>

          <div className={styles.socialLinks} aria-label="social links">
            {socialLinks.map((link) => (
              <Link key={link.href} href={link.href} aria-label={link.label}>
                <span>{link.text}</span>
              </Link>
            ))}
          </div>
        </div>
      </div>
    </footer>
  );
}
