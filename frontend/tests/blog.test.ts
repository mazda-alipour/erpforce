import { describe, expect, it } from "vitest";
import { postPath, postUrl, UNCATEGORIZED } from "@/lib/blog";
import { absolute, blogAbsolute, articleJsonLd } from "@/lib/seo";

describe("blog URL helpers", () => {
  it("uses the category slug when there is one", () => {
    expect(postPath({ categorySlug: "hasabdari", slug: "rahnamaye-erp" })).toBe("/blog/hasabdari/rahnamaye-erp");
  });

  it("falls back to a stable segment for uncategorised posts", () => {
    expect(postPath({ categorySlug: null, slug: "khabar" })).toBe(`/blog/${UNCATEGORIZED}/khabar`);
  });

  it("builds absolute URLs from the configured blog origin", () => {
    // The origin comes from NEXT_PUBLIC_BLOG_URL, set in the test environment.
    expect(postUrl({ categorySlug: "crm", slug: "s" })).toBe(blogAbsolute("/blog/crm/s"));
    expect(blogAbsolute("/blog").startsWith("http")).toBe(true);
    expect(absolute("/billing").endsWith("/billing")).toBe(true);
  });

  it("emits BlogPosting JSON-LD with a canonical page id", () => {
    const data = articleJsonLd({ title: "t", path: "/blog/c/x", description: "d" }) as Record<string, unknown>;
    expect(data["@type"]).toBe("BlogPosting");
    expect((data.mainEntityOfPage as Record<string, string>)["@id"]).toBe(blogAbsolute("/blog/c/x"));
  });
});
