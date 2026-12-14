import type { Metadata } from "next";
import Pager from "@/components/blog/Pager";
import PostGrid from "@/components/blog/PostGrid";
import SearchBox from "@/components/blog/SearchBox";
import { searchPosts } from "@/lib/blog";
import { blogAbsolute } from "@/lib/seo";

export const metadata: Metadata = {
  title: "جستجو",
  robots: { index: false, follow: true },
  alternates: { canonical: blogAbsolute("/blog/search") },
};

export default async function SearchPage({
  searchParams,
}: {
  searchParams: { q?: string; page?: string };
}) {
  const query = (searchParams.q || "").trim();
  const page = Math.max(0, Number.parseInt(searchParams.page || "0", 10) || 0);
  const result = query
    ? await searchPosts(query, page, 12)
    : { content: [], page: 0, size: 12, totalElements: 0, totalPages: 0 };

  return (
    <>
      <section className="blog-hero">
        <h1>جستجو در وبلاگ</h1>
        <SearchBox initial={query} />
        {query && <p className="post-meta">{result.totalElements} نتیجه برای «{query}»</p>}
      </section>
      {query ? (
        <>
          <PostGrid posts={result.content} empty="نتیجه‌ای یافت نشد." />
          <Pager
            base={`/blog/search?q=${encodeURIComponent(query)}`}
            page={result.page}
            totalPages={result.totalPages}
          />
        </>
      ) : (
        <p className="post-meta">عبارتی برای جستجو وارد کنید.</p>
      )}
    </>
  );
}