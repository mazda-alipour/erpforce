import { listPosts, postUrl } from "@/lib/blog";
import { BLOG_URL, SITE_DESCRIPTION, SITE_NAME } from "@/lib/seo";

// Built from live data: never pre-render an empty feed/sitemap.
export const dynamic = "force-dynamic";

function escapeXml(value: string): string {
  return value
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&apos;");
}

/** Blog RSS feed at /rss.xml — subscribable and a signal for feed readers. */
export async function GET(): Promise<Response> {
  const { content } = await listPosts({ size: 30 });
  const items = content
    .map((post) => {
      const url = postUrl(post);
      return `    <item>
      <title>${escapeXml(post.title)}</title>
      <link>${escapeXml(url)}</link>
      <guid isPermaLink="true">${escapeXml(url)}</guid>
${post.publishedAt ? `      <pubDate>${new Date(post.publishedAt).toUTCString()}</pubDate>\n` : ""}${post.authorName ? `      <author>${escapeXml(post.authorName)}</author>\n` : ""}      <description>${escapeXml(post.excerpt || post.title)}</description>
    </item>`;
    })
    .join("\n");

  const xml = `<?xml version="1.0" encoding="UTF-8"?>
<rss version="2.0" xmlns:atom="http://www.w3.org/2005/Atom">
  <channel>
    <title>${escapeXml(SITE_NAME)}</title>
    <link>${escapeXml(BLOG_URL)}</link>
    <description>${escapeXml(SITE_DESCRIPTION)}</description>
    <language>fa-IR</language>
    <atom:link href="${escapeXml(BLOG_URL)}/rss.xml" rel="self" type="application/rss+xml" />
${items}
  </channel>
</rss>`;

  return new Response(xml, { headers: { "Content-Type": "application/rss+xml; charset=utf-8" } });
}
