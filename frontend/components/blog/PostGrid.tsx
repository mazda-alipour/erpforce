// PostGrid: shared listing used by home, category, tag, search and author pages.
import PostCard from "@/components/blog/PostCard";
import type { PostCard as Card } from "@/lib/blog";

export default function PostGrid({ posts, empty = "هنوز مطلبی منتشر نشده است." }: { posts: Card[]; empty?: string }) {
  if (posts.length === 0) {
    return <p className="post-meta">{empty}</p>;
  }
  return (
    <div className="post-grid">
      {posts.map((post) => (
        <PostCard key={`${post.categorySlug ?? "post"}/${post.slug}`} post={post} />
      ))}
    </div>
  );
}
