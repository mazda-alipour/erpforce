/** @type {import('next').NextConfig} */
// Remote covers live on the CDN subdomain (or any https host the editor uses),
// so next/image is allowed to optimise them. No domain is hardcoded: the CDN
// host is whatever NEXT_PUBLIC_CDN_BASE points at.
const nextConfig = {
  output: "standalone",
  poweredByHeader: false,
  reactStrictMode: true,
  images: {
    formats: ["image/avif", "image/webp"],
    remotePatterns: [
      { protocol: "https", hostname: "**" },
      { protocol: "http", hostname: "localhost" },
    ],
  },
};

module.exports = nextConfig;