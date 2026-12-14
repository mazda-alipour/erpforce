// ValueConverter: normalizes and type-casts raw cell strings, including Jalali dates.
package com.erp.integration.canonical;

import com.erp.integration.normalize.JalaliDateConverter;
import com.erp.integration.normalize.TextNormalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public final class ValueConverter {

    private ValueConverter() {
    }

    public static Object convert(String raw, FieldType type) {
        String normalized = TextNormalizer.normalize(raw);
        if (normalized == null || normalized.isEmpty()) {
            return null;
        }
        return switch (type) {
            case TEXT -> normalized;
            case DECIMAL -> parseDecimal(normalized);
            case INTEGER -> parseInteger(normalized);
            case DATE -> parseDate(normalized);
            case BOOLEAN -> parseBoolean(normalized);
        };
    }

    private static java.math.BigDecimal parseDecimal(String value) {
        String cleaned = value.replace(",", "").replace("٬", "").replace(" ", "");
        try {
            return new java.math.BigDecimal(cleaned);
        } catch (NumberFormatException exc) {
            throw new IllegalArgumentException("not a decimal number: " + value);
        }
    }

    private static Long parseInteger(String value) {
        String cleaned = value.replace(",", "").replace("٬", "").replace(" ", "");
        try {
            return Long.parseLong(cleaned);
        } catch (NumberFormatException exc) {
            throw new IllegalArgumentException("not an integer: " + value);
        }
    }

    private static LocalDate parseDate(String value) {
        String cleaned = value.replace(" ", "");
        try {
            return LocalDate.parse(cleaned, DateTimeFormatter.ISO_LOCAL_DATE);
        } catch (Exception isoFailure) {
            try {
                return parseJalali(cleaned);
            } catch (Exception jalaliFailure) {
                throw new IllegalArgumentException("not a valid date (ISO or Jalali): " + value);
            }
        }
    }

    private static LocalDate parseJalali(String value) {
        String cleaned = value.replace("/", "-").replace(".", "-").replace("\\", "-");
        String[] parts = cleaned.split("-");
        if (parts.length != 3) {
            throw new IllegalArgumentException("bad date");
        }
        int year = Integer.parseInt(parts[0]);
        int month = Integer.parseInt(parts[1]);
        int day = Integer.parseInt(parts[2]);
        if (year < 1200 || year > 1500) {
            throw new IllegalArgumentException("not a Jalali year");
        }
        return JalaliDateConverter.toGregorian(year, month, day);
    }

    private static Boolean parseBoolean(String value) {
        String lower = value.toLowerCase();
        if (lower.equals("1") || lower.equals("true") || lower.equals("yes")) {
            return true;
        }
        if (lower.equals("0") || lower.equals("false") || lower.equals("no")) {
            return false;
        }
        throw new IllegalArgumentException("not a boolean: " + value);
    }
}
