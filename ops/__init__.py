"""ops — deployment plumbing that is not part of the application runtime.

    ops/lib/       shared helpers (env file, HTTP, Cloudflare API)
    ops/setup/     one-off provisioning: secrets, DNS, TLS, nginx, search index
    ops/periodic/  recurring tasks (cron/systemd): DNS drift, TLS expiry,
                   search index sync, scheduled publishing, sitemap ping, backups

Everything reads the same .env as docker compose and never hardcodes a domain,
so moving the stack to another domain is `edit ROOT_DOMAIN; re-run setup`.
"""
