# OpsFlow Deployment and Operations Runbook

## 1. Required environment variables (production)

Never commit `.env` or production secrets. Provide these via your hosting platform's secret manager:

| Variable | Description | Example / Notes |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Active Spring profile | `prod` |
| `SPRING_DATASOURCE_URL` | Managed PostgreSQL JDBC URL with TLS | `jdbc:postgresql://<host>:5432/opsflow?sslmode=require` |
| `SPRING_DATASOURCE_USERNAME` | Database application user | Least-privilege role |
| `SPRING_DATASOURCE_PASSWORD` | Database password | Managed secret |
| `AUTH_SIGNING_SECRET` | HMAC-SHA256 JWT signing key | At least 32 random bytes (`openssl rand -base64 48`) |
| `FRONTEND_ORIGIN` | Allowed CORS origin | Exact HTTPS origin, e.g. `https://opsflow.example.com` |
| `VITE_API_BASE_URL` | Frontend build-time API base | `/api/v1` (same-origin proxy) or `https://api.opsflow.example.com/api/v1` |

## 2. Security & cookie settings in `prod`

- `application-prod.yml` sets `app.auth.cookie-secure: true` (`SameSite=Lax`, `HttpOnly=true`). Terminate TLS at the reverse proxy/platform edge so `Secure` cookies are transmitted.
- `application-prod.yml` sets `spring.flyway.locations: classpath:db/migration` — local demo seed data (`db/seed/local/R__seed_local_data.sql`) is **never** executed in `prod`.

## 3. Database migrations & rollback strategy

1. **Before deploying a new backend version:** Take a managed PostgreSQL snapshot/backup.
2. **Forward migrations:** Flyway runs automatically on startup (`V1`..`V4`+) and Hibernate validates the schema (`ddl-auto: validate`). Never modify an already-applied migration.
3. **Rollback:** Because Flyway migrations are forward-only, roll back by restoring the pre-deploy database snapshot (if a schema change is incompatible) or deploying a forward-fix migration alongside the previous application image.

## 4. Health checks & operational visibility

- **Liveness:** `GET /actuator/health/liveness` (`{"status":"UP"}`, `show-details: never`)
- **Readiness:** `GET /actuator/health/readiness` (`{"status":"UP"}`, `show-details: never`)
- **Logs:** Console logs include ISO-8601 UTC timestamps and `[correlationId]` MDC values (`%X{correlationId:-none}`).
- **Outbox failures:** `ADMIN` users can inspect failed outbox deliveries via `GET /api/v1/outbox/failed` (`lastErrorCode` is sanitized; no stack traces exposed).

## 5. Local full-stack container verification

```bash
# Start PostgreSQL, backend, and nginx frontend together
docker compose --profile fullstack up --build -d

# Check status and logs
docker compose --profile fullstack ps
docker compose --profile fullstack logs -f backend
```
