import type { Metadata } from "next";
import { notFound } from "next/navigation";
import PostGrid from "@/components/blog/PostGrid";
import { getAuthor } from "@/lib/blog";
import { blogAbsolute } from "@/lib/seo";

export const revalidate = 300;

export async function generateMetadata({ params }: { params: { id: string } }): Promise<Metadata> {
  const page = await getAuthor(params.id);
  return {
    title: page?.author.displayName ?? "نویسنده",
    description: page?.author.bio ?? undefined,
    alternates: { canonical: blogAbsolute(`/blog/author/${params.id}`) },
  };
}

export default async function AuthorPage({ params }: { params: { id: string } }) {
  const page = await getAuthor(params.id);
  if (!page) notFound();
  const { author, posts } = page;

  return (
    <>
      <section className="blog-hero">
        <h1>{author.displayName}</h1>
        {author.jobTitle && <p className="post-meta">{author.jobTitle}</p>}
        {author.bio && <p>{author.bio}</p>}
        <div className="post-meta" style={{ marginTop: 8 }}>
          {author.websiteUrl && <a href={author.websiteUrl} rel="me nofollow noopener">وب‌سایت</a>}
          {author.twitterHandle && <a href={`https://twitter.com/${author.twitterHandle}`} rel="me nofollow noopener">توییتر</a>}
          {author.linkedinUrl && <a href={author.linkedinUrl} rel="me nofollow noopener">لینکدین</a>}
        </div>
      </section>
      <PostGrid posts={posts} empty="این نویسنده هنوز مطلبی منتشر نکرده است." />
    </>
  );
}