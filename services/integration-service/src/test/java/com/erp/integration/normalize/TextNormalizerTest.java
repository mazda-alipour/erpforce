// TextNormalizerTest: Persian/Arabic digit, character and punctuation normalization.
package com.erp.integration.normalize;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class TextNormalizerTest {

    @Test
    void convertsPersianDigitsToAscii() {
        assertThat(TextNormalizer.normalize("۱۲۳۴۵۶۷۸۹۰")).isEqualTo("1234567890");
    }

    @Test
    void convertsArabicIndicDigitsToAscii() {
        assertThat(TextNormalizer.normalize("٠١٢٣٤٥٦٧٨٩")).isEqualTo("0123456789");
    }

    @Test
    void convertsArabicYehAndKafToPersianForms() {
        assertThat(TextNormalizer.normalize("علي")).isEqualTo("علی");
        assertThat(TextNormalizer.normalize("كتاب")).isEqualTo("کتاب");
    }

    @Test
    void convertsArabicTehMarbutaToHeh() {
        assertThat(TextNormalizer.normalize("مدرسة")).isEqualTo("مدرسه");
    }

    @Test
    void replacesZeroWidthJoinersWithSpaceAndTrims() {
        assertThat(TextNormalizer.normalize("\u200Cمی\u200Cروم")).isEqualTo("می روم");
    }

    @Test
    void convertsArabicDecimalSeparatorToDot() {
        assertThat(TextNormalizer.normalize("۱۲٫۵")).isEqualTo("12.5");
    }

    @Test
    void mixedPhoneNormalization() {
        assertThat(TextNormalizer.normalize("۰۹۱۲-۳۴۵۶۷۸۹")).isEqualTo("0912-3456789");
    }

    @Test
    void nullAndBlankHandling() {
        assertThat(TextNormalizer.normalize(null)).isNull();
        assertThat(TextNormalizer.normalize("   ")).isEmpty();
    }
}
