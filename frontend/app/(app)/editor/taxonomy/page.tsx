"use client";

import { useCallback, useEffect, useState } from "react";
import type { Category, Tag } from "@/lib/blog";
import { blogAdmin } from "@/lib/blogAdmin";

export default function TaxonomyPage() {
  const [categories, setCategories] = useState<Category[]>([]);
  const [tags, setTags] = useState<(Tag & { publishedPosts: number })[]>([]);
  const [categoryName, setCategoryName] = useState("");
  const [tagName, setTagName] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setError("");
    try {
      const [cats, tagList] = await Promise.all([blogAdmin.categories(), blogAdmin.tags()]);
      setCategories(cats);
      setTags(tagList);
    } catch (exc) {
      setError((exc as Error).message);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  async function guard(run: () => Promise<unknown>) {
    setBusy(true);
    setError("");
    try {
      await run();
      await load();
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <div className="panel">
        <h2>دسته‌بندی‌ها</h2>
        {error && <p className="error">{error}</p>}
        <form
          style={{ display: "flex", gap: 8, flexWrap: "wrap", marginBottom: 12 }}
          onSubmit={(event) => {
            event.preventDefault();
            if (!categoryName.trim()) return;
            guard(async () => {
              await blogAdmin.createCategory({ name: categoryName.trim(), sortOrder: categories.length });
              setCategoryName("");
            });
          }}
        >
          <input aria-label="نام دسته" placeholder="نام دسته" value={categoryName} onChange={(e) => setCategoryName(e.target.value)} />
          <button className="btn" disabled={busy}>افزودن دسته</button>
        </form>
        <div className="table-wrap">
          <table>
            <thead><tr><th>نام</th><th>اسلاگ</th><th>ترتیب</th></tr></thead>
            <tbody>
              {categories.length === 0 && <tr><td colSpan={3}>دسته‌ای ثبت نشده است.</td></tr>}
              {categories.map((category) => (
                <tr key={category.slug}>
                  <td>{category.name}</td>
                  <td><span className="post-meta">{category.slug}</span></td>
                  <td>{category.sortOrder}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div className="panel">
        <h2>برچسب‌ها</h2>
        <form
          style={{ display: "flex", gap: 8, flexWrap: "wrap", marginBottom: 12 }}
          onSubmit={(event) => {
            event.preventDefault();
            if (!tagName.trim()) return;
            guard(async () => {
              await blogAdmin.createTag(tagName.trim());
              setTagName("");
            });
          }}
        >
          <input aria-label="نام برچسب" placeholder="نام برچسب" value={tagName} onChange={(e) => setTagName(e.target.value)} />
          <button className="btn" disabled={busy}>افزودن برچسب</button>
        </form>
        <div className="table-wrap">
          <table>
            <thead><tr><th>نام</th><th>اسلاگ</th><th>مطالب منتشرشده</th><th /></tr></thead>
            <tbody>
              {tags.length === 0 && <tr><td colSpan={4}>برچسبی ثبت نشده است.</td></tr>}
              {tags.map((tag) => (
                <tr key={tag.slug}>
                  <td>{tag.name}</td>
                  <td><span className="post-meta">{tag.slug}</span></td>
                  <td>{tag.publishedPosts}</td>
                  <td>
                    <button className="btn secondary" disabled={busy || tag.publishedPosts > 0} onClick={() => guard(() => blogAdmin.deleteTag(tag.slug))}>حذف</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </>
  );
}