import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  images: {
    unoptimized: true,
  },
  // 첫 화면은 정적 소개 페이지(public/intro.html), 대시보드는 /home.
  // beforeFiles는 public 파일·페이지보다 먼저 검사돼서 app 라우트를 덮어쓴다.
  async rewrites() {
    return {
      beforeFiles: [
        { source: "/", destination: "/intro.html" },
        { source: "/intro", destination: "/intro.html" },
      ],
      afterFiles: [],
      fallback: [],
    };
  },
};

export default nextConfig;
