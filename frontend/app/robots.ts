import type { MetadataRoute } from "next";
import { absolute } from "@/lib/seo";

// The product surface is crawlable at the top level; the signed-in application
// and the account flows are not (they need a session and add no index value).
const PRIVATE = [
  "/dashboard",
  "/accounting",
  "/inventory",
  "/trade",
  "/crm",
  "/hr",
  "/office",
  "/import",
  "/agents",
  "/automations",
  "/status",
  "/support",
  "/billing",
  "/login",
  "/editor",
];

export default function robots(): MetadataRoute.Robots {
  return {
    rules: [{ userAgent: "*", allow: "/", disallow: PRIVATE }],
    sitemap: absolute("/sitemap.xml"),
    host: absolute("/"),
  };
}
