import type { Metadata, Viewport } from "next";
import Analytics from "@/components/Analytics";
import { defaultMetadata } from "@/lib/seo";
import "./globals.css";

// Root layout: html/body, the global metadata defaults and analytics only.
// Chrome lives in the route groups — (app) for the product, (blog) for the site.
export const metadata: Metadata = defaultMetadata;

export const viewport: Viewport = {
  width: "device-width",
  initialScale: 1,
  themeColor: "#0b5cff",
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="fa" dir="rtl">
      <body>
        {children}
        <Analytics />
      </body>
    </html>
  );
}
