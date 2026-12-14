// PostEngagement: registers one view on mount and offers a like button.
// Fired from the client so bots and prefetches do not inflate the counter.
"use client";

import { useEffect, useState } from "react";
import { API_BASE } from "@/lib/api";
import { toPersianDigits } from "@/lib/jalali";

export default function PostEngagement({ slug, likes }: { slug: string; likes: number }) {
  const [likeCount, setLikeCount] = useState(likes);
  const [liked, setLiked] = useState(false);

  useEffect(() => {
    const key = `erp.blog.viewed.${slug}`;
    if (sessionStorage.getItem(key)) return;
    sessionStorage.setItem(key, "1");
    fetch(`${API_BASE}/blog/public/posts/${encodeURIComponent(slug)}/view`, { method: "POST" }).catch(() => {});
  }, [slug]);

  async function like() {
    if (liked) return;
    setLiked(true);
    try {
      const response = await fetch(`${API_BASE}/blog/public/posts/${encodeURIComponent(slug)}/like`, { method: "POST" });
      if (!response.ok) throw new Error();
      const payload = await response.json();
      setLikeCount(payload.likeCount);
    } catch {
      setLiked(false);
    }
  }

  return (
    <button className="btn secondary" onClick={like} disabled={liked} aria-pressed={liked}>
      ♥ {toPersianDigits(likeCount)}
    </button>
  );
}
