# Phase 14 — Soft-glass design system

Give the whole product (desktop and mobile) one coherent, modern look built on the
ERPForce brand: amber/gold on an airy off-white canvas, with a matching dark theme.

## What shipped

- **One stylesheet, tokens not magic numbers.** `frontend/app/globals.css` is now a
  token-driven design system: shape/space/type scales, brand + canvas + surface +
  text + status + shadow + glow tokens, defined for light and dark and following the
  OS until the visitor chooses. Legacy token names (`--bg`, `--surface`, `--ink`,
  `--muted`, `--brand`, `--border`, `--danger`, `--radius`) are aliased so existing
  inline styles and class names kept working.
- **Glass primitives.** Frosted panels/cards (`backdrop-filter: blur + saturate`, with
  an opaque fallback where unsupported), a gradient canvas with colour blobs behind
  them, tinted soft shadows and a restrained amber glow. Every primitive the app
  already used — topbar, nav pills, buttons, inputs, tables, badges, wizard steps,
  chat bubbles, blog cards, article, pricing — was restyled rather than renamed.
- **Theme switching without a flash.** `data-theme` on `<html>`, an inline boot script
  in the root layout (`lib/theme.ts`) that runs before first paint, and a `ThemeToggle`
  in the app and blog chrome. The choice persists in `localStorage`.
- **Mobile.** The topbar collapses to a glass drawer (scrim, Escape to close, 15
  sections with soft amber icon tiles) instead of wrapping the link list.
- **Landing page + brand assets.** A hero with the ERPForce mark, a product mock
  (stat tiles, sales sparkline, stock bars) and a feature grid; the brand icon is the
  favicon/apple-icon/icon and the header mark. Vazirmatn is self-hosted (OFL-1.1).
- **Polish pass.** Form scaffolding (`field-grid`, `form-section`, `form-actions`,
  `filter-bar`, `row-actions`), a framed rich-text editor, stat cards on the dashboard,
  icon tiles on the editor shortcuts, a skip-to-content link, and the module pages'
  one-off inline styles replaced with shared helpers. Fixed a real bug: the global
  46px full-width field rule was also stretching checkboxes.

## Verification

- `npx tsc --noEmit` clean, 24 vitest pass (5 new theme tests), clean `next build`
  (32 static pages), all routes return 200.
- Light and dark checked in the browser on the landing, dashboard (stat cards), post
  editor, login, blog and the mobile drawer.
- Contrast verified with the design skill's checker: every text pair passes WCAG AA
  (lowest ratio 5.2:1).
