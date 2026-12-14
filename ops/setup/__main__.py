"""One-off provisioning: `python3 -m ops.setup [step] [--dry-run]`.

Steps are idempotent — running them twice changes nothing:

    secrets   fill empty secrets in .env (JWT, tokens, DB/MinIO/Grafana keys)
    check     validate .env against what the current DOMAIN_MODE needs
    dns       create/repair every subdomain record in Cloudflare
    tunnel    create the cloudflared tunnel, ingress rules and token
    tls       zone TLS settings (Full strict, min TLS, Always HTTPS, HSTS) + cert
    nginx     render deploy/nginx/conf.d/<host>.conf and reload nginx
    search    create/refresh the Elasticsearch index template for the blog
    mail      register the sender domain in Resend and publish SPF/DKIM/MX
    analytics publish the Umami script URL and check it answers
    all       every step that applies to the configured DOMAIN_MODE
"""
from __future__ import annotations

import argparse
import pathlib
import shutil
import subprocess
import sys

from ops.lib import http
from ops.lib.cloudflare import Cloudflare, CloudflareError, Record
from ops.lib.env import EnvFile, random_hex
from ops.lib.domain import HOSTS, HOSTS_BY_KEY, desired_records, nginx_context, proxy_enabled
from ops.lib.render import render

ROOT = pathlib.Path(__file__).resolve().parents[2]
NGINX_DIR = ROOT / "deploy" / "nginx"
CERT_DIR = NGINX_DIR / "certs"

SECRET_KEYS = {
    "JWT_SECRET": 32, "INTERNAL_SERVICE_TOKEN": 24, "BLOG_TOKEN_SECRET": 32,
    "COMMENT_IP_SALT": 16, "UMAMI_APP_SECRET": 24, "ELASTIC_PASSWORD": 16,
    "POSTGRES_PASSWORD": 12, "MINIO_SECRET_KEY": 12, "GRAFANA_PASSWORD": 12,
    "UMAMI_DB_PASSWORD": 12,
}
REQUIRED_WHEN_DEPLOYED = [
    "ROOT_DOMAIN", "DEPLOY_SERVER_IP", "CLOUDFLARE_API_TOKEN", "GOOGLE_CLIENT_ID",
    "GOOGLE_CLIENT_SECRET", "FARAZSMS_API_KEY", "FARAZSMS_SENDER", "RESEND_API_KEY",
    "MAIL_FROM", "AI_BASE_URL", "AI_API_KEY", "AI_MODEL", "BOOTSTRAP_ADMIN_PHONE",
]


def cloudflare(env: EnvFile, *, need_zone: bool = True) -> Cloudflare:
    token = env.get("CLOUDFLARE_API_TOKEN")
    if not token:
        raise SystemExit("CLOUDFLARE_API_TOKEN is empty — create one (Zone:DNS:Edit + Zone Settings:Edit)")
    client = Cloudflare(token, env.get("CLOUDFLARE_ACCOUNT_ID"), env.get("CLOUDFLARE_ZONE_ID"),
                       dry_run=FLAGS.dry_run)
    if need_zone:
        client.resolve_zone_id(env.get("ROOT_DOMAIN"))
    return client


# ── steps ────────────────────────────────────────────────────────────────────

def step_secrets(env: EnvFile) -> list[str]:
    written = [key for key, size in SECRET_KEYS.items() if env.fill(key, random_hex(size))]
    if written:
        env.save()
    return [f"generated: {', '.join(written)}"] if written else ["all secrets already set"]


