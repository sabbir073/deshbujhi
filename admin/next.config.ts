import type { NextConfig } from "next";

// Where the Go API listens on a development machine. In production Caddy sends
// /admin/v1 on the admin host straight to the API, so the panel never proxies.
const devApiUrl = process.env.API_URL ?? "http://localhost:8080";

// Empty on its own address; "/admin" where the panel shares one address with the website.
const basePath = process.env.NEXT_PUBLIC_BASE_PATH || undefined;

const config: NextConfig = {
  basePath,
  output: "standalone",
  reactStrictMode: true,
  poweredByHeader: false,
  // The repository keeps its own notes for people and tools; Next need not write any.
  agentRules: false,
  async rewrites() {
    if (process.env.NODE_ENV === "production") return [];
    // The browser talks to the panel's own address, so the session cookie stays first-party.
    return [
      { source: "/admin/v1/:path*", destination: `${devApiUrl}/admin/v1/:path*`, basePath: false },
      // Uploaded pictures are served by the player API.
      { source: "/v1/photos/:path*", destination: `${devApiUrl}/v1/photos/:path*`, basePath: false },
      { source: "/v1/media/:path*", destination: `${devApiUrl}/v1/media/:path*`, basePath: false },
    ];
  },
  async headers() {
    return [
      {
        source: "/:path*",
        headers: [
          { key: "X-Frame-Options", value: "DENY" },
          { key: "X-Content-Type-Options", value: "nosniff" },
          { key: "Referrer-Policy", value: "strict-origin-when-cross-origin" },
        ],
      },
    ];
  },
};

export default config;
