// blog.ts: typed, cached access to the public blog API.
//
// All reads go through the gateway's token-free public route
// (/api/v1/blog/public/**), so the same code works on the server (sitemap, RSS,
// metadata, rendered pages) and in the browser (client components).
//
// Server-side, BLOG_API_BASE should point at the gateway on the docker network
// (http://core:8080/api/v1); in the browser NEXT_PUBLIC_API_BASE is used.
import { BLOG_URL } from "@/lib/seo";

const API_BASE = (
  process.env.BLOG_API_BASE ||
  process.env.NEXT_PUBLIC_API_BASE ||
  "http://localhost:8080/api/v1"
).replace(/\/$/, "");

export interface Tag {
  slug: string;
  name: string;
}

export interface PostCard {
  slug: string;
  title: string;
  excerpt: string | null;
  coverImageUrl: string | null;
  coverImageAlt: string | null;
  categorySlug: string | null;
  tags: Tag[];
  authorName: string | null;
  featured: boolean;
  readingMinutes: number;
  viewCount: number;
  likeCount: number;
  publishedAt: string | null;
  updatedAt: string | null;
}

export interface Post extends PostCard {
  id: string;
  subtitle: string | null;
  bodyHtml: string;
  coverWidth: number | null;
  coverHeight: number | null;
  allowComments: boolean;
  status: string;
  visibility: string;
  seoTitle: string | null;
  seoDescription: string | null;
  canonicalUrl: string | null;
  ogImageUrl: string | null;
}

export interface Category {
  slug: string;
  name: string;
  description: string | null;
  sortOrder: number;
}

export interface Author {
  userId: string;
  kind: string;
  status: string;
  displayName: string | null;
  bio: string | null;
  avatarUrl: string | null;
  jobTitle: string | null;
  websiteUrl: string | null;
  twitterHandle: string | null;
  linkedinUrl: string | null;
}

export interface Comment {
  id: string;
  parentId: string | null;
  authorName: string;
  body: string;
  createdAt: string;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

/**
 * Next hands dynamic route segments back still percent-encoded, so a Persian
 * slug arrives as "%D8%A7...". Decode before matching (a stray "%" is left as-is).
 */
export function decodeSegment(segment: string): string {
  try {
    return decodeURIComponent(segment);
  } catch {
    return segment;
  }
}

/** URL segment used for a post without a category, so links always resolve. */
export const UNCATEGORIZED = "post";

/** Canonical path of a post inside the blog. */
export function postPath(post: { categorySlug: string | null; slug: string }): string {
  return `/blog/${post.categorySlug || UNCATEGORIZED}/${post.slug}`;
}

async function getJson<T>(path: string, revalidate = 60): Promise<T | null> {
  try {
    const response = await fetch(`${API_BASE}${path}`, {
      headers: { Accept: "application/json" },
      // revalidate <= 0 means "always fresh": used by the taxonomy lookups so a
      // category or tag created a moment ago is reachable immediately.
      ...(revalidate > 0 ? { next: { revalidate } } : { cache: "no-store" as const }),
    });
    if (!response.ok) return null;
    return (await response.json()) as T;
  } catch {
    // A blog must render even when the API is briefly unavailable.
    return null;
  }
}

export async function listPosts(params: {
  category?: string;
  tag?: string;
  page?: number;
  size?: number;
} = {}): Promise<Page<PostCard>> {
  const query = new URLSearchParams();
  if (params.category) query.set("category", params.category);
  if (params.tag) query.set("tag", params.tag);
  query.set("page", String(params.page ?? 0));
  query.set("size", String(params.size ?? 12));
  const body = await getJson<Page<PostCard>>(`/blog/public/posts?${query}`);
  return body ?? { content: [], page: 0, size: 12, totalElements: 0, totalPages: 0 };
}

export function getPost(slug: string): Promise<Post | null> {
  return getJson<Post>(`/blog/public/posts/${encodeURIComponent(slug)}`);
}

export async function searchPosts(query: string, page = 0, size = 12): Promise<Page<PostCard>> {
  const params = new URLSearchParams({ q: query, page: String(page), size: String(size) });
  const body = await getJson<Page<PostCard>>(`/blog/public/search?${params}`, 30);
  return body ?? { content: [], page: 0, size, totalElements: 0, totalPages: 0 };
}

export async function listCategories(): Promise<Category[]> {
  return (await getJson<Category[]>("/blog/public/categories", 300)) ?? [];
}

export async function listTags(): Promise<Tag[]> {
  return (await getJson<Tag[]>("/blog/public/tags", 300)) ?? [];
}

/**
 * Fresh lookup for a single category/tag: the cached list can lag behind the
 * editor by the nav's revalidate window, which would 404 a brand-new slug.
 */
export async function findCategory(slug: string): Promise<Category | null> {
  const fresh = (await getJson<Category[]>("/blog/public/categories", 0)) ?? [];
  return fresh.find((category) => category.slug === slug) ?? null;
}

export async function findTag(slug: string): Promise<Tag | null> {
  const fresh = (await getJson<Tag[]>("/blog/public/tags", 0)) ?? [];
  return fresh.find((tag) => tag.slug === slug) ?? null;
}

export async function getComments(slug: string): Promise<Comment[]> {
  return (await getJson<Comment[]>(`/blog/public/posts/${encodeURIComponent(slug)}/comments`, 30)) ?? [];
}

export function getAuthor(userId: string): Promise<{ author: Author; posts: PostCard[] } | null> {
  return getJson<{ author: Author; posts: PostCard[] }>(
    `/blog/public/authors/${encodeURIComponent(userId)}`,
    300,
  );
}

/** Absolute URL of a post (used by sitemap, RSS and canonical tags). */
export function postUrl(post: { categorySlug: string | null; slug: string }): string {
  return `${BLOG_URL}${postPath(post)}`;
}