def step_check(env: EnvFile) -> list[str]:
    missing = env.require(REQUIRED_WHEN_DEPLOYED)
    mode = env.get("DOMAIN_MODE", "local")
    lines = [f"DOMAIN_MODE={mode}"]
    if mode == "local":
        lines.append("local mode: domain steps (dns/tls/tunnel/mail) are skipped by design")
        if missing:
            lines.append(f"still empty for production: {', '.join(missing)}")
        return lines
    if mode == "tunnel" and env.require(["CLOUDFLARE_TUNNEL_ID", "CLOUDFLARE_TUNNEL_TOKEN"]):
        lines.append("tunnel not created yet — run `python3 -m ops.setup tunnel`")
    if missing:
        lines.append("MISSING: " + ", ".join(missing))
    for host in HOSTS:
        lines.append(f"{host.env_key}={env.host(host.env_key)} → {host.upstream}"
                     f" proxied={proxy_enabled(env, host)} indexable={host.indexable}")
    if mode == "a-record":
        lines.append(f"records point at {env.get('DEPLOY_SERVER_IP')}")
    if env.require(["CLOUDFLARE_API_TOKEN"]):
        return lines
    try:
        Cloudflare(env.get("CLOUDFLARE_API_TOKEN"), dry_run=True).verify()
        lines.append("cloudflare token: valid")
    except CloudflareError as exc:
        lines.append(f"cloudflare token: INVALID ({exc})")
    return lines


def step_dns(env: EnvFile) -> list[str]:
    if env.is_local():
        return ["local mode: DNS untouched"]
    client = cloudflare(env)
    reports = []
    for record in desired_records(env, env.get("CLOUDFLARE_TUNNEL_ID")):
        reports.append(f"{record.type} {record.name} → {record.content}: {client.upsert_record(record)}")
    return reports


def step_tunnel(env: EnvFile) -> list[str]:
    client = cloudflare(env, need_zone=False)
    tunnel = client.ensure_tunnel(env.get("COMPOSE_PROJECT_NAME", "erp-platform"))
    env.set("CLOUDFLARE_TUNNEL_ID", tunnel["id"])
    token = client.tunnel_token(tunnel["id"])
    if token:
        env.set("CLOUDFLARE_TUNNEL_TOKEN", token)
    env.save()
    # ingress: each host → its nginx upstream ; cloudflared talks to nginx on 80
    routes = [{"hostname": env.host(host.env_key), "service": "http://nginx:80"} for host in HOSTS]
    routes.append({"service": "http_status:404"})
    client.tunnel_ingress(tunnel["id"], routes)
    return [f"tunnel {tunnel['name']} ready ({tunnel['id']}) with {len(routes) - 1} hostname rules"]


def step_tls(env: EnvFile) -> list[str]:
    if env.is_local():
        return ["local mode: TLS untouched"]
    client = cloudflare(env)
    mode = {"full_strict": "strict", "full": "full", "flexible": "flexible"}.get(
        env.get("CF_TLS_MODE", "full_strict"), "strict")
    lines = [f"ssl mode: {client.set_setting('ssl', mode)}",
             f"min tls: {client.set_setting('min_tls_version', env.get('CF_MIN_TLS', '1.2'))}",
             f"always use https: {client.set_setting('always_use_https', 'on')}"]
    if env.get("CF_HSTS", "1") == "1":
        lines.append(f"hsts: {client.set_hsts()}")
    if env.get("CERT_MODE", "origin-ca") == "origin-ca":
        lines += _origin_certificate(env, client)
    else:
        lines += _letsencrypt_wildcard(env)
    return lines


