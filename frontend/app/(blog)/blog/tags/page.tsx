import type { Metadata } from "next";
import Link from "next/link";
import { listTags } from "@/lib/blog";
import { blogAbsolute } from "@/lib/seo";

export const revalidate = 300;

export const metadata: Metadata = {
  title: "برچسب‌ها",
  alternates: { canonical: blogAbsolute("/blog/tags") },
};

export default async function TagsPage() {
  const tags = await listTags();
  return (
    <>
      <section className="blog-hero">
        <h1>برچسب‌ها</h1>
        <p>موضوع‌ها را بر اساس برچسب دنبال کنید.</p>
      </section>
      <div className="tag-list">
        {tags.length === 0 && <p className="post-meta">برچسبی ثبت نشده است.</p>}
        {tags.map((tag) => (
          <Link key={tag.slug} href={`/blog/tag/${tag.slug}`}>{tag.name}</Link>
        ))}
      </div>
    </>
  );
}