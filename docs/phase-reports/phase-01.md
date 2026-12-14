# Phase 1 - Core gateway + auth-service (report)

## What was built
- core: `TokenVerifier` (PyJWT, HS256, same secret/issuer as auth-service), `GatewayProxy` (`/api/v1/{service}/{path}` catch-all, reserved names rejected, invalid tokens rejected at the edge with 401, unreachable services mapped to 502, X-Request-Id + X-Tenant-Id + Authorization forwarded), `/api/v1/system/status` aggregation, correlation middleware.
- auth-service: tenants, roles (permissions sets), users; JWT access tokens (claims sub/tid/roles/perms) + rotating refresh tokens (SHA-256 hashed at rest, revocation); SMS OTP login via farazsms.com in two modes (`SMS_OTP_MODE=simple|pattern`); Google login via the documented tokeninfo endpoint with audience/expiry checks and identity linking (google subject + email) to one user; OTP stored in Redis with TTL, attempt limit, per-phone and per-IP rate limits; route rules per controller with RBAC permissions (tenant.read/write, user.read/write, role.read/write); bootstrap runner creating default tenant, `admin`/`user` roles and an admin account from `BOOTSTRAP_ADMIN_PHONE`; auto-provisioning of new phone users into the default tenant; OpenAPI docs at /swagger-ui.html.
- shared library: `RateLimitException` (HTTP 429) and exact-path route matching.

## How to run
- auth alone: `mvn -f services/pom.xml -pl auth-service -am spring-boot:run` (H2 default; set SPRING_DATASOURCE_URL for PostgreSQL, REDIS_URL for OTP store)
- through gateway: core `:8080` then `/api/v1/gateway/auth/...` (compose wiring already done)
- flows: `POST /api/v1/auth/login {phone}` -> OTP SMS -> `POST /api/v1/auth/verify {phone, code}` -> `{accessToken, refreshToken}`; `POST /api/v1/auth/google {idToken}`; `POST /api/v1/auth/refresh`; `GET /api/v1/auth/me`.

## Test results (real)
- core pytest: 24 passed (gateway forwarding/auth/error-mapping 7, token verifier 6, registry/status/health 11).
- Maven reactor: common-security 15 + auth-service 33 = 48 tests passed, BUILD SUCCESS. Coverage includes OTP issue/verify/rate-limit, token rotation & revocation, Google verification (aud/expiry/provider failure), farazsms simple+pattern payloads, SMS failure handling, controller contracts with the shared error shape, H2 persistence + duplicate-phone integrity.

## Known limitations
- farazsms.com endpoint paths implemented per their published REST scheme (api2.ippanel.com); the owner must confirm exact paths/params against their account docs - it is isolated in one class (`FarazSmsClient`).
- Google login verifies id tokens (Identity Services flow); server-side OAuth code exchange is not implemented yet.
- No Docker in sandbox: Redis-backed OTP flows are unit-tested with mocks; live Redis/Postgres run happens via compose on a Docker machine.

## Next phase
Phase 2 - file-service (MinIO buckets, CDN assets, presigned URLs) + notification-service (SMS/email/in-app with delivery history).