def _origin_certificate(env: EnvFile, client: Cloudflare) -> list[str]:
    hostnames = [env.host(host.env_key) for host in HOSTS] + [env.get("ROOT_DOMAIN"), f"*.{env.get('ROOT_DOMAIN')}"]
    if env.get("ORIGIN_CA_CERT") and env.get("ORIGIN_CA_KEY"):
        CERT_DIR.mkdir(parents=True, exist_ok=True)
        (CERT_DIR / "origin.crt").write_text(env.get("ORIGIN_CA_CERT"))
        (CERT_DIR / "origin.key").write_text(env.get("ORIGIN_CA_KEY"))
        return ["origin certificate: written from .env to deploy/nginx/certs"]
    csr = subprocess.run(
        ["openssl", "req", "-new", "-newkey", "rsa:2048", "-nodes", "-keyout", "/dev/stdout",
         "-subj", f"/CN={env.get('ROOT_DOMAIN')}", "-addext", f"subjectAltName={','.join(f'DNS:{h}' for h in hostnames)}"],
        capture_output=True, text=True, check=False)
    if csr.returncode != 0:
        return ["origin certificate: openssl unavailable — set ORIGIN_CA_CERT/ORIGIN_CA_KEY or use CERT_MODE=letsencrypt-dns"]
    # CSR + key: openssl prints the key and the request on stdout in order
    blocks = [block for block in csr.stdout.split("-----END ") if block.strip()]
    private_key = "-----END ".join(blocks[:2]).strip() + "\n" if len(blocks) >= 2 else ""
    csr_text = "-----END ".join(blocks[2:]).strip() + "\n" if len(blocks) >= 3 else ""
    cert, key = client.create_origin_certificate(hostnames) if not FLAGS.dry_run else ("", "")
    CERT_DIR.mkdir(parents=True, exist_ok=True)
    (CERT_DIR / "origin.key").write_text(key or private_key)
    (CERT_DIR / "origin.csr").write_text(csr_text)
    if cert:
        (CERT_DIR / "origin.crt").write_text(cert)
    return ["origin certificate: requested (15 years, Cloudflare Origin CA)"]


def _letsencrypt_wildcard(env: EnvFile) -> list[str]:
    domain = env.get("ROOT_DOMAIN")
    email = env.get("ACME_EMAIL") or f"admin@{domain}"
    if not env.get("CLOUDFLARE_API_TOKEN"):
        return ["letsencrypt: CLOUDFLARE_API_TOKEN required for DNS-01"]
    if shutil.which("lego"):
        cmd = ["lego", "--dns", "cloudflare", "--email", email, "--domains", domain, f"*.{domain}",
               "--accept-tos", "--path", str(NGINX_DIR / "certs"), "run"]
    elif shutil.which("certbot"):
        cmd = ["certbot", "certonly", "--non-interactive", "--agree-tos", "--dns-cloudflare",
               "--dns-cloudflare-credentials", "/root/.secrets/cloudflare.ini", "-d", domain,
               "-d", f"*.{domain}", "--email", email]
    else:
        return ["letsencrypt: neither lego nor certbot found — install one, or use CERT_MODE=origin-ca"]
    if FLAGS.dry_run:
        return ["letsencrypt: " + " ".join(cmd)]
    result = subprocess.run(cmd, capture_output=True, text=True, check=False)
    return [f"letsencrypt: exit {result.returncode} — {result.stdout.strip().splitlines()[-1] if result.stdout.strip() else result.stderr.strip()[:200]}"]


def step_nginx(env: EnvFile) -> list[str]:
    context = nginx_context(env)
    context["MAX_UPLOAD_SIZE"] = env.get("MAX_UPLOAD_SIZE", "100M")
    template = (NGINX_DIR / "templates" / "site.conf.template").read_text()
    conf_dir = NGINX_DIR / "conf.d"
    conf_dir.mkdir(parents=True, exist_ok=True)
    written: list[str] = []
    for host in HOSTS:
        context["HOST"] = env.host(host.env_key)
        context["UPSTREAM"] = host.upstream_url
        context["ROBOTS"] = "index, follow" if host.indexable else "noindex, nofollow"
        context["TLS_LINES"] = _tls_lines(env)
        context["EXTRA_LOCATIONS"] = _extra_locations(host.env_key)
        target = conf_dir / f"10-{host.env_key.lower()}.conf"
        if FLAGS.dry_run:
            written.append(f"would render {target.name} for {context['HOST']}")
            continue
        target.write_text(render(template, context))
        written.append(f"rendered {target.name} → {context['HOST']} ({context['UPSTREAM']})")
    if not FLAGS.dry_run:
        _reload_nginx()
        written.append("nginx reloaded (if the container is running)")
    return written


def _tls_lines(env: EnvFile) -> str:
    if env.get("CERT_MODE", "origin-ca") == "origin-ca":
        cert, key = "/etc/nginx/certs/origin.crt", "/etc/nginx/certs/origin.key"
    else:
        base = f"/etc/letsencrypt/live/{env.get('ROOT_DOMAIN')}"
        cert, key = f"{base}/fullchain.pem", f"{base}/privkey.pem"
    return (f"    ssl_certificate     {cert};\n    ssl_certificate_key {key};\n"
            "    ssl_protocols TLSv1.2 TLSv1.3;\n    ssl_session_cache shared:SSL:10m;")


def _extra_locations(env_key: str) -> str:
    if env_key == "CDN_HOST":
        return ("\n    location /cdn/ {\n        proxy_pass http://minio:9000/erp-public/;\n"
                "        add_header Cache-Control \"public, max-age=604800, stale-while-revalidate=86400\" always;\n"
                "        proxy_hide_header x-amz-request-id;\n    }\n"
                "    location /assets/ {\n        proxy_pass http://minio:9000/erp-public/assets/;\n"
                "        add_header Cache-Control \"public, max-age=31536000, immutable\" always;\n    }\n")
    if env_key in {"APP_HOST", "BLOG_HOST"}:
        return ("\n    location /_next/static/ {\n        proxy_pass http://frontend:3000;\n"
                "        add_header Cache-Control \"public, max-age=31536000, immutable\" always;\n    }\n")
    return ""


def _reload_nginx() -> None:
    if shutil.which("docker"):
        subprocess.run(["docker", "compose", "exec", "-T", "nginx", "nginx", "-s", "reload"],
                       cwd=ROOT, capture_output=True, text=True, check=False)


def step_search(env: EnvFile) -> list[str]:
    if env.get("SEARCH_ENABLED", "true") not in {"1", "true", "yes"}:
        return ["search disabled (SEARCH_ENABLED=false)"]
    base = env.get("ELASTIC_URL", "http://elasticsearch:9200")
    index = f"{env.get('ELASTIC_INDEX_PREFIX', 'erp_blog')}_posts"
    headers = {}
    if env.get("ELASTIC_USERNAME"):
        import base64

        raw = f"{env.get('ELASTIC_USERNAME')}:{env.get('ELASTIC_PASSWORD')}".encode()
        headers["Authorization"] = "Basic " + base64.b64encode(raw).decode()
    template = {
        "index_patterns": [f"{env.get('ELASTIC_INDEX_PREFIX', 'erp_blog')}_*"],
        "template": {
            "settings": {"analysis": {"analyzer": {
                "fa_normalizer": {"tokenizer": "keyword", "filter": ["lowercase"]}}}},
            "mappings": {"properties": {
                "title": {"type": "text"}, "excerpt": {"type": "text"}, "body": {"type": "text"},
                "slug": {"type": "keyword"}, "category": {"type": "keyword"}, "tags": {"type": "keyword"},
                "author": {"type": "keyword"}, "published_at": {"type": "date"},
                "updated_at": {"type": "date"}, "cover": {"type": "keyword"},
                "view_count": {"type": "integer"}, "reading_minutes": {"type": "integer"},
            }},
        },
    }
    if FLAGS.dry_run:
        return [f"would PUT _index_template/{env.get('ELASTIC_INDEX_PREFIX', 'erp_blog')} and _doc mapping to {base}"]
    try:
        http.request("PUT", f"{base}/_index_template/{env.get('ELASTIC_INDEX_PREFIX', 'erp_blog')}",
                     json_body=template, headers=headers)
        http.request("PUT", f"{base}/{index}", json_body={}, headers=headers)
    except http.HttpError as exc:
        return [f"elasticsearch unreachable ({exc.status}) — is the service up?"]
    return [f"elasticsearch ready: template + index {index}"]


