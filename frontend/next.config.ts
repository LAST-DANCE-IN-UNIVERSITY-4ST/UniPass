import type { NextConfig } from "next";

/** Reads a required setting from the environment; there is no default (SPECS §1.1 mục 3, Q13). */
function requiredEnv(name: string): string {
  const value = process.env[name];
  if (!value) {
    throw new Error(`${name} is not set. Copy frontend/.env.example to frontend/.env.local and fill it in.`);
  }
  return value.replace(/\/+$/, "");
}

const nextConfig: NextConfig = {
  /* config options here */
  experimental: {
    agentFeedback: true,
  },
  cacheComponents: true,
  partialPrefetching: true,
  turbopack: {
    rules: {
      "*.css": {
        loaders: ["@tailwindcss/turbopack"],
        as: "*.css",
      },
    },
  },
  /** Same-origin proxy: the SESSION and XSRF-TOKEN cookies belong to the web origin, so no CORS is needed (Q13). */
  async rewrites() {
    const apiBasePath = requiredEnv("NEXT_PUBLIC_API_BASE_PATH");
    return [
      { source: `${apiBasePath}/:path*`, destination: `${requiredEnv("API_URL")}${apiBasePath}/:path*` },
    ];
  },
};

export default nextConfig;
