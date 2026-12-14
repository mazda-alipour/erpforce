"use client";

// ThemeToggle: renders only after mount because the server cannot know the
// visitor's theme; the inline boot script has already painted it by then.
import { useEffect, useState } from "react";
import { IconMoon, IconSun } from "@/components/Icons";
import { applyTheme, preferredTheme, readTheme, type Theme } from "@/lib/theme";

export default function ThemeToggle() {
  const [theme, setTheme] = useState<Theme | null>(null);

  useEffect(() => {
    setTheme(readTheme() ?? preferredTheme());
  }, []);

  function toggle() {
    const next: Theme = (theme ?? preferredTheme()) === "dark" ? "light" : "dark";
    applyTheme(next);
    setTheme(next);
  }

  return (
    <button
      type="button"
      className="theme-toggle"
      onClick={toggle}
      aria-label={theme === "dark" ? "روشن کردن پوسته" : "تیره کردن پوسته"}
      title="تغییر پوسته روشن/تیره"
    >
      {theme === "dark" ? <IconSun /> : <IconMoon />}
    </button>
  );
}
