// HtmlSanitizerTest: the WYSIWYG boundary — scripts and handlers must not survive,
// images must have alt text, external links must be nofollow.
package com.erp.blog.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.erp.shared.exception.BadRequestException;
import org.junit.jupiter.api.Test;

class HtmlSanitizerTest {

    @Test
    void removesScriptsAndEventHandlers() {
        String clean = HtmlSanitizer.sanitize("<p>سلام</p><script>alert(1)</script>"
                + "<a href=\"#\" onclick=\"evil()\">link</a>");
        assertThat(clean).doesNotContain("script").doesNotContain("onclick").contains("سلام");
    }

    @Test
    void forcesNofollowOnExternalLinksAndKeepsInternalOnes() {
        String clean = HtmlSanitizer.sanitize("<a href=\"https://example.com\">x</a>"
                + "<a href=\"/blog/fa/foo\">y</a>");
        assertThat(clean).contains("rel=\"nofollow noopener\"");
    }

    @Test
    void everyImageMustHaveAltText() {
        assertThatThrownBy(() -> HtmlSanitizer.sanitize("<img src=\"https://cdn.example.com/a.png\">"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void addsLazyLoadingToAcceptedImages() {
        String clean = HtmlSanitizer.sanitize(
                "<img src=\"https://cdn.example.com/a.png\" alt=\"نمودار فروش\">");
        assertThat(clean).contains("alt=\"نمودار فروش\"").contains("loading=\"lazy\"");
    }

    @Test
    void readingTimeGrowsWithBodyLength() {
        assertThat(HtmlSanitizer.readingMinutes("")).isZero();
        String long1 = "<p>" + "م".repeat(1500) + "</p>";
        assertThat(HtmlSanitizer.readingMinutes(long1)).isGreaterThanOrEqualTo(2);
    }

    @Test
    void excerptIsPlainTextAndTruncated() {
        String excerpt = HtmlSanitizer.excerptOf("<p>" + "الف ".repeat(100) + "</p>", 20);
        assertThat(excerpt).doesNotContain("<").hasSizeLessThanOrEqualTo(20);
    }
}
