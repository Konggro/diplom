import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  // Өгөгдлийг Spring Boot REST API-аас (API_URL) хүсэлт бүрт уншина.
  devIndicators: false,
  experimental: {
    serverActions: { bodySizeLimit: "6mb" },
  },
  turbopack: {
    rules: {
      "*.css": {
        loaders: ["@tailwindcss/turbopack"],
        as: "*.css",
      },
    },
  },
};

export default nextConfig;
