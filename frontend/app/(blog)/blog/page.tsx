import type { Metadata } from "next";
import Link from "next/link";
import NewsletterForm from "@/components/blog/NewsletterForm";
import Pager from "@/components/blog/Pager";
import PostGrid from "@/components/blog/PostGrid";
import SearchBox from "@/components/blog/SearchBox";
import { listPosts } from "@/lib/blog";
import { blogAbsolute, SITE_DESCRIPTION } from "@/lib/seo";

export const revalidate = 300;

export const metadata: Metadata = {
  title: "وبلاگ",
  description: SITE_DESCRIPTION,
  alternates: { canonical: blogAbsolute("/blog") },
};

export default async function BlogIndex({ searchParams }: { searchParams: { page?: string } }) {
  const page = Math.max(0, Number.parseInt(searchParams.page || "0", 10) || 0);
  const result = await listPosts({ page, size: 12 });
  const [featured, ...rest] = result.content;

  return (
    <>
      <section className="blog-hero">
        <h1>وبلاگ و دانش‌نامه</h1>
        <p>راهنماها، تجربه‌ها و اخبار محصول؛ نوشته‌ی تیم ما و نویسندگان تاییدشده.</p>
        <div style={{ marginTop: 16, display: "grid", gap: 12, maxWidth: 560 }}>
          <SearchBox />
          <NewsletterForm compact />
        </div>
      </section>

      {featured && (
        <section style={{ marginBottom: 28 }}>
          <h2 style={{ fontSize: 18 }}>مطلب ویژه</h2>
          <PostGrid posts={[featured]} />
        </section>
      )}

      <section>
        <h2 style={{ fontSize: 18 }}>تازه‌ترین مطالب</h2>
        <PostGrid posts={rest.length > 0 ? rest : result.content} />
        <Pager base="/blog" page={result.page} totalPages={result.totalPages} />
      </section>

      <section style={{ marginTop: 28 }} className="panel">
        <h2>عضویت در خبرنامه</h2>
        <p className="post-meta">مقالات تازه را در ایمیل خود دریافت کنید. اشتراک با تایید ایمیل فعال می‌شود.</p>
        <NewsletterForm />
        <p className="post-meta"><Link href="/blog/tags">همه‌ی برچسب‌ها</Link></p>
      </section>
    </>
  );
}