// blogAdmin: the authenticated editorial API (authoring, review, moderation,
// authors, taxonomy, newsletter). All calls go through the gateway with a JWT;
// fine-grained rights (blog.write / blog.review / blog.admin) are enforced by
// the blog service, so a forbidden action surfaces as a normal ApiError.
import { api } from "@/lib/api";
import type { Category, Tag } from "@/lib/blog";

const BASE = "/blog";

export interface AdminPost {
  id: string;
  slug: string;
  title: string;
  subtitle: string | null;
  excerpt: string | null;
  bodyHtml: string;
  coverImageUrl: string | null;
  coverImageAlt: string | null;
  coverWidth: number | null;
  coverHeight: number | null;
  categorySlug: string | null;
  tags: Tag[];
  authorName: string | null;
  status: string;
  visibility: string;
  featured: boolean;
  allowComments: boolean;
  readingMinutes: number;
  viewCount: number;
  likeCount: number;
  seoTitle: string | null;
  seoDescription: string | null;
  canonicalUrl: string | null;
  ogImageUrl: string | null;
  rejectionReason: string | null;
  scheduledAt: string | null;
  publishedAt: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface Revision {
  versionNo: number;
  title: string;
  bodyHtml: string;
  editedBy: string;
  changeNote: string | null;
  createdAt: string;
}

export interface ModeratedComment {
  id: string;
  postId: string;
  parentId: string | null;
  authorName: string;
  authorEmail: string | null;
  body: string;
  status: string;
  createdAt: string;
  moderatedAt: string | null;
}

export interface AuthorViewShape {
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
  approvedAt: string | null;
}

export interface Subscriber {
  email: string;
  status: string;
  createdAt: string;
  confirmedAt: string | null;
}

export interface Suggestion {
  kind: string;
  value: string;
  tags: string[] | null;
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface WritePayload {
  title: string;
  subtitle?: string | null;
  excerpt?: string | null;
  bodyHtml: string;
  coverImageUrl?: string | null;
  coverImageAlt?: string | null;
  coverWidth?: number | null;
  coverHeight?: number | null;
  categorySlug?: string | null;
  tags?: string[];
  allowComments?: boolean;
  seoTitle?: string | null;
  seoDescription?: string | null;
  canonicalUrl?: string | null;
  ogImageUrl?: string | null;
  slug?: string | null;
  visibility?: string;
  featured?: boolean;
  scheduledAt?: string | null;
}

export interface ProfilePayload {
  displayName: string;
  bio?: string | null;
  avatarUrl?: string | null;
  jobTitle?: string | null;
  websiteUrl?: string | null;
  twitterHandle?: string | null;
  linkedinUrl?: string | null;
}

export const blogAdmin = {
  myPosts: () => api<AdminPost[]>(`${BASE}/posts`),
  post: (id: string) => api<AdminPost>(`${BASE}/posts/${id}`),
  create: (payload: WritePayload) =>
    api<AdminPost>(`${BASE}/posts`, { method: "POST", body: JSON.stringify(payload) }),
  update: (id: string, payload: WritePayload) =>
    api<AdminPost>(`${BASE}/posts/${id}`, { method: "PUT", body: JSON.stringify(payload) }),
  submit: (id: string) => api<AdminPost>(`${BASE}/posts/${id}/submit`, { method: "POST" }),
  revisions: (id: string) => api<Revision[]>(`${BASE}/posts/${id}/revisions`),
  assist: (kind: string, title: string, bodyHtml: string) =>
    api<Suggestion>(`${BASE}/assist`, { method: "POST", body: JSON.stringify({ kind, title, bodyHtml }) }),

  categories: () => api<Category[]>(`${BASE}/categories`),
  createCategory: (body: { name: string; description?: string | null; sortOrder: number }) =>
    api<Category>(`${BASE}/categories`, { method: "POST", body: JSON.stringify(body) }),
  updateCategory: (slug: string, body: { name: string; description?: string | null; sortOrder: number }) =>
    api<Category>(`${BASE}/categories/${slug}`, { method: "PUT", body: JSON.stringify(body) }),
  tags: () => api<(Tag & { publishedPosts: number })[]>(`${BASE}/tags`),
  createTag: (name: string) => api<Tag>(`${BASE}/tags`, { method: "POST", body: JSON.stringify({ name }) }),
  deleteTag: (slug: string) => api<void>(`${BASE}/tags/${slug}`, { method: "DELETE" }),

  reviewQueue: (status = "IN_REVIEW") => api<Page<AdminPost>>(`${BASE}/review/queue?status=${status}`),
  decide: (id: string, action: string, note?: string, scheduledAt?: string | null) =>
    api<AdminPost>(`${BASE}/review/${id}/decide`, {
      method: "POST",
      body: JSON.stringify({ action, note, scheduledAt }),
    }),

  commentQueue: (status = "PENDING") =>
    api<Page<ModeratedComment>>(`${BASE}/comments/queue?status=${status}`),
  moderate: (id: string, status: string) =>
    api<ModeratedComment>(`${BASE}/comments/${id}/moderate`, { method: "POST", body: JSON.stringify({ status }) }),

  authors: () => api<AuthorViewShape[]>(`${BASE}/authors`),
  pendingAuthors: () => api<AuthorViewShape[]>(`${BASE}/authors/pending`),
  approveAuthor: (userId: string) => api<AuthorViewShape>(`${BASE}/authors/${userId}/approve`, { method: "POST" }),
  suspendAuthor: (userId: string) => api<AuthorViewShape>(`${BASE}/authors/${userId}/suspend`, { method: "POST" }),
  promoteAuthor: (userId: string) => api<AuthorViewShape>(`${BASE}/authors/${userId}/promote`, { method: "POST" }),

  profile: () => api<AuthorViewShape>(`${BASE}/author/profile`),
  register: (displayName: string) =>
    api<AuthorViewShape>(`${BASE}/author/register`, { method: "POST", body: JSON.stringify({ displayName }) }),
  updateProfile: (payload: ProfilePayload) =>
    api<AuthorViewShape>(`${BASE}/author/profile`, { method: "PUT", body: JSON.stringify(payload) }),

  subscribers: (status?: string) =>
    api<Page<Subscriber>>(`${BASE}/newsletter${status ? `?status=${status}` : ""}`),
  subscribersCsvUrl: () => `${BASE}/newsletter/export.csv`,
  stats: () => api<Record<string, number>>(`${BASE}/stats`),
};
