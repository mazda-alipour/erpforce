# Backup and restore notes

## PostgreSQL (per-service databases)
- Each service owns one database (auth_db, file_db, ... support_db). Dump individually or all:
  `docker exec erp-postgres pg_dumpall -U erp | gzip > backup-$(date +%F).sql.gz`
- Restore: `gunzip -c backup.sql.gz | docker exec -i erp-postgres psql -U erp`
- Schedule: nightly `pg_dumpall` plus WAL archiving in production; keep 30 daily + 12 monthly copies.

## MongoDB (import staging, agent/automation data)
- `docker exec erp-mongo mongodump --out /backup/mongo-$(date +%F)` then archive `/backup`.
- Staging collections are reproducible from the original import files; agent run audit is not
  reproducible and must be retained per your retention policy.

## MinIO
- Public bucket (CDN assets) is reproducible from `cdn-assets/` in the repository.
- Private tenant documents must be backed up: `mc mirror --overwrite local/erp-private /backup/minio-private`.

## Redis
- OTPs, rate-limit windows and caches are ephemeral — no backup needed. Refresh tokens live in
  PostgreSQL (auth_db) and are covered by the database dump.

## Config and secrets
- The single `.env` file contains all secrets: back it up encrypted (age/gpg) outside the servers,
  never to the same host. `.env.example` documents every variable.
