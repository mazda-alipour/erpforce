// HtmlSanitizer: the security boundary between the WYSIWYG editor and the database.
//
// The editor sends HTML, so the service must never trust it: we keep an explicit
// allow-list of tags/attributes, strip scripts/styles/event handlers, force safe
// link rel values and refuse images without alt text (accessibility + image SEO).
package com.erp.blog.service;

import com.erp.shared.exception.BadRequestException;
import java.util.List;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.safety.Safelist;

public final class HtmlSanitizer {

    private static final List<String> EXTERNAL_SCHEMES = List.of("http://", "https://");

    private HtmlSanitizer() {
    }

    public static String sanitize(String rawHtml) {
        if (rawHtml == null || rawHtml.isBlank()) {
            return "";
        }
        Safelist safelist = Safelist.relaxed()
                .addTags("figure", "figcaption", "hr", "s", "u", "mark", "h1", "table", "thead", "tbody",
                        "tr", "th", "td", "video", "source")
                .addAttributes("a", "href", "title", "rel", "target")
                .addAttributes("img", "src", "alt", "width", "height", "loading", "decoding", "title")
                .addAttributes("figure", "class")
                .addAttributes("figcaption", "class")
                .addAttributes("h2", "id").addAttributes("h3", "id").addAttributes("h4", "id")
                .addAttributes("code", "class").addAttributes("pre", "class")
                .addAttributes("td", "colspan", "rowspan").addAttributes("th", "colspan", "rowspan", "scope")
                .addAttributes("video", "controls", "poster").addAttributes("source", "src", "type")
                .addProtocols("img", "src", "http", "https")
                .addProtocols("a", "href", "http", "https", "mailto", "tel");
        Document.OutputSettings settings = new Document.OutputSettings().prettyPrint(false);
        String clean = Jsoup.clean(rawHtml, "", safelist, settings);
        Document document = Jsoup.parseBodyFragment(clean);
        document.outputSettings(settings);
        enforceImageAlts(document);
        enforceLinkRel(document);
        return document.body().html().trim();
    }

    /** Plain text of an HTML fragment: used for excerpts, reading time and search. */
    public static String toPlainText(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        return Jsoup.parse(html).text().replaceAll("\\s+", " ").trim();
    }

    /** Estimated reading time in minutes (Persian reading speed ≈ 700 chars/minute). */
    public static int readingMinutes(String html) {
        String text = toPlainText(html);
        if (text.isEmpty()) {
            return 0;
        }
        String withoutSpaces = text.replace(" ", "");
        return Math.max(1, (int) Math.round(withoutSpaces.length() / 700.0));
    }

    /** Trimmed plain-text excerpt used for meta description when the author gave none. */
    public static String excerptOf(String html, int maxLength) {
        String text = toPlainText(html);
        return text.length() <= maxLength ? text : text.substring(0, maxLength - 1).trim() + "…";
    }

    private static void enforceImageAlts(Document document) {
        for (Element image : document.select("img")) {
            String alt = image.attr("alt").trim();
            if (alt.isEmpty()) {
                throw new BadRequestException("every image needs alt text (تصویر بدون متن جانشین مجاز نیست)");
            }
            image.attr("loading", image.hasAttr("loading") ? image.attr("loading") : "lazy");
            image.attr("decoding", "async");
        }
    }

    private static void enforceLinkRel(Document document) {
        for (Element link : document.select("a[href]")) {
            String href = link.attr("href").toLowerCase();
            boolean external = EXTERNAL_SCHEMES.stream().anyMatch(href::startsWith);
            if (external) {
                link.attr("rel", "nofollow noopener");
            }
            if ("_blank".equals(link.attr("target"))) {
                link.attr("rel", (link.attr("rel") + " noreferrer").trim());
            }
        }
    }
}
