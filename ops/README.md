# ops — provisioning and recurring operations

Two families of work, both driven by the same `.env` as docker compose:

| Where | Kind | Run |
| --- | --- | --- |
| `ops/setup/` | one-off / on-change provisioning | `scripts/setup.sh [step] [--dry-run]` |
| `ops/periodic/` | recurring checks that fix drift | `scripts/periodic.sh <task>` (cron/systemd) |

## Setup steps (`scripts/setup.sh`)

| Step | Does |
| --- | --- |
| `secrets` | fills every empty secret in `.env` (JWT, internal token, blog token, DB/MinIO/Grafana/Umami/ES passwords) |
| `check` | validates `.env` for the configured `DOMAIN_MODE`, verifies the Cloudflare token, prints host → upstream |
| `tunnel` | creates the cloudflared tunnel, writes its id+token to `.env`, publishes ingress rules |
| `dns` | creates/repairs every subdomain record (A or CNAME) + the `*` wildcard |
| `tls` | Cloudflare zone settings (Full strict, min TLS 1.2, Always HTTPS, HSTS) + certificate (Origin CA or Let's Encrypt wildcard) |
| `nginx` | renders `deploy/nginx/conf.d/<host>.conf` from the template and reloads nginx |
| `search` | creates the Elasticsearch index template + `*_posts` index |
| `mail` | registers the sender domain in Resend and publishes SPF/DKIM/MX into Cloudflare |
| `analytics` | publishes the Umami script URL; reminds you to paste the website id |
| `all` | everything that applies to the current mode (local mode skips domain steps) |

Moving to another domain: edit `ROOT_DOMAIN` + `*_HOST` + `*_URL` values, then `scripts/setup.sh`.

## Periodic tasks (`ops/periodic/`)

| Task | Schedule | What it does |
| --- | --- | --- |
| `publish_scheduled` | every minute | POSTs blog-service `internal/publish-due` — scheduled posts always go live |
| `search_sync` | every 15 min | mirrors published posts into Elasticsearch, prunes stale docs |
| `dns_sync` | hourly | repairs DNS drift against `.env` (deleted record, changed IP, lost proxy flag) |
| `sitemap_ping` | daily 04:00 | checks `robots.txt`/`sitemap.xml`/`rss.xml` are public and valid, pings configured endpoints |
| `tls_watch` | daily 05:00 | warns/renews when a certificate has <30 days left |
| `backup_watch` | daily 06:00 | fails loudly when the newest dump is older than `BACKUP_MAX_AGE_HOURS` |

Install the schedule with `scripts/install-periodic.sh` (systemd timers by default; it prints crontab lines too).
Every task takes a lock, so overlapping ticks are skipped instead of racing.

## Layout

```
ops/lib/       env.py (.env reader/writer) · http.py (stdlib HTTP + TLS probe)
               cloudflare.py (DNS/settings/certs/tunnel) · domain.py (host→upstream map)
               render.py ({{PLACEHOLDER}} templating)
ops/setup/     __main__.py — the steps above
ops/periodic/  common.py (log + single-instance lock) + one file per task
ops/tests/     pytest suite (env, drift, render, dispatch) — part of run-all-tests.sh
```
