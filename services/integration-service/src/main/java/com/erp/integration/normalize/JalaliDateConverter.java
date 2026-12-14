// JalaliDateConverter: exact Jalali to Gregorian conversion using the jalaali algorithm.
package com.erp.integration.normalize;

import java.time.LocalDate;

public final class JalaliDateConverter {

    private static final int[] BREAKS = {-61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210,
            1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178};

    private JalaliDateConverter() {
    }

    public static LocalDate toGregorian(int jalaliYear, int jalaliMonth, int jalaliDay) {
        long julianDay = toJulianDay(jalaliYear, jalaliMonth, jalaliDay);
        return fromJulianDay(julianDay);
    }

    private static int div(int a, int b) {
        return a / b;
    }

    private static int mod(int a, int b) {
        return a - div(a, b) * b;
    }

    private static long div(long a, long b) {
        return a / b;
    }

    private static long mod(long a, long b) {
        return a - div(a, b) * b;
    }

    private static record CalendarData(int gy, int march) {
    }

    private static CalendarData jalCal(int jalaliYear) {
        int gy = jalaliYear + 621;
        int leapJ = -14;
        int jp = BREAKS[0];
        int jump = 0;
        for (int i = 1; i < BREAKS.length; i++) {
            int jm = BREAKS[i];
            jump = jm - jp;
            if (jalaliYear < jm) {
                break;
            }
            leapJ = leapJ + div(jump, 33) * 8 + div(mod(jump, 33), 4);
            jp = jm;
        }
        int n = jalaliYear - jp;
        leapJ = leapJ + div(n, 33) * 8 + div(mod(n, 33) + 3, 4);
        if (mod(jump, 33) == 4 && jump - n == 4) {
            leapJ += 1;
        }
        int leapG = div(gy, 4) - div((div(gy, 100) + 1) * 3, 4) - 150;
        int march = 20 + leapJ - leapG;
        return new CalendarData(gy, march);
    }

    private static long g2d(int gy, int gm, int gd) {
        long d = div((gy + div(gm - 8, 6) + 100100) * 1461L, 4)
                + div(153 * mod(gm + 9, 12) + 2, 5)
                + (long) gd
                - 34840408L;
        d = d - div(div(gy + 100100 + div(gm - 8, 6), 100) * 3, 4) + 752;
        return d;
    }

    private static long toJulianDay(int jalaliYear, int month, int day) {
        CalendarData data = jalCal(jalaliYear);
        return g2d(data.gy(), 3, data.march())
                + (month - 1) * 31L
                - div(month, 7) * (month - 7)
                + (day - 1);
    }

    private static LocalDate fromJulianDay(long jdn) {
        long j = 4 * jdn + 139361631;
        j = j + div(div(4 * jdn + 183187720, 146097) * 3, 4) * 4 - 3908;
        int i = (int) (mod(j, 1461) / 4) * 5 + 308;
        int gd = div(mod(i, 153), 5) + 1;
        int gm = mod(div(i, 153), 12) + 1;
        int gy = (int) (div(j, 1461) - 100100 + div(8 - gm, 6));
        return LocalDate.of(gy, gm, gd);
    }
}
