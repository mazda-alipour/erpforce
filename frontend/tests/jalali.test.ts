import { describe, expect, it } from "vitest";
import { formatJalali, toJalali, toPersianDigits } from "@/lib/jalali";

describe("jalali date helpers", () => {
  it("converts known dates correctly", () => {
    expect(toJalali(new Date(2024, 2, 20))).toEqual({ jy: 1403, jm: 1, jd: 1 });
    expect(toJalali(new Date(2021, 9, 7))).toEqual({ jy: 1400, jm: 7, jd: 15 });
  });

  it("formats with persian digits", () => {
    expect(formatJalali(new Date(2024, 2, 20))).toBe("۱۴۰۳/۰۱/۰۱");
  });

  it("formats with latin digits when requested", () => {
    expect(formatJalali(new Date(2024, 2, 20), false)).toBe("1403/01/01");
  });

  it("returns empty for invalid input", () => {
    expect(formatJalali("not-a-date")).toBe("");
    expect(formatJalali(null)).toBe("");
  });

  it("converts digits", () => {
    expect(toPersianDigits("0912")).toBe("۰۹۱۲");
  });
});
