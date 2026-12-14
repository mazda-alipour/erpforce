// PostEditor: the authoring screen — metadata, cover, SEO and the WYSIWYG body.
//
// Used for both "new" and "edit": pass postId to edit an existing draft. Save
// keeps it a draft; submit sends it to review (staff publish straight away).
"use client";

import { useRouter } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import RichTextEditor from "@/components/blog/RichTextEditor";
import type { Category } from "@/lib/blog";
import { blogAdmin, type WritePayload } from "@/lib/blogAdmin";

interface FormState {
  title: string;
  subtitle: string;
  slug: string;
  excerpt: string;
  bodyHtml: string;
  coverImageUrl: string;
  coverImageAlt: string;
  coverWidth: string;
  coverHeight: string;
  categorySlug: string;
  tags: string;
  allowComments: boolean;
  featured: boolean;
  visibility: string;
  scheduledAt: string;
  seoTitle: string;
  seoDescription: string;
  canonicalUrl: string;
  ogImageUrl: string;
}

const EMPTY: FormState = {
  title: "", subtitle: "", slug: "", excerpt: "", bodyHtml: "",
  coverImageUrl: "", coverImageAlt: "", coverWidth: "", coverHeight: "",
  categorySlug: "", tags: "", allowComments: true, featured: false,
  visibility: "PUBLIC", scheduledAt: "", seoTitle: "", seoDescription: "",
  canonicalUrl: "", ogImageUrl: "",
};

function toNumber(value: string): number | null {
  const parsed = Number.parseInt(value, 10);
  return Number.isFinite(parsed) ? parsed : null;
}

