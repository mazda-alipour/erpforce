# Phase 13 - Blog platform, SEO and deployment automation (report)

## What was built

### blog-service (14th Java service)
- `services/blog-service` (Spring Boot 3 / Java 21, package `com.erp.blog`, port `8114`, own DB `blog_db`),
  following the crm/support-service layout. `blog_db` is added to `deploy/postgres/init.sql`.
- Domain: `Post` (editorial state, SEO fields, counters, tags, sticky), `PostRevision` (every save kept),
  `Category`, `Tag`, `AuthorProfile`, `Comment`, `NewsletterSubscriber`, `SlugHistory` (old slugs 301 to the new one).
- Persian slugifier (keeps Persian letters/digits, folds Latin, dedupes): `SlugifierTest` (7).
- HTML sanitizer for WYSIWYG output using jsoup 1.15.3 with an allowlist (no `script`/`style`/`iframe`,
  safe attrs only): `HtmlSanitizerTest` (6).
- Editorial workflow: `DRAFT → IN_REVIEW → PUBLISHED | SCHEDULED | ARCHIVED`, revisions on each change,
  `submit` publishes immediately for callers holding `blog.publish`, otherwise moves to `IN_REVIEW`.
  `PostService.publishDue` (scheduler + `POST /api/v1/internal/publish-due`, guarded by `X-Internal-Token`)
  flips due scheduled posts.
- Permissions (`blog.write` / `blog.review` / `blog.publish` / `blog.admin`) are enforced in the service
  layer (`PostService` / `AuthorService`), not in the servlet filter — the shared `AuthFilter.RouteRule`
  matches exact URIs unless the pattern ends in `/*`, so per-prefix filter rules would be a no-op or a
  foot-gun. Callers must be an approved `AuthorProfile` to write.
- Comments: moderation queue (default `always`), honeypot field `website` (silently rejected), rate limit
  of 5/hour per IP-hash, reply depth 1, `PENDING`/`APPROVED`/`SPAM`.
- Newsletter: double opt-in with confirmation/unsubscribe tokens; email sent through an in-service
  `MailClient` (Resend).
- Public view/like counters and an AI writing assistant (`AiAssistService`, phase 1).
- 16 tests: `BlogWorkflowTest` (3), `SlugifierTest` (7), `HtmlSanitizerTest` (6).

### Gateway
- `PUBLIC_READ_ROUTES=blog:public` makes `GET /api/v1/blog/public/**` reachable without a token; every
  other blog route still requires a valid token.
- Contract unchanged: `/api/v1/{service}/{path}` → `{service}/api/v1/{path}` (the service name never
  appears in backend paths). Controllers therefore live at `/api/v1/...` with public reads at
  `/api/v1/public/**`.

### Frontend (Next.js)
- Route-group split: public blog under `app/(blog)/blog/**`, editorial admin under `app/(app)/editor/**`
  (so there are never two pages competing for `/blog`).
- Public blog: index, `category/[category]`, `[category]/[slug]`, `tag/[tag]`, `tags`, `search`,
  `author/[id]`; components PostCard/PostGrid/Pager/SearchBox/NewsletterForm/CommentForm/PostEngagement/JsonLd.
- Editorial: dashboard, `new`, `[id]`, review queue, comments, authors, taxonomy, newsletter; TipTap v3
  rich-text editor (`RichTextEditor`, `PostEditor`, `BlogDashboard`).
- SEO: per-page metadata with canonical + Open Graph (`lib/seo.ts`), `BlogPosting`/`BreadcrumbList`
  JSON-LD, `robots.txt`, dynamic `sitemap.xml`, `rss.xml`, `noindex` on search and other non-canonical
  pages, CDN image hosts in `next.config.js` (standalone output). Sitemap and RSS are `force-dynamic` so
  they are never pre-rendered empty.
- `frontend/.env.example` documents the frontend env; `NEXT_PUBLIC_BLOG_URL` is an origin (local
  `http://localhost:3300`, prod `https://blog.ROOT_DOMAIN`) used for canonical URLs. Dev/start port moved
  to `3300` to match config.

