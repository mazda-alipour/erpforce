// ValueConverterTest: typed conversion of normalized raw values including Jalali dates.
package com.erp.integration.canonical;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ValueConverterTest {

    @Test
    void convertsPersianDigitDecimal() {
        assertThat(ValueConverter.convert("۱۲٬۵۰۰٫۵", FieldType.DECIMAL))
                .isEqualTo(new BigDecimal("12500.5"));
    }

    @Test
    void convertsCommaGroupedInteger() {
        assertThat(ValueConverter.convert("1,250", FieldType.INTEGER)).isEqualTo(1250L);
    }

    @Test
    void convertsIsoDate() {
        assertThat(ValueConverter.convert("2024-03-20", FieldType.DATE))
                .isEqualTo(LocalDate.of(2024, 3, 20));
    }

    @Test
    void convertsJalaliDate() {
        assertThat(ValueConverter.convert("1403/01/01", FieldType.DATE))
                .isEqualTo(LocalDate.of(2024, 3, 20));
    }

    @Test
    void convertsPersianTextAndNormalizesArabicChars() {
        assertThat(ValueConverter.convert("علي رضا", FieldType.TEXT)).isEqualTo("علی رضا");
    }

    @Test
    void convertsBooleans() {
        assertThat(ValueConverter.convert("true", FieldType.BOOLEAN)).isEqualTo(true);
        assertThat(ValueConverter.convert("0", FieldType.BOOLEAN)).isEqualTo(false);
    }

    @Test
    void blankBecomesNull() {
        assertThat(ValueConverter.convert("  ", FieldType.TEXT)).isNull();
        assertThat(ValueConverter.convert(null, FieldType.TEXT)).isNull();
    }

    @Test
    void rejectsBadDecimal() {
        assertThatThrownBy(() -> ValueConverter.convert("abc", FieldType.DECIMAL))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsBadDate() {
        assertThatThrownBy(() -> ValueConverter.convert("not-a-date", FieldType.DATE))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
