import type { Metadata, Viewport } from "next";
import Analytics from "@/components/Analytics";
import { defaultMetadata } from "@/lib/seo";
import { THEME_BOOT_SCRIPT } from "@/lib/theme";
import "./globals.css";

// Root layout: html/body, the global metadata defaults and analytics only.
// Chrome lives in the route groups — (app) for the product, (blog) for the site.
export const metadata: Metadata = defaultMetadata;

export const viewport: Viewport = {
  width: "device-width",
  initialScale: 1,
  themeColor: [
    { media: "(prefers-color-scheme: light)", color: "#f5f6f9" },
    { media: "(prefers-color-scheme: dark)", color: "#0b0f18" },
  ],
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    // suppressHydrationWarning: the boot script sets data-theme before React runs.
    <html lang="fa" dir="rtl" suppressHydrationWarning>
      <head>
        <script dangerouslySetInnerHTML={{ __html: THEME_BOOT_SCRIPT }} />
      </head>
      <body>
        <div className="sg-blobs" aria-hidden="true"><i /></div>
        <div className="sg-app">{children}</div>
        <Analytics />
      </body>
    </html>
  );
}
