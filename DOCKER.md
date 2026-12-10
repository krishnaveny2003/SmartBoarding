# Docker deployment

This Compose setup runs only the React/Nginx frontend and the Spring Boot backend. The backend connects to the existing MongoDB Atlas database using `MONGODB_URI`; **there is no MongoDB container and no database migration**.

## Prerequisites

- Docker Engine/Desktop with Docker Compose v2
- An accessible MongoDB Atlas cluster and database user
- Java and Node.js are not needed on the host for Docker image builds

## Configure environment and Atlas

1. Copy the backend sample environment file and edit it locally:

   ```powershell
   Copy-Item smartboarding/.env.example smartboarding/.env
   ```

2. Replace `MONGODB_URI` with the existing Atlas URI, preserving the current database name (`boarding_house_db`) and collections. URL-encode special characters in the database username/password. Keep the URI only in the ignored `.env` file or a secrets manager.
3. Generate a Base64-encoded JWT signing key of at least 32 bytes and set `JWT_SECRET`.
4. Configure `FRONTEND_ORIGIN` to the origin users actually open, e.g. `https://app.example.com` behind your TLS ingress, or `http://localhost:8080` for local Compose.
5. Add SMTP, Supabase, Stripe test-mode, and Groq settings as required. These are backend environment values and are never passed to Vite or copied into the frontend image.
6. Optionally override any `RATE_LIMIT_*` value in `.env`. Compose passes this file to the backend through `env_file`; no Redis container or Redis secret is required for the current single-instance deployment.

The Atlas database user needs only the database roles required by the application on the existing database. Atlas Network Access must allow the deployment environment's outbound IP/CIDR or a private network connection. Prefer a stable egress IP and least-privilege network rules; do not use `0.0.0.0/0` as the default. `mongodb+srv` requires DNS resolution for Atlas SRV/TXT records and outbound TLS connectivity to the cluster hosts.

No Atlas users, network rules, databases, collections, or records are created or changed by these Docker files.

## Build and start

```powershell
docker compose config
docker compose build
docker compose up -d
docker compose ps
```

Open `http://localhost:8080` (or `http://localhost:<FRONTEND_PORT>` if changed). The browser sends `/api/...` requests to Nginx, which proxies them to the backend service on the private Compose network. Only the frontend port is published to the host; the backend port is internal.

The backend health check requests the public property endpoint, so it checks both HTTP readiness and the backend's ability to serve a MongoDB-backed request. Compose waits for backend health before starting the frontend. A failed Atlas connection will leave the backend unhealthy; the health check does not reveal the URI.

## Operate

```powershell
# Follow both services
docker compose logs -f

# Follow one service
docker compose logs -f backend
docker compose logs -f frontend

# Restart
docker compose restart

# Rebuild after code or Dockerfile changes
docker compose build --no-cache
docker compose up -d --force-recreate

# Stop containers and network (keeps images and .env)
docker compose down
```

Compose does not define a database container or named data volume.

## Configuration and secrets

- `smartboarding/.env.example` documents the variables consumed by `application.properties`, `PaymentService`, and other backend components.
- `smartboarding/.env` is the backend `env_file` used by Docker Compose and is ignored by Git. Confirm `git check-ignore smartboarding/.env` before placing secrets there.
- Do not pass Atlas, JWT, SMTP, Stripe, Supabase, or Groq credentials as command-line arguments; command history and process listings can expose them.
- Use a deployment platform's secret manager instead of a checked-in environment file for hosted deployments.
- The frontend image only receives `VITE_API_BASE_URL=/api`, a public relative URL. Do not define private `VITE_*` secrets.
- Use Stripe test-mode credentials for development/testing. Configure production credentials separately in the deployment secret manager.

## API rate limiting

The backend uses an in-memory Bucket4j implementation. The root `.env` and `smartboarding/.env.example` include configurable values for login, registration, OTP, password recovery, search, booking, AI, and general API traffic.

Set `RATE_LIMIT_TRUSTED_PROXIES` to explicit proxy IP/CIDR values only when the backend receives public traffic through a trusted reverse proxy. Example:

```text
RATE_LIMIT_TRUSTED_PROXIES=172.16.0.0/12,10.0.0.0/8
```

Do not configure a proxy as trusted unless it controls `X-Forwarded-For`; otherwise, client-supplied forwarding headers are ignored.

An in-memory limiter protects one backend process, but counters reset on restart and are not shared across multiple backend containers or instances. Redis-backed Bucket4j storage can be added later by supplying a shared Redis connection and Redis bucket provider, while preserving the existing filter and policy interface. This migration is not required for the current Compose topology and does not require MongoDB or application schema changes.

## Integrations

- **MongoDB Atlas:** `MONGODB_URI`; TLS/SRV DNS required for `mongodb+srv`.
- **Supabase Storage:** `SUPABASE_URL`, server-only `SUPABASE_SERVICE_ROLE_KEY`, and bucket names.
- **Stripe:** `STRIPE_SECRET_KEY`, `STRIPE_WEBHOOK_SECRET`, and redirect URLs. Use test-mode keys for local/test deployment and configure the Stripe webhook endpoint through your deployment.
- **Groq:** `GROQ_API_KEY`, `GROQ_API_URL`, and `GROQ_MODEL`.
- **SMTP:** `MAIL_*`; outbound provider connectivity is required from the backend host.
- **OpenStreetMap:** map tiles are loaded by the browser from the existing frontend integration; no private key is embedded in the container.

## Troubleshooting

### Backend remains unhealthy

- Check `docker compose logs backend` for startup exceptions. Never paste logs containing environment dumps into public tickets.
- Confirm Atlas DNS resolution and TLS egress from the Docker host.
- Confirm the Atlas Network Access rule includes the host/platform's outbound address.
- Verify the URI is valid, credentials are URL-encoded, and the database user has access to the configured existing database.
- Do not switch to a MongoDB container or point the app at a different database as a troubleshooting shortcut.

### Frontend loads but API calls fail

- Confirm `docker compose ps` reports both services healthy.
- Open browser developer tools and verify requests use the same origin under `/api/`.
- Check `FRONTEND_ORIGIN` matches the browser-visible scheme/host/port; restart the backend after changes.
- Confirm the backend is listening on `0.0.0.0:8081` inside Compose and that the frontend proxy targets the `backend` service.

### OTP, images, payments, or AI do not work

- Verify the corresponding SMTP, Supabase, Stripe test-mode, or Groq settings in the backend environment.
- Confirm external service egress from the backend deployment.
- Supabase verification evidence should use the configured private bucket; public listing images require the app's expected storage policy.
- Configure webhooks at the reachable deployment URL; localhost is not externally reachable without a development tunnel.

## Verification limits

Docker image and container checks require a running Docker daemon and a reachable, correctly configured Atlas cluster. A successful image build alone does not demonstrate database connectivity, authentication success, or live external integration health.