### Infra and ops
- `docker-compose.yml`: blog-service block; Elasticsearch 8.13 + Kibana (search — never publicly exposed);
  self-hosted Umami (cookieless analytics, so no consent banner needed); `es_data` volume.
- `deploy/nginx/templates/site.conf.template`: apex landing, `app.`, `blog.`, `api.`, `cdn.`, `search.`,
  `analytics.` + wildcard; TLS blocks selected by `CERT_MODE`.
- `ops/` package (single place for provisioning and periodic work):
  - `ops/setup/` — `secrets`, `check`, `tunnel`, `dns`, `tls`, `nginx`, `search`, `mail`, `analytics`, `all`.
  - `ops/periodic/` — `dns_sync`, `tls_watch`, `search_sync`, `publish_scheduled`, `sitemap_ping`,
    `backup_watch`, `run_all`.
  - `ops/tests/test_ops.py` (14), `ops/README.md`; `scripts/setup.sh`, `scripts/periodic.sh`,
    `scripts/install-periodic.sh`.
- Cloudflare API drives subdomain records + SSL, with `DOMAIN_MODE=local|a-record|tunnel`; the domain is
  replaceable by editing one file. `CERT_MODE=origin-ca|letsencrypt-dns`.
- All env keys/placeholders are in `.env.example` (root) and `frontend/.env.example`, ready to fill on the
  target server. `docs/BACKUPS.md` / `backups/README.md` cover backups.

## Bugs found and fixed during QA
- Gateway path alignment: blog backend paths and the gateway contract disagreed (fixed in `832726b`).
- Permission checks moved from the servlet filter to the service layer (`9bb0a25`).
- Hibernate 6 maps `@Lob` `String` to a CLOB, and reading a published post back failed with
  `Unable to access lob stream` (public API 500). The three body columns now map to `LONGVARCHAR`.
- `GlobalExceptionHandler` returned 500 without logging the cause; it now logs the exception.
- Next hands dynamic route segments back still percent-encoded, so Persian category/tag slugs never
  matched and 404ed; segments are now decoded. Taxonomy lookups read fresh so a just-created slug resolves.
- Frontend port (3000 vs 3300) and stale category nav link.

## Test results (real)
- Java (JDK 21): blog-service **16 passed** (Workflow 3, Slugifier 7, Sanitizer 6) + common-security
  **19 passed**; `mvn -o -pl blog-service -am test` BUILD SUCCESS.
- core pytest: **74 passed**. ops pytest: **14 passed**. frontend vitest: **19 passed**.
- `npx tsc --noEmit` clean (except pre-existing vitest-globals noise in `tests/*.test.ts`);
  `next build` succeeds with all routes.
- Live smoke (Postgres + blog-service + core gateway + `next dev`): published a Persian post through the
  editorial API, then confirmed — public API 200 without a token via the gateway
  (`/api/v1/blog/public/**`), private route 401 without a token, wrong internal token 401 and right token
  publishes due posts; comment submit → queue → approve → public; newsletter double opt-in; search;
  `/blog`, category, tag, post (JSON-LD + canonical + comments), `/sitemap.xml`, `/rss.xml` all 200.

## Known limitations / follow-ups
- Full `docker-compose` bring-up could not be completed in this sandbox: the root filesystem is nearly
  full, and `minio/minio`, `grafana/promtail`, `grafana/grafana` fail to pull from the configured mirror
  (`docker.arvancloud.ir`). `docker compose config -q` is valid; run `scripts/dev-up.sh` on a real Docker
  host. MinIO was retagged locally (`pgsty/minio`) as a workaround for the one smoke test.
- Maven Central is unreachable here: use `mvn -o` offline, or `-s services/docker-maven-settings.xml`
  (aliyun mirror).
- Elasticsearch/Kibana/Umami are wired but not exercised live in this sandbox.
- `git push` is currently denied: the GitHub deploy key is read-only
  (`Permission to mazda-alipour/erpforce.git denied to deploy key`). Enable "Allow write access" on the
  key (or add it as an account SSH key), then push.
- All commits for this phase are local only.
