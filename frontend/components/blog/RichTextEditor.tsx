// RichTextEditor: TipTap WYSIWYG used by the blog authoring screen.
//
// The HTML it produces is sanitised again by the blog service on save, so this
// editor only has to be pleasant to use — not to be the security boundary.
"use client";

import Image from "@tiptap/extension-image";
import Link from "@tiptap/extension-link";
import Placeholder from "@tiptap/extension-placeholder";
import { EditorContent, useEditor } from "@tiptap/react";
import StarterKit from "@tiptap/starter-kit";

export default function RichTextEditor({
  value,
  onChange,
}: {
  value: string;
  onChange: (html: string) => void;
}) {
  const editor = useEditor({
    // Next.js renders this on the server first; deferring avoids a hydration
    // mismatch between the server HTML and the editor's own markup.
    immediatelyRender: false,
    extensions: [
      StarterKit.configure({ heading: { levels: [2, 3, 4] } }),
      Link.configure({ openOnClick: false, autolink: true, HTMLAttributes: { rel: "nofollow noopener" } }),
      Image.configure({ inline: false }),
      Placeholder.configure({ placeholder: "متن مقاله را اینجا بنویسید..." }),
    ],
    content: value,
    onUpdate: ({ editor: instance }) => onChange(instance.getHTML()),
    editorProps: { attributes: { class: "prose", dir: "rtl" } },
  });

  if (!editor) return <div className="panel">در حال بارگذاری ویرایشگر...</div>;

  const button = (label: string, run: () => void, active = false) => (
    <button type="button" className={`btn secondary${active ? " active" : ""}`} title={label} aria-label={label} onClick={run}>
      {label}
    </button>
  );

  function addImage() {
    const src = window.prompt("نشانی تصویر (https://...)");
    if (!src) return;
    const alt = window.prompt("متن جانشین تصویر (alt) — برای سئو و دسترسی‌پذیری الزامی است") || "";
    editor!.chain().focus().setImage({ src, alt }).run();
  }

  function addLink() {
    const href = window.prompt("نشانی پیوند");
    if (!href) return;
    editor!.chain().focus().setLink({ href }).run();
  }

  return (
    <div className="panel">
      <div style={{ display: "flex", flexWrap: "wrap", gap: 6, marginBottom: 10 }}>
        {button("پررنگ", () => editor.chain().focus().toggleBold().run(), editor.isActive("bold"))}
        {button("کج", () => editor.chain().focus().toggleItalic().run(), editor.isActive("italic"))}
        {button("تیتر ۲", () => editor.chain().focus().toggleHeading({ level: 2 }).run(), editor.isActive("heading", { level: 2 }))}
        {button("تیتر ۳", () => editor.chain().focus().toggleHeading({ level: 3 }).run(), editor.isActive("heading", { level: 3 }))}
        {button("فهرست", () => editor.chain().focus().toggleBulletList().run(), editor.isActive("bulletList"))}
        {button("شماره‌دار", () => editor.chain().focus().toggleOrderedList().run(), editor.isActive("orderedList"))}
        {button("نقل‌قول", () => editor.chain().focus().toggleBlockquote().run(), editor.isActive("blockquote"))}
        {button("کد", () => editor.chain().focus().toggleCodeBlock().run(), editor.isActive("codeBlock"))}
        {button("پیوند", addLink, editor.isActive("link"))}
        {button("تصویر", addImage)}
        {button("پاک‌کردن قالب", () => editor.chain().focus().unsetAllMarks().run())}
        {button("واگرد", () => editor.chain().focus().undo().run())}
        {button("ازنو", () => editor.chain().focus().redo().run())}
      </div>
      <EditorContent editor={editor} />
    </div>
  );
}
