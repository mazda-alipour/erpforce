import type { Metadata } from "next";
import { notFound } from "next/navigation";
import Pager from "@/components/blog/Pager";
import PostGrid from "@/components/blog/PostGrid";
import { listCategories, listPosts } from "@/lib/blog";
import { blogAbsolute } from "@/lib/seo";

export const revalidate = 300;

export async function generateMetadata({ params }: { params: { category: string } }): Promise<Metadata> {
  const category = (await listCategories()).find((item) => item.slug === params.category);
  return {
    title: category?.name ?? "دسته‌بندی",
    description: category?.description ?? undefined,
    alternates: { canonical: blogAbsolute(`/blog/category/${params.category}`) },
  };
}

export default async function CategoryPage({
  params,
  searchParams,
}: {
  params: { category: string };
  searchParams: { page?: string };
}) {
  const category = (await listCategories()).find((item) => item.slug === params.category);
  if (!category) notFound();
  const page = Math.max(0, Number.parseInt(searchParams.page || "0", 10) || 0);
  const result = await listPosts({ category: params.category, page, size: 12 });

  return (
    <>
      <section className="blog-hero">
        <h1>{category.name}</h1>
        {category.description && <p>{category.description}</p>}
      </section>
      <PostGrid posts={result.content} />
      <Pager base={`/blog/category/${params.category}`} page={result.page} totalPages={result.totalPages} />
    </>
  );
}