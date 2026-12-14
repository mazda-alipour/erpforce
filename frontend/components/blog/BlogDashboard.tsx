// BlogDashboard: the authoring home — my posts, my profile, and the entry
// points into review, moderation, authors, taxonomy and the newsletter.
"use client";

import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { IconMail, IconNews, IconOrg, IconPen, IconUsers } from "@/components/Icons";
import { formatJalali } from "@/lib/jalali";
import { blogAdmin, type AdminPost, type AuthorViewShape } from "@/lib/blogAdmin";

export default function BlogDashboard() {
  const [profile, setProfile] = useState<AuthorViewShape | null>(null);
  const [posts, setPosts] = useState<AdminPost[]>([]);
  const [displayName, setDisplayName] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setError("");
    try {
      setProfile(await blogAdmin.profile());
      setPosts(await blogAdmin.myPosts());
    } catch (exc) {
      // No profile yet is the normal first visit: show the registration form.
      setProfile(null);
      setError("");
      void exc;
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  async function register(event: React.FormEvent) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      await blogAdmin.register(displayName);
      await load();
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <h1>وبلاگ</h1>

      <section className="panel">
        <h2>پروفایل نویسندگی</h2>
        {profile ? (
          <p className="post-meta">
            {profile.displayName} — نوع: {profile.kind} — وضعیت: {profile.status}
            {profile.status !== "APPROVED" && " (پس از تایید مدیر می‌توانید بنویسید)"}
          </p>
        ) : (
          <form onSubmit={register} style={{ display: "flex", gap: 8, flexWrap: "wrap" }}>
            <input aria-label="نام نمایشی" placeholder="نام نمایشی شما" required value={displayName} onChange={(e) => setDisplayName(e.target.value)} />
            <button className="btn" disabled={busy}>ثبت درخواست نویسندگی</button>
            {error && <p className="error">{error}</p>}
          </form>
        )}
      </section>

      <section className="panel">
        <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 10 }}>
          <h2>مقاله‌های من</h2>
          <Link className="btn" href="/editor/new">مقاله تازه</Link>
        </div>
        <div className="table-wrap">
          <table>
            <thead><tr><th>عنوان</th><th>وضعیت</th><th>بازدید</th><th>به‌روزرسانی</th><th /></tr></thead>
            <tbody>
              {posts.length === 0 && <tr><td colSpan={5}>هنوز مقاله‌ای ندارید.</td></tr>}
              {posts.map((post) => (
                <tr key={post.id}>
                  <td>{post.title}</td>
                  <td><span className="badge">{post.status}</span></td>
                  <td>{post.viewCount}</td>
                  <td>{formatJalali(post.updatedAt)}</td>
                  <td><Link href={`/editor/${post.id}`}>ویرایش</Link></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>

      <section className="panel">
        <h2>مدیریت</h2>
        <div className="cards">
          <Link className="card card--nav" href="/editor/review">
            <span className="tile tile--soft tile--sm" aria-hidden="true"><IconPen /></span>
            صف بازبینی
          </Link>
          <Link className="card card--nav" href="/editor/comments">
            <span className="tile tile--soft tile--sm" aria-hidden="true"><IconNews /></span>
            دیدگاه‌های در انتظار
          </Link>
          <Link className="card card--nav" href="/editor/authors">
            <span className="tile tile--soft tile--sm" aria-hidden="true"><IconUsers /></span>
            نویسندگان
          </Link>
          <Link className="card card--nav" href="/editor/taxonomy">
            <span className="tile tile--soft tile--sm" aria-hidden="true"><IconOrg /></span>
            دسته‌ها و برچسب‌ها
          </Link>
          <Link className="card card--nav" href="/editor/newsletter">
            <span className="tile tile--soft tile--sm" aria-hidden="true"><IconMail /></span>
            خبرنامه
          </Link>
        </div>
      </section>
    </>
  );
}