# Phase 10 - Frontend (report)

## What was built
- Next.js 14 + TypeScript app in `frontend/`, RTL (`<html lang="fa" dir="rtl">`), Vazirmatn font stack,
  fully responsive (clamp() typography, auto-fit grids, horizontal-scroll table containers, single-column
  collapse under 640px).
- Pages (15, all compiling): landing `/` (features + pricing + CTA), `/login` (SMS OTP two-stage + Google),
  `/dashboard` (overview via reporting service + Jalali date), `/accounting`, `/inventory`, `/trade`,
  `/crm`, `/hr`, `/office` (shared `ResourcePage` component: table + create form + row actions),
  `/import` (5-step wizard: upload → adapter detect → column mapping → preview → validate → commit),
  `/agents` (agents list, run, pending approvals approve/reject, kill run, tool catalog with risk levels),
  `/automations` (rules CRUD + manual run), `/status` (per-service health, Persian labels, auto-refresh),
  `/support` (agentic chat over core `/support/chat`), `/billing` (plans, subscribe, issue+pay via Zarinpal).
- `lib/api.ts`: the ONLY integration point is the core gateway (`/api/v1/...`) with bearer-token auth,
  transparent refresh-token rotation on 401, shared error-shape parsing, CDN base helper.
- `lib/jalali.ts`: exact port of the verified jalaali algorithm (same as the Java converter), Persian digits.
- Tests: vitest + @testing-library/react — 15 tests: Jalali conversion/formatting (4 cases incl. 1403/01/01
  and 1400/07/15), LoginForm (phone validation, OTP stage, code validation, login+token save),
  StatusPanel (rendering + badges + error state), api client (auth header, error shape, refresh retry).

## How to run
- `cd frontend && npm install && npm run dev` → http://localhost:3000
- Point it at the gateway with `NEXT_PUBLIC_API_BASE`, `NEXT_PUBLIC_CDN_BASE` in `.env`.

## Test results (real)
- `npx vitest run`: **15/15 passed**. `npx next build`: **success** — all 15 routes compile statically
  (First Load JS ≈ 90 kB).
- Bugs found and fixed during TDD: initial Jalali port was wrong (replaced with the verified algorithm),
  `useRouter` needed mocking in component tests.

## Known limitations
- Module screens are generic table+form views; per-module rich editors come with real usage feedback.
- Google login button requires the official Google script on the page (id token flow is implemented
  end-to-end on the backend; the button bootstrap needs the client id at runtime).
- No e2e browser tests (needs a running stack with Docker).

## Next phase
Phase 11 - named product adapters for the 36 listed Iranian software products.