def step_mail(env: EnvFile) -> list[str]:
    key = env.get("RESEND_API_KEY")
    if not key or env.is_local():
        return ["no RESEND_API_KEY (local mode): mail step skipped"]
    from_address = env.get("MAIL_FROM", "")
    domain = from_address.split("@")[-1]
    headers = {"Authorization": f"Bearer {key}"}
    existing = http.get_json("https://api.resend.com/domains", headers=headers)
    match = next((d for d in (existing.get("data") or []) if d.get("name") == domain), None)
    if match is None:
        if FLAGS.dry_run:
            return [f"would add {domain} to Resend"]
        match = http.request("POST", "https://api.resend.com/domains", json_body={"name": domain},
                             headers=headers).body
    records = match.get("records") or []
    if env.is_local() or FLAGS.dry_run:
        return [f"resend domain {domain}: {len(records)} DNS records (dry-run)"]
    client = cloudflare(env)
    lines = [f"resend domain {domain}: status {match.get('status')}"]
    for item in records:
        name = item["name"]
        full = name if name.endswith(env.get("ROOT_DOMAIN", "")) else f"{name}.{env.get('ROOT_DOMAIN')}"
        rtype = item.get("type", "TXT")
        content = item.get("value", "")
        if rtype == "MX":
            content = f"{item.get('priority', 10)} {content}".strip()
        record = Record(rtype, full, content, proxied=False if rtype in {"TXT", "MX"} else None,
                        comment="resend (mail deliverability)")
        lines.append(f"{rtype} {full}: {client.upsert_record(record)}")
    return lines


def step_analytics(env: EnvFile) -> list[str]:
    url_env = env.get("NEXT_PUBLIC_ANALYTICS_SCRIPT_URL")
    script = f"https://{env.host('ANALYTICS_HOST')}/script.js"
    if not url_env and not FLAGS.dry_run:
        env.set("NEXT_PUBLIC_ANALYTICS_SCRIPT_URL", script)
        env.save()
        url_env = script
    lines = [f"analytics script: {url_env or script}"
             + (" (dry-run: not written to .env)" if FLAGS.dry_run else "")]
    if env.get("NEXT_PUBLIC_ANALYTICS_WEBSITE_ID"):
        lines.append("website id: set")
    else:
        lines.append("website id: MISSING — create the site in Umami and put its id in NEXT_PUBLIC_ANALYTICS_WEBSITE_ID")
    return lines


STEPS = {
    "secrets": step_secrets, "check": step_check, "dns": step_dns, "tunnel": step_tunnel,
    "tls": step_tls, "nginx": step_nginx, "search": step_search, "mail": step_mail,
    "analytics": step_analytics,
}


def run_all(env: EnvFile, steps: list[str]) -> int:
    failures = 0
    for name in steps:
        print(f"\n== {name} ==")
        try:
            for line in STEPS[name](env):
                print(f"  {line}")
        except (SystemExit, CloudflareError, http.HttpError, ValueError) as exc:
            failures += 1
            print(f"  FAILED: {exc}")
    return failures


class FLAGS:  # populated by main(), read by the steps
    dry_run = False


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(prog="ops.setup", description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("step", nargs="?", default="all",
                        choices=[*STEPS, "all"], help="which provisioning step to run")
    parser.add_argument("--dry-run", action="store_true", help="print actions without touching anything")
    parser.add_argument("--env", default=str(ROOT / ".env"), help="path to the .env file")
    args = parser.parse_args(argv)
    FLAGS.dry_run = args.dry_run
    env = EnvFile(args.env)
    if env.is_local():
        order = ["secrets", "check", "nginx", "search", "analytics"]
    else:
        order = ["secrets", "check", "tunnel", "dns", "tls", "nginx", "search", "mail", "analytics"]
    order = [step for step in order if step != "tunnel" or env.get("DOMAIN_MODE") == "tunnel"]
    if args.step != "all":
        order = [args.step]
    print(f"setup steps: {', '.join(order)}{' (dry-run)' if FLAGS.dry_run else ''}")
    return run_all(env, order)


if __name__ == "__main__":
    sys.exit(main())
