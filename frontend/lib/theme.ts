// theme.ts: the theme contract shared by the no-flash script, the toggle and tests.
export type Theme = "light" | "dark";

export const THEME_KEY = "erpforce-theme";
export const THEME_ATTR = "data-theme";

/** The theme to use when the visitor has not chosen one yet. */
export function preferredTheme(): Theme {
  if (typeof window === "undefined" || !window.matchMedia) return "light";
  return window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light";
}

export function readTheme(): Theme | null {
  try {
    const saved = localStorage.getItem(THEME_KEY);
    return saved === "light" || saved === "dark" ? saved : null;
  } catch {
    return null;
  }
}

/** Paint a theme and remember it; a short transition class avoids a hard flip. */
export function applyTheme(theme: Theme, persist = true): void {
  const root = document.documentElement;
  root.classList.add("sg-theme-switching");
  root.setAttribute(THEME_ATTR, theme);
  if (persist) {
    try {
      localStorage.setItem(THEME_KEY, theme);
    } catch {
      /* private mode: the theme just won't persist */
    }
  }
  window.setTimeout(() => root.classList.remove("sg-theme-switching"), 260);
}

/**
 * Source for the inline <head> script: it must run before the first paint so
 * the wrong theme never flashes. Kept here so there is exactly one copy.
 */
export const THEME_BOOT_SCRIPT = `(function(){try{var t=localStorage.getItem(${JSON.stringify(
  THEME_KEY,
)});if(t!=="light"&&t!=="dark"){t=window.matchMedia("(prefers-color-scheme: dark)").matches?"dark":"light";}document.documentElement.setAttribute(${JSON.stringify(
  THEME_ATTR,
)},t);}catch(e){}})();`;
