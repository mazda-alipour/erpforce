// SlugifierTest: Persian slugs stay readable, normalised and unique; reserved words escape.
package com.erp.blog.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.Test;

class SlugifierTest {

    @Test
    void keepsPersianWordsAndUsesDashesBetweenThem() {
        assertThat(Slugifier.slugify("راه اندازی حسابداری در شرکت", 60))
                .isEqualTo("راه-اندازی-حسابداری-در-شرکت");
    }

    @Test
    void normalisesArabicSpellingsAndZwnj() {
        // ي ك ۀ plus a zero-width non-joiner: all have one canonical form in a URL
        assertThat(Slugifier.slugify("كتاب‌هاي كوچك", 60)).isEqualTo("کتاب-های-کوچک");
    }

    @Test
    void convertsPersianAndArabicDigitsToAscii() {
        assertThat(Slugifier.slugify("سال ۱۴۰۴ و ٢٠٢٥", 60)).isEqualTo("سال-1404-و-2025");
    }

    @Test
    void trimsToMaxLengthOnAWordBoundary() {
        String slug = Slugifier.slugify("یک دو سه چهار پنج شش", 8);
        assertThat(slug.length()).isLessThanOrEqualTo(8);
        assertThat(slug).doesNotStartWith("-").doesNotEndWith("-");
    }

    @Test
    void escapesReservedWordsSoTheyNeverShadowARealRoute() {
        assertThat(Slugifier.slugify("search", 60)).isEqualTo("post-search");
    }

    @Test
    void uniqueAppendsSuffixUntilFree() {
        Set<String> taken = Set.of("blog", "blog-2");
        String slug = Slugifier.unique("blog", 60, taken::contains);
        assertThat(slug).isEqualTo("blog-3");
    }

    @Test
    void emptyTitleStillProducesAUsableSlug() {
        assertThat(Slugifier.slugify("!!!   ", 60)).isEqualTo("post-");
    }
}
