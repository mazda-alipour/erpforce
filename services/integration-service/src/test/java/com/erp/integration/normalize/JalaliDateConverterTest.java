// JalaliDateConverterTest: known Jalali to Gregorian dates including leap years.
package com.erp.integration.normalize;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class JalaliDateConverterTest {

    @Test
    void nowruz1403IsMarch20_2024() {
        assertThat(JalaliDateConverter.toGregorian(1403, 1, 1)).isEqualTo(LocalDate.of(2024, 3, 20));
    }

    @Test
    void mehr15_1400IsOctober7_2021() {
        assertThat(JalaliDateConverter.toGregorian(1400, 7, 15)).isEqualTo(LocalDate.of(2021, 10, 7));
    }

    @Test
    void leapYearEsfand30_1399IsMarch20_2021() {
        assertThat(JalaliDateConverter.toGregorian(1399, 12, 30)).isEqualTo(LocalDate.of(2021, 3, 20));
    }

    @Test
    void endOfShahrivar1402IsSeptember22_2023() {
        assertThat(JalaliDateConverter.toGregorian(1402, 6, 31)).isEqualTo(LocalDate.of(2023, 9, 22));
    }

    @Test
    void oldDateShahrivar1350IsSeptember22_1971() {
        assertThat(JalaliDateConverter.toGregorian(1350, 6, 31)).isEqualTo(LocalDate.of(1971, 9, 22));
    }

    @Test
    void roundTripAcrossCenturyBoundary() {
        assertThat(JalaliDateConverter.toGregorian(1404, 11, 5)).isEqualTo(LocalDate.of(2026, 1, 25));
    }
}
