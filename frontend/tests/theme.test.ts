import { beforeEach, describe, expect, it, vi } from "vitest";
import { THEME_KEY, applyTheme, preferredTheme, readTheme } from "@/lib/theme";

function stubMatchMedia(matches: boolean) {
  vi.stubGlobal("matchMedia", (query: string) => ({
    matches,
    media: query,
    onchange: null,
    addEventListener() {},
    removeEventListener() {},
    addListener() {},
    removeListener() {},
    dispatchEvent: () => false,
  }));
}

describe("theme helpers", () => {
  beforeEach(() => {
    localStorage.clear();
    document.documentElement.removeAttribute("data-theme");
  });

  it("defaults to light when the OS reports no dark preference", () => {
    stubMatchMedia(false);
    expect(preferredTheme()).toBe("light");
  });

  it("follows the OS dark preference", () => {
    stubMatchMedia(true);
    expect(preferredTheme()).toBe("dark");
  });

  it("ignores a stored value that is not a known theme", () => {
    localStorage.setItem(THEME_KEY, "blue");
    expect(readTheme()).toBeNull();
  });

  it("reads a stored choice", () => {
    localStorage.setItem(THEME_KEY, "dark");
    expect(readTheme()).toBe("dark");
  });

  it("paints the attribute and persists the choice", () => {
    applyTheme("dark");
    expect(document.documentElement.getAttribute("data-theme")).toBe("dark");
    expect(localStorage.getItem(THEME_KEY)).toBe("dark");
  });
});
