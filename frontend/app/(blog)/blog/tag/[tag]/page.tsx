import type { Metadata } from "next";
import Pager from "@/components/blog/Pager";
import PostGrid from "@/components/blog/PostGrid";
import { listPosts, listTags } from "@/lib/blog";
import { blogAbsolute } from "@/lib/seo";

export const revalidate = 300;

export async function generateMetadata({ params }: { params: { tag: string } }): Promise<Metadata> {
  const tag = (await listTags()).find((item) => item.slug === params.tag);
  return {
    title: tag ? `برچسب ${tag.name}` : "برچسب",
    alternates: { canonical: blogAbsolute(`/blog/tag/${params.tag}`) },
  };
}

export default async function TagPage({
  params,
  searchParams,
}: {
  params: { tag: string };
  searchParams: { page?: string };
}) {
  const tag = (await listTags()).find((item) => item.slug === params.tag);
  const page = Math.max(0, Number.parseInt(searchParams.page || "0", 10) || 0);
  const result = await listPosts({ tag: params.tag, page, size: 12 });

  return (
    <>
      <section className="blog-hero">
        <h1>برچسب: {tag?.name ?? params.tag}</h1>
      </section>
      <PostGrid posts={result.content} />
      <Pager base={`/blog/tag/${params.tag}`} page={result.page} totalPages={result.totalPages} />
    </>
  );
}