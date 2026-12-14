// Slugifier: Persian-aware slugs — normalised, kebab-cased, unique, length-capped.
//
// A Persian slug stays readable in the URL (blogs.ir/بلاگ/حسابداری/راه-انداز) and
// Google handles it fine; we only normalise the characters that have several
// Unicode spellings so the same title never produces two different URLs.
package com.erp.blog.service;

import java.text.Normalizer;
import java.util.Set;

public final class Slugifier {

    /** Words that would collide with real routes on the blog subdomain. */
    public static final Set<String> RESERVED = Set.of(
            "new", "manage", "search", "page", "category", "categories", "tag", "tags",
            "author", "authors", "feed", "rss", "sitemap", "robots", "api", "preview", "edit");

    private static final char[] PERSIAN_DIGITS = {'۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹'};
    private static final char[] ARABIC_DIGITS = {'٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩'};

    private Slugifier() {
    }

    /** Normalises one piece of text into a slug body (no uniqueness handling). */
    public static String slugify(String raw, int maxLength) {
        if (raw == null) {
            return "";
        }
        String text = Normalizer.normalize(raw, Normalizer.Form.NFKC);
        text = text.replace('ي', 'ی').replace('ك', 'ک').replace('ۀ', 'ه').replace('ة', 'ه')
                .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ؤ', 'و')
                .replace('\u200c', ' ')   // ZWNJ → separator, otherwise it hides inside URLs
                .replace('\u200f', ' ').replace('\u200e', ' ');
        text = toAsciiDigits(text);
        text = text.toLowerCase();
        StringBuilder out = new StringBuilder(text.length());
        boolean separator = true;      // trims leading separators
        for (char ch : text.toCharArray()) {
            if (Character.isLetterOrDigit(ch)) {
                out.append(ch);
                separator = false;
            } else if (!separator) {
                out.append('-');
                separator = true;
            }
        }
        String slug = trimDashes(out.toString());
        if (slug.length() > maxLength) {
            slug = trimDashes(slug.substring(0, maxLength));
        }
        if (slug.isEmpty() || RESERVED.contains(slug)) {
            slug = "post-" + slug;
        }
        return slug;
    }

    /** Appends -2, -3, ... until `isTaken` returns false; keeps the length capped. */
    public static String unique(String base, int maxLength, java.util.function.Predicate<String> isTaken) {
        String candidate = slugify(base, maxLength);
        if (!isTaken.test(candidate)) {
            return candidate;
        }
        for (int suffix = 2; suffix < 500; suffix++) {
            String tail = "-" + suffix;
            String trimmed = slugify(candidate, Math.max(1, maxLength - tail.length()));
            String next = trimmed + tail;
            if (!isTaken.test(next)) {
                return next;
            }
        }
        throw new IllegalStateException("could not find a free slug for " + base);
    }

    private static String toAsciiDigits(String text) {
        StringBuilder out = new StringBuilder(text.length());
        for (char ch : text.toCharArray()) {
            int persian = indexOf(PERSIAN_DIGITS, ch);
            int arabic = indexOf(ARABIC_DIGITS, ch);
            if (persian >= 0) {
                out.append((char) ('0' + persian));
            } else if (arabic >= 0) {
                out.append((char) ('0' + arabic));
            } else {
                out.append(ch);
            }
        }
        return out.toString();
    }

    private static int indexOf(char[] digits, char ch) {
        for (int i = 0; i < digits.length; i++) {
            if (digits[i] == ch) {
                return i;
            }
        }
        return -1;
    }

    private static String trimDashes(String value) {
        int start = 0;
        int end = value.length();
        while (start < end && value.charAt(start) == '-') {
            start++;
        }
        while (end > start && value.charAt(end - 1) == '-') {
            end--;
        }
        return value.substring(start, end);
    }
}
