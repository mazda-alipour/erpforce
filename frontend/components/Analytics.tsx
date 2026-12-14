// Analytics: the self-hosted Umami script, loaded only when configured.
// Umami is cookieless, so no consent banner is required for it.
import Script from "next/script";

export default function Analytics() {
  const src = process.env.NEXT_PUBLIC_ANALYTICS_SCRIPT_URL;
  const websiteId = process.env.NEXT_PUBLIC_ANALYTICS_WEBSITE_ID;
  if (!src || !websiteId) return null;
  return <Script defer src={src} data-website-id={websiteId} strategy="afterInteractive" />;
}