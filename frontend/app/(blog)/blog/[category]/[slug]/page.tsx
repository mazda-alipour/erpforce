import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import CommentForm from "@/components/blog/CommentForm";
import JsonLd from "@/components/blog/JsonLd";
import NewsletterForm from "@/components/blog/NewsletterForm";
import PostEngagement from "@/components/blog/PostEngagement";
import { decodeSegment, getComments, getPost, postPath, type Comment } from "@/lib/blog";
import { formatJalali, toPersianDigits } from "@/lib/jalali";
import { articleJsonLd, articleMetadata, breadcrumbJsonLd } from "@/lib/seo";

// Revalidate periodically; a new comment or an edit shows up within a minute.
export const revalidate = 60;

export async function generateMetadata({ params }: { params: { category: string; slug: string } }): Promise<Metadata> {
  const post = await getPost(decodeSegment(params.slug));
  if (!post) return { title: "مطلب یافت نشد", robots: { index: false, follow: false } };
  return articleMetadata({
    title: post.seoTitle || post.title,
    description: post.seoDescription || post.excerpt,
    path: postPath(post),
    image: post.ogImageUrl || post.coverImageUrl,
    publishedAt: post.publishedAt,
    updatedAt: post.updatedAt,
    author: post.authorName,
    noindex: post.visibility !== "PUBLIC",
  });
}

function CommentThread({ comments }: { comments: Comment[] }) {
  const roots = comments.filter((comment) => !comment.parentId);
  const repliesOf = (id: string) => comments.filter((comment) => comment.parentId === id);
  return (
    <>
      {comments.length === 0 && <p className="post-meta">هنوز دیدگاهی ثبت نشده است.</p>}
      {roots.map((comment) => (
        <div key={comment.id} className="comment">
          <div className="who">{comment.authorName} · {formatJalali(comment.createdAt)}</div>
          <p>{comment.body}</p>
          {repliesOf(comment.id).map((reply) => (
            <div key={reply.id} className="comment reply">
              <div className="who">{reply.authorName} · {formatJalali(reply.createdAt)}</div>
              <p>{reply.body}</p>
            </div>
          ))}
        </div>
      ))}
    </>
  );
}

export default async function PostPage({ params }: { params: { category: string; slug: string } }) {
  const post = await getPost(decodeSegment(params.slug));
  if (!post) notFound();
  const comments = post.allowComments ? await getComments(decodeSegment(params.slug)) : [];
  const path = postPath(post);

  return (
    <>
      <JsonLd
        data={articleJsonLd({
          title: post.seoTitle || post.title,
          description: post.seoDescription || post.excerpt,
          path,
          image: post.ogImageUrl || post.coverImageUrl,
          publishedAt: post.publishedAt,
          updatedAt: post.updatedAt,
          author: post.authorName,
        })}
      />
      <JsonLd
        data={breadcrumbJsonLd([
          { name: "وبلاگ", path: "/blog" },
          ...(post.categorySlug ? [{ name: post.categorySlug, path: `/blog/category/${post.categorySlug}` }] : []),
          { name: post.title, path },
        ])}
      />

      <article className="article">
        <header>
          {post.categorySlug && <Link href={`/blog/category/${post.categorySlug}`} className="badge">{post.categorySlug}</Link>}
          <h1>{post.title}</h1>
          {post.subtitle && <p className="post-meta">{post.subtitle}</p>}
          <div className="post-meta">
            {post.authorName && <span>{post.authorName}</span>}
            {post.publishedAt && <time dateTime={post.publishedAt}>{formatJalali(post.publishedAt)}</time>}
            <span>{toPersianDigits(post.readingMinutes)} دقیقه مطالعه</span>
            <span>{toPersianDigits(post.viewCount)} بازدید</span>
          </div>
        </header>

        {post.coverImageUrl && (
          <img className="cover" src={post.coverImageUrl} alt={post.coverImageAlt || post.title} width={post.coverWidth || undefined} height={post.coverHeight || undefined} />
        )}

        {/* bodyHtml is sanitised by the blog service on write (allow-list of tags/attributes). */}
        <div className="prose" dangerouslySetInnerHTML={{ __html: post.bodyHtml }} />

        {post.tags.length > 0 && (
          <div className="tag-list" style={{ marginTop: 22 }}>
            {post.tags.map((tag) => (
              <Link key={tag.slug} href={`/blog/tag/${tag.slug}`}>{tag.name}</Link>
            ))}
          </div>
        )}

        <div style={{ marginTop: 20 }}>
          <PostEngagement slug={post.slug} likes={post.likeCount} />
        </div>

        {post.allowComments && (
          <section className="comments">
            <h2>دیدگاه‌ها ({toPersianDigits(comments.length)})</h2>
            <p className="post-meta">دیدگاه‌ها پس از بازبینی منتشر می‌شوند.</p>
            <CommentThread comments={comments} />
            <CommentForm slug={post.slug} />
          </section>
        )}

        <section className="panel" style={{ marginTop: 28 }}>
          <h2>خبرنامه</h2>
          <NewsletterForm />
        </section>
      </article>
    </>
  );
}