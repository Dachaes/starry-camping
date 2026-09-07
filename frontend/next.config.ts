import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  allowedDevOrigins: ["rheonik-dev.r-e.kr"],
  async rewrites() {
    return [
      {
        source: "/api/:path*",
        destination: "http://localhost:8080/api/:path*",
      },
    ];
  },
};

export default nextConfig;
