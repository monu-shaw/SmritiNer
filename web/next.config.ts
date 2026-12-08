import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  allowedDevOrigins: ['192.168.42.232', '192.168.42.129', '10.139.143.90'],
  poweredByHeader: false,
  reactStrictMode: true,
  experimental: { useTypeScriptCli: false },
};

export default nextConfig;
