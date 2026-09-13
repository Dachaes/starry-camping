import { Providers } from "@/app/providers";
import Footer from "@/components/layout/Footer";
import Header from "@/components/layout/Header";

import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "별 헤는 캠핑",
  description: "별 헤는 캠핑",
  icons: {
    icon: "/logo.png",
    shortcut: "/logo.png",
    apple: "/logo.png",
  },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    // KakaoTalk's in-app browser injects safe-area attributes and styles before hydration.
    // Only tolerate differences on these two host elements; descendants remain checked.
    <html lang="ko" suppressHydrationWarning>
      <body suppressHydrationWarning>
        <Providers>
          <Header />
          <main className="app-main">{children}</main>
          <Footer />
        </Providers>
      </body>
    </html>
  );
}