export default function PostEditor({ postId }: { postId?: string }) {
  const router = useRouter();
  const [form, setForm] = useState<FormState>(EMPTY);
  const [categories, setCategories] = useState<Category[]>([]);
  const [status, setStatus] = useState<string>("DRAFT");
  const [rejection, setRejection] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");

  const set = <K extends keyof FormState>(key: K, value: FormState[K]) =>
    setForm((current) => ({ ...current, [key]: value }));

  useEffect(() => {
    blogAdmin.categories().then(setCategories).catch(() => {});
    if (!postId) return;
    blogAdmin
      .post(postId)
      .then((post) => {
        setForm({
          title: post.title, subtitle: post.subtitle || "", slug: post.slug,
          excerpt: post.excerpt || "", bodyHtml: post.bodyHtml || "",
          coverImageUrl: post.coverImageUrl || "", coverImageAlt: post.coverImageAlt || "",
          coverWidth: post.coverWidth ? String(post.coverWidth) : "",
          coverHeight: post.coverHeight ? String(post.coverHeight) : "",
          categorySlug: post.categorySlug || "", tags: post.tags.map((tag) => tag.slug).join(", "),
          allowComments: post.allowComments, featured: post.featured, visibility: post.visibility,
          scheduledAt: post.scheduledAt ? post.scheduledAt.slice(0, 16) : "",
          seoTitle: post.seoTitle || "", seoDescription: post.seoDescription || "",
          canonicalUrl: post.canonicalUrl || "", ogImageUrl: post.ogImageUrl || "",
        });
        setStatus(post.status);
        setRejection(post.rejectionReason);
      })
      .catch((exc) => setError((exc as Error).message));
  }, [postId]);

  const payload = useCallback(
    (): WritePayload => ({
      title: form.title,
      subtitle: form.subtitle || null,
      slug: form.slug || null,
      excerpt: form.excerpt || null,
      bodyHtml: form.bodyHtml,
      coverImageUrl: form.coverImageUrl || null,
      coverImageAlt: form.coverImageAlt || null,
      coverWidth: toNumber(form.coverWidth),
      coverHeight: toNumber(form.coverHeight),
      categorySlug: form.categorySlug || null,
      tags: form.tags.split(",").map((tag) => tag.trim()).filter(Boolean),
      allowComments: form.allowComments,
      featured: form.featured,
      visibility: form.visibility,
      scheduledAt: form.scheduledAt ? new Date(form.scheduledAt).toISOString() : null,
      seoTitle: form.seoTitle || null,
      seoDescription: form.seoDescription || null,
      canonicalUrl: form.canonicalUrl || null,
      ogImageUrl: form.ogImageUrl || null,
    }),
    [form],
  );

  async function save(): Promise<string | null> {
    setBusy(true);
    setError("");
    setNotice("");
    try {
      const saved = postId ? await blogAdmin.update(postId, payload()) : await blogAdmin.create(payload());
      setStatus(saved.status);
      setNotice("پیش‌نویس ذخیره شد.");
      return saved.id;
    } catch (exc) {
      setError((exc as Error).message);
      return null;
    } finally {
      setBusy(false);
    }
  }

  async function saveAndSubmit() {
    const id = await save();
    if (!id) return;
    setBusy(true);
    try {
      const result = await blogAdmin.submit(id);
      setStatus(result.status);
      setNotice(result.status === "PUBLISHED" ? "مقاله منتشر شد." : "برای بازبینی ارسال شد.");
      router.push("/editor");
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  async function assist(kind: "summary" | "seo-meta" | "outline" | "tags") {
    setBusy(true);
    setError("");
    try {
      const suggestion = await blogAdmin.assist(kind, form.title, form.bodyHtml);
      if (kind === "summary") set("excerpt", suggestion.value);
      else if (kind === "seo-meta") set("seoDescription", suggestion.value);
      else if (kind === "tags") set("tags", (suggestion.tags || []).join(", "));
      else set("bodyHtml", `${form.bodyHtml}\n<h2>سرفصل پیشنهادی</h2>\n<p>${suggestion.value.replace(/\n/g, "</p>\n<p>")}</p>`);
      setNotice("پیشنهاد دستیار نوشتاری اعمال شد؛ بازبینی کنید.");
    } catch (exc) {
      setError((exc as Error).message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="panel">
      <h2>{postId ? "ویرایش مقاله" : "مقاله تازه"}</h2>
      <p className="post-meta">وضعیت: {status}{rejection ? ` — نیازمند اصلاح: ${rejection}` : ""}</p>

      <div className="form-section">
        <h3>متن</h3>
        <div className="field-grid">
          <label>عنوان
            <input aria-label="عنوان" value={form.title} onChange={(e) => set("title", e.target.value)} />
          </label>
          <label>زیرعنوان
            <input aria-label="زیرعنوان" value={form.subtitle} onChange={(e) => set("subtitle", e.target.value)} />
          </label>
          <label>اسلاگ (اختیاری — خودکار از عنوان ساخته می‌شود)
            <input aria-label="اسلاگ" value={form.slug} onChange={(e) => set("slug", e.target.value)} placeholder="مثلاً: rahnamaye-hasabdari" />
          </label>
          <label>چکیده
            <textarea aria-label="چکیده" rows={2} value={form.excerpt} onChange={(e) => set("excerpt", e.target.value)} />
          </label>
          <div className="row-actions">
            <button type="button" className="btn secondary" disabled={busy} onClick={() => assist("summary")}>چکیده با دستیار هوشمند</button>
          </div>
        </div>
      </div>

      <div className="form-section">
        <h3>محتوای مقاله</h3>
        <RichTextEditor value={form.bodyHtml} onChange={(html) => set("bodyHtml", html)} />
        <div className="form-actions">
          <button type="button" className="btn secondary" disabled={busy} onClick={() => assist("outline")}>پیشنهاد سرفصل</button>
          <button type="button" className="btn secondary" disabled={busy} onClick={() => assist("tags")}>پیشنهاد برچسب</button>
          <button type="button" className="btn secondary" disabled={busy} onClick={() => assist("seo-meta")}>توضیح متا سئو</button>
        </div>
      </div>

      <div className="form-section">
        <h3>تصویر شاخص</h3>
        <div className="field-grid">
          <label>نشانی تصویر<input aria-label="نشانی تصویر" value={form.coverImageUrl} onChange={(e) => set("coverImageUrl", e.target.value)} placeholder="https://cdn.../cover.jpg" /></label>
          <label>متن جانشین تصویر (alt — الزامی)<input aria-label="alt" value={form.coverImageAlt} onChange={(e) => set("coverImageAlt", e.target.value)} /></label>
          <div className="field-grid field-grid--two">
            <label>عرض<input aria-label="عرض" value={form.coverWidth} onChange={(e) => set("coverWidth", e.target.value)} /></label>
            <label>ارتفاع<input aria-label="ارتفاع" value={form.coverHeight} onChange={(e) => set("coverHeight", e.target.value)} /></label>
          </div>
        </div>
      </div>

      <div className="form-section">
        <h3>دسته‌بندی و برچسب</h3>
        <div className="field-grid">
          <label>دسته
            <select aria-label="دسته" value={form.categorySlug} onChange={(e) => set("categorySlug", e.target.value)}>
              <option value="">بدون دسته</option>
              {categories.map((category) => (
                <option key={category.slug} value={category.slug}>{category.name}</option>
              ))}
            </select>
          </label>
          <label>برچسب‌ها (با کاما جدا کنید)
            <input aria-label="برچسب‌ها" value={form.tags} onChange={(e) => set("tags", e.target.value)} />
          </label>
          <label className="check">
            <input type="checkbox" checked={form.allowComments} onChange={(e) => set("allowComments", e.target.checked)} /> اجازه‌ی دیدگاه
          </label>
          <label className="check">
            <input type="checkbox" checked={form.featured} onChange={(e) => set("featured", e.target.checked)} /> مطلب ویژه
          </label>
          <label>نمایانی
            <select aria-label="نمایانی" value={form.visibility} onChange={(e) => set("visibility", e.target.value)}>
              <option value="PUBLIC">عمومی</option>
              <option value="UNLISTED">فهرست‌نشده</option>
              <option value="PRIVATE">خصوصی</option>
            </select>
          </label>
          <label>زمان‌بندی انتشار (اختیاری)
            <input aria-label="زمان‌بندی" type="datetime-local" value={form.scheduledAt} onChange={(e) => set("scheduledAt", e.target.value)} />
          </label>
        </div>
      </div>

      <div className="form-section">
        <h3>سئو</h3>
        <div className="field-grid">
          <label>عنوان سئو<input aria-label="عنوان سئو" value={form.seoTitle} onChange={(e) => set("seoTitle", e.target.value)} /></label>
          <label>توضیح متا<input aria-label="توضیح متا" value={form.seoDescription} onChange={(e) => set("seoDescription", e.target.value)} /></label>
          <label>نشانی کانونیکال<input aria-label="کانونیکال" value={form.canonicalUrl} onChange={(e) => set("canonicalUrl", e.target.value)} /></label>
          <label>تصویر OpenGraph<input aria-label="تصویر og" value={form.ogImageUrl} onChange={(e) => set("ogImageUrl", e.target.value)} /></label>
        </div>
      </div>

      <div className="form-actions">
        <button className="btn secondary" disabled={busy || form.title.trim().length < 3} onClick={save}>ذخیره پیش‌نویس</button>
        <button className="btn" disabled={busy || form.title.trim().length < 3} onClick={saveAndSubmit}>ارسال برای انتشار</button>
      </div>
      {notice && <p className="ok">{notice}</p>}
      {error && <p className="error">{error}</p>}
    </div>
  );
}
