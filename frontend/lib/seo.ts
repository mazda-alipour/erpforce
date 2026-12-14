// seo.ts: one source for canonical URLs, metadata defaults and JSON-LD.
//
// Every absolute URL is derived from NEXT_PUBLIC_SITE_URL / NEXT_PUBLIC_BLOG_URL,
// so switching domains is an env change, never a code change.
import type { Metadata } from "next";

export const SITE_URL = (process.env.NEXT_PUBLIC_SITE_URL || "http://localhost:3000").replace(/\/$/, "");
export const BLOG_URL = (process.env.NEXT_PUBLIC_BLOG_URL || `${SITE_URL}/blog`).replace(/\/$/, "");
export const SITE_NAME = process.env.NEXT_PUBLIC_SITE_NAME || "سامانه ERP ایرانی";
export const SITE_DESCRIPTION =
  process.env.NEXT_PUBLIC_SITE_DESCRIPTION ||
  "ERP یکپارچه برای کسب‌وکارهای ایرانی: حسابداری، انبار، بازرگانی، CRM، منابع انسانی و اتوماسیون اداری";

export const LOCALE = "fa_IR";

/** Absolute URL for a path that belongs to the product site. */
export function absolute(path = "/"): string {
  return `${SITE_URL}${path.startsWith("/") ? path : `/${path}`}`;
}

/** Absolute URL for a path that belongs to the blog. */
export function blogAbsolute(path = "/"): string {
  const clean = path === "/" ? "" : path.startsWith("/") ? path : `/${path}`;
  return `${BLOG_URL}${clean}`;
}

export const defaultMetadata: Metadata = {
  metadataBase: new URL(SITE_URL),
  title: { default: SITE_NAME, template: `%s | ${SITE_NAME}` },
  description: SITE_DESCRIPTION,
  applicationName: SITE_NAME,
  alternates: { canonical: "/" },
  openGraph: {
    type: "website",
    locale: LOCALE,
    siteName: SITE_NAME,
    url: SITE_URL,
    title: SITE_NAME,
    description: SITE_DESCRIPTION,
  },
  twitter: { card: "summary_large_image", title: SITE_NAME, description: SITE_DESCRIPTION },
  robots: { index: true, follow: true },
};

/** Per-page metadata for a blog entry, including the OpenGraph article fields. */
export function articleMetadata(input: {
  title: string;
  description?: string | null;
  path: string;
  image?: string | null;
  publishedAt?: string | null;
  updatedAt?: string | null;
  author?: string | null;
  noindex?: boolean;
}): Metadata {
  const url = blogAbsolute(input.path);
  return {
    title: input.title,
    description: input.description || undefined,
    alternates: { canonical: url },
    robots: input.noindex ? { index: false, follow: true } : { index: true, follow: true },
    openGraph: {
      type: "article",
      url,
      title: input.title,
      description: input.description || undefined,
      siteName: SITE_NAME,
      locale: LOCALE,
      images: input.image ? [{ url: input.image }] : undefined,
      publishedTime: input.publishedAt || undefined,
      modifiedTime: input.updatedAt || undefined,
      authors: input.author ? [input.author] : undefined,
    },
    twitter: {
      card: "summary_large_image",
      title: input.title,
      description: input.description || undefined,
      images: input.image ? [input.image] : undefined,
    },
  };
}

/** JSON-LD for an article (schema.org/BlogPosting). */
export function articleJsonLd(input: {
  title: string;
  description?: string | null;
  path: string;
  image?: string | null;
  publishedAt?: string | null;
  updatedAt?: string | null;
  author?: string | null;
}) {
  return {
    "@context": "https://schema.org",
    "@type": "BlogPosting",
    headline: input.title,
    description: input.description || undefined,
    image: input.image ? [input.image] : undefined,
    datePublished: input.publishedAt || undefined,
    dateModified: input.updatedAt || input.publishedAt || undefined,
    author: input.author ? { "@type": "Person", name: input.author } : undefined,
    mainEntityOfPage: { "@type": "WebPage", "@id": blogAbsolute(input.path) },
    inLanguage: "fa-IR",
  };
}

/** JSON-LD breadcrumb trail (categories, tags, posts). */
export function breadcrumbJsonLd(items: { name: string; path: string }[]) {
  return {
    "@context": "https://schema.org",
    "@type": "BreadcrumbList",
    itemListElement: items.map((item, index) => ({
      "@type": "ListItem",
      position: index + 1,
      name: item.name,
      item: blogAbsolute(item.path),
    })),
  };
}
