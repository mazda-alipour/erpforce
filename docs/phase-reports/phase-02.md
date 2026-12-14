# Phase 2 - Files + Notifications (report)

## What was built
- file-service: MinIO integration (`MinioClient` bean from env), tenant-owned object metadata in PostgreSQL, upload (multipart) to private bucket for documents and public bucket for CDN assets, download streaming, presigned GET URLs with configurable expiry, deletion, CDN URL building (`MINIO_CDN_PUBLIC_URL`), tenant isolation enforced in the service layer (platform admin `*` may cross), RBAC route rules (`file.read`/`file.write`), OpenAPI.
- notification-service: unified dispatcher with per-message delivery history (`Notification` PENDING→SENT/FAILED with error), channels SMS (shared `FarazSmsClient`), EMAIL (SMTP via Spring Mail), in-app notifications with per-user notification center and read marking; RBAC route rules; OpenAPI.
- shared library: `FarazSmsClient` moved into common-security and reused by both auth and notification (no duplicated provider logic).
- compose: file-service + notification-service wired with healthchecks; Dockerfile builds all service jars.

## How to run
- file alone: `mvn -f services/pom.xml -pl file-service -am spring-boot:run` (needs MinIO at MINIO_ENDPOINT)
- notification alone: `mvn -f services/pom.xml -pl notification-service -am spring-boot:run`
- via gateway: `/api/v1/gateway/file/...`, `/api/v1/gateway/notification/...`
- endpoints: `POST /api/v1/files` (multipart, purpose), `GET /api/v1/files/{id}/presigned-url`, `POST /api/v1/assets` (public), `POST /api/v1/notifications` (channel SMS|EMAIL), `GET /api/v1/in-app/my`.

## Test results (real)
- Maven reactor: common-security 19 (includes 4 new FarazSmsClient payload tests), auth-service 33, file-service 10, notification-service 12 → 74 tests, 0 failures, BUILD SUCCESS.
- Core pytest still green (24).

## Known limitations
- Presigned URLs/CDN only live-tested against MinIO via unit-level mocks in this sandbox (no Docker); compose bring-up will exercise the real client.
- Email is plain SMTP text (no HTML templates yet); no retry queue for failed deliveries yet (recorded as FAILED).

## Next phase
Phase 3 - integration-service: generic Excel/CSV import pipeline with normalization, canonical models, mapping profiles, preview, validation, commit and MongoDB staging.
