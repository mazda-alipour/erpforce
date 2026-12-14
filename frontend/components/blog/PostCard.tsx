// PostCard: the list/search tile. Server component — no client state.
import Link from "next/link";
import { postPath, type PostCard as Card } from "@/lib/blog";
import { formatJalali, toPersianDigits } from "@/lib/jalali";

export default function PostCard({ post }: { post: Card }) {
  const href = postPath(post);
  return (
    <article className="post-card">
      <Link href={href} aria-label={post.title}>
        {post.coverImageUrl ? (
          // Plain <img>: covers come from arbitrary https hosts, so there is no
          // build-time allow-list to maintain and no optimiser round-trip.
          <img className="cover" src={post.coverImageUrl} alt={post.coverImageAlt || post.title} loading="lazy" />
        ) : (
          <span className="cover" aria-hidden="true" />
        )}
      </Link>
      <div className="body">
        <h3><Link href={href}>{post.title}</Link></h3>
        {post.excerpt && <p>{post.excerpt}</p>}
        <div className="post-meta">
          {post.authorName && <span>{post.authorName}</span>}
          {post.publishedAt && <time dateTime={post.publishedAt}>{formatJalali(post.publishedAt)}</time>}
          <span>{toPersianDigits(post.readingMinutes)} دقیقه مطالعه</span>
          {post.viewCount > 0 && <span>{toPersianDigits(post.viewCount)} بازدید</span>}
        </div>
      </div>
    </article>
  );
}
