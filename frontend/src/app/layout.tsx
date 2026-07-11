import { Providers } from "@/app/providers";
import Footer from "@/components/layout/Footer";
import Header from "@/components/layout/Header";

import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Starry Camping",
  description: "Starry Camping frontend",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="ko">
      <body>
        <Providers>
          <Header />
          <main className="app-main">{children}</main>
          <Footer />
        </Providers>
      </body>
    </html>
  );
}
