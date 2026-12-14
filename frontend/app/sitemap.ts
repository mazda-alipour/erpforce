import type { MetadataRoute } from "next";
import { listCategories, listPosts, listTags, postPath } from "@/lib/blog";
import { absolute, blogAbsolute } from "@/lib/seo";

// Built from live data: never pre-render an empty feed/sitemap.
export const dynamic = "force-dynamic";

// Product pages that should be indexed.
const STATIC_PAGES: [string, number][] = [
  ["/", 1],
  ["/login", 0.5],
  ["/billing", 0.6],
];

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const entries: MetadataRoute.Sitemap = STATIC_PAGES.map(([path, priority]) => ({
    url: absolute(path),
    changeFrequency: "weekly",
    priority,
  }));

  // Blog: every published post (paged until exhausted), plus categories and tags.
  const posts = [];
  let page = 0;
  for (;;) {
    const result = await listPosts({ page, size: 50 });
    posts.push(...result.content);
    if (page + 1 >= result.totalPages || result.content.length === 0) break;
    page += 1;
  }

  for (const post of posts) {
    entries.push({
      url: blogAbsolute(postPath(post)),
      lastModified: post.updatedAt || post.publishedAt || undefined,
      changeFrequency: "monthly",
      priority: 0.8,
    });
  }

  entries.push({ url: blogAbsolute("/blog"), changeFrequency: "daily", priority: 0.9 });

  const [categories, tags] = await Promise.all([listCategories(), listTags()]);
  for (const category of categories) {
    entries.push({ url: blogAbsolute(`/blog/category/${category.slug}`), changeFrequency: "weekly", priority: 0.6 });
  }
  for (const tag of tags) {
    entries.push({ url: blogAbsolute(`/blog/tag/${tag.slug}`), changeFrequency: "weekly", priority: 0.4 });
  }

  return entries;
}
