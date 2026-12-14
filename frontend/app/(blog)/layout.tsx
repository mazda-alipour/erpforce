// (blog) layout: the public blog chrome.
//
// Its own layout so the marketing/editorial surface never shows the signed-in
// application navigation. Server-rendered apart from the theme toggle.
import type { Metadata } from "next";
import Link from "next/link";
import Brand from "@/components/Brand";
import ThemeToggle from "@/components/ThemeToggle";
import { listCategories } from "@/lib/blog";
import { BLOG_URL, SITE_NAME } from "@/lib/seo";

export const metadata: Metadata = {
  title: { default: `وبلاگ ${SITE_NAME}`, template: `%s | وبلاگ ${SITE_NAME}` },
  alternates: { canonical: `${BLOG_URL}/blog`, types: { "application/rss+xml": `${BLOG_URL}/rss.xml` } },
};

export default async function BlogLayout({ children }: { children: React.ReactNode }) {
  const categories = await listCategories();
  return (
    <>
      <a className="skip-link" href="#content">رفت‌ن به محتوا</a>
      <header className="blogbar">
        <Brand href="/blog" />
        <nav aria-label="ناوبری وبلاگ">
          <Link href="/blog">خانه</Link>
          {categories.slice(0, 6).map((category) => (
            <Link key={category.slug} href={`/blog/category/${category.slug}`}>{category.name}</Link>
          ))}
          <Link href="/blog/tags">برچسب‌ها</Link>
          <Link href="/rss.xml">RSS</Link>
          <Link href="/">سامانه</Link>
        </nav>
        <ThemeToggle />
      </header>
      <main id="content" className="container sg-main">{children}</main>
      <footer className="site">وبلاگ {SITE_NAME} — مقالات، راهنما و اخبار محصول</footer>
    </>
  );
}
