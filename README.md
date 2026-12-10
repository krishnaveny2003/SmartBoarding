# SmartBoarding

SmartBoarding is a full-stack boarding accommodation platform for Sri Lankan university students, property owners, and administrators. The application combines property discovery, room and bed availability, verified ownership, booking and payment workflows, reviews, complaints, notifications, and a Groq-powered AI assistant.

## Stack

### Frontend

- React 19
- Vite 8
- React Router 7
- Axios
- Tailwind CSS 4
- Lucide React
- Recharts
- Leaflet/OpenStreetMap

### Backend

- Java 17
- Spring Boot 4.1.4-SNAPSHOT
- Spring Security with JWT
- Spring Data MongoDB
- Jakarta Bean Validation
- Spring Mail/SMTP
- Stripe
- Supabase Storage
- Groq OpenAI-compatible API

### Data and services

- MongoDB
- SMTP for OTP and notification email
- Stripe Checkout and webhooks
- Supabase object storage
- OpenStreetMap/Leaflet and University of Kelaniya area references

## Main features

### Student portal

- Student registration with OTP email verification
- Student profile and password recovery
- Property search, filters, favorites, and property comparison
- Property details, room inventory, bed selection, and booking requests
- Holding-fee and final-payment workflows
- Booking history and cancellation
- Verified-property reviews and ratings
- Complaint submission, evidence uploads, feedback, and status tracking
- Notifications
- Groq-powered boarding assistant

### Owner portal

- Owner registration and OTP verification
- Owner profile and registration-property details
- Verification document submission and correction workflow
- Property, room, bed, facility, and image management
- Property activation/deactivation
- Booking acceptance, rejection, confirmation, check-in, and completion
- Owner payments and complaint responses
- Notifications

### Administrator portal

- Platform metrics and activity dashboards
- Student and owner moderation
- Owner verification review
- Property moderation and listing status control
- Booking and payment monitoring
- Complaint review, approval, rejection, and reopening
- Audit logs
- Admin account provisioning through a protected setup endpoint

## Repository layout

```text
SmartBoarding/
├── frontend/
│   ├── public/
│   └── src/
│       ├── components/       # Shared UI, registration, and layout components
│       ├── context/          # Authentication, app, and toast state
│       ├── layouts/          # Public, student, owner, and admin layouts
│       ├── pages/            # Route-level screens
│       ├── routes/           # React Router configuration
│       ├── services/         # Axios API and domain service modules
│       └── utils/            # Shared frontend validation and address helpers
├── smartboarding/
│   ├── database/             # Manual MongoDB index/validator migration scripts
│   ├── scripts/e2e/          # Isolated Selenium environment helpers
│   ├── src/main/java/        # Spring application, controllers, services, DTOs
│   ├── src/main/resources/   # Application and E2E properties
│   └── src/test/java/        # Unit, integration, and Selenium E2E tests
├── docs/                     # Selenium and testing documentation
└── README.md
```

## Requirements

- Node.js and npm
- Java 17
- Maven Wrapper (included)
- MongoDB
- Google Chrome for Selenium tests
- Optional SMTP, Supabase, Stripe, and Groq configuration

## Local setup

For Docker Compose deployment with MongoDB Atlas, see [`DOCKER.md`](DOCKER.md). The Compose stack contains only the frontend and backend; Atlas remains external.

### 1. Configure the frontend

```powershell
cd frontend
Copy-Item .env.example .env
npm ci
```

The default frontend API URL is defined in `frontend/.env.example`:

```text
VITE_API_BASE_URL=http://localhost:8081/api
```

### 2. Configure the backend

Create `smartboarding/.env` from the provided example:

```powershell
cd ..\smartboarding
Copy-Item .env.example .env
```

Set at minimum:

- `MONGODB_URI`
- `JWT_SECRET`
- `FRONTEND_ORIGIN`

Generate a 32-byte Base64 JWT secret in PowerShell:

```powershell
[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
```

The backend also supports optional SMTP, Supabase, Stripe, and Groq settings. Never commit real credentials.

### 3. Start MongoDB

Use a local MongoDB instance or a dedicated development database. The `.env.example` value points to `mongodb://127.0.0.1:27017/boarding_house_db`.

### 4. Start the backend

From the repository root:

```powershell
cd smartboarding
.\mvnw.cmd spring-boot:run
```

The development backend defaults to:

- Host: `http://localhost:8081`
- API context: `/api`
- Example base URL: `http://localhost:8081/api`

Keep the development backend on port `8081` unless intentionally changing local configuration.

### 5. Start the frontend

Open a separate terminal:

```powershell
cd frontend
npm run dev
```

Vite normally uses `http://localhost:5173` and will report its actual port if that port is occupied.

## Frontend scripts

```powershell
cd frontend
npm run dev
npm run build
npm run lint
npm run dev:e2e
npm run preview
```

The frontend API client is centralized in `frontend/src/services/api.js`. It attaches JWT bearer tokens, refreshes expired sessions, unwraps successful `ApiResponse` bodies, and preserves backend validation errors for field-level display.

### API rate limiting

The backend enforces Bucket4j token-bucket limits before controller execution. Public auth and search policies use trusted client IP addresses; booking creation and AI chat use the authenticated MongoDB user ID.

| Variable prefix | Default |
| --- | --- |
| `RATE_LIMIT_LOGIN_*` | 5 requests/minute/IP |
| `RATE_LIMIT_REGISTER_*` | 3 requests/minute/IP |
| `RATE_LIMIT_OTP_RESEND_*` | 3 requests/5 minutes/IP |
| `RATE_LIMIT_OTP_VERIFY_*` | 5 requests/5 minutes/IP |
| `RATE_LIMIT_PASSWORD_RECOVERY_*` | 3 requests/5 minutes/IP |
| `RATE_LIMIT_SEARCH_*` | 60 requests/minute/IP |
| `RATE_LIMIT_BOOKING_*` | 10 requests/minute/user |
| `RATE_LIMIT_AI_*` | 10 requests/minute/user |
| `RATE_LIMIT_GENERAL_*` | 120 requests/minute/IP |

Set these variables in `smartboarding/.env`, the backend `env_file` used by Compose. `RATE_LIMIT_TRUSTED_PROXIES` accepts explicit proxy IP/CIDR values. An empty value trusts no forwarding header, and CORS `OPTIONS` requests are excluded.

The limiter is instance-local. Docker Compose currently runs one backend instance, so counters work as a single-process deployment. Restarting it clears counters. For horizontal scaling, replace the in-memory provider with shared Redis Bucket4j storage while preserving the filter and policy interface.

## Backend configuration

Important variables from `smartboarding/.env.example`:

| Variable | Purpose |
| --- | --- |
| `SERVER_PORT` | Backend port; default `8081` |
| `MONGODB_URI` | MongoDB connection URI |
| `JWT_SECRET` | Base64-encoded 32-byte JWT signing secret |
| `JWT_ACCESS_TOKEN_EXPIRATION_MS` | Access-token lifetime |
| `JWT_REFRESH_TOKEN_EXPIRATION_MS` | Refresh-token lifetime |
| `FRONTEND_ORIGIN` | Comma-separated CORS origins |
| `MAIL_*` | SMTP host, credentials, sender, and timeout settings |
| `OTP_EXPIRATION_MINUTES` | OTP lifetime |
| `OTP_RESEND_INTERVAL_SECONDS` | OTP resend cooldown |
| `OTP_MAX_RESENDS` | Maximum resend count |
| `OTP_MAX_ATTEMPTS` | Maximum OTP verification attempts |
| `ADMIN_PROVISIONING_KEY` | Protected admin-provisioning key |
| `SUPABASE_URL` | Supabase project URL |
| `SUPABASE_SERVICE_ROLE_KEY` | Server-only Supabase service key |
| `SUPABASE_STORAGE_BUCKET` | Public property/room image bucket |
| `SUPABASE_VERIFICATION_BUCKET` | Private verification evidence bucket |
| `STRIPE_SECRET_KEY` | Stripe server secret key |
| `STRIPE_WEBHOOK_SECRET` | Stripe webhook signing secret |
| `STRIPE_*_URL` | Stripe success and cancellation redirects |
| `GROQ_API_KEY` | Groq API key |
| `GROQ_API_URL` | Groq/OpenAI-compatible endpoint |
| `GROQ_MODEL` | Groq model name |

For production deployments, use environment variables or a secrets manager instead of `.env` files.

## API

The backend serves controllers below the `/api` servlet context:

| Area | Base path |
| --- | --- |
| Authentication | `/api/auth` |
| Users/profile | `/api/users/me`, `/api/student`, `/api/owner` |
| Properties/images/facilities | `/api/properties`, `/api/facilities` |
| Rooms/images | `/api/rooms`, `/api/properties/{propertyId}/rooms` |
| Bookings | `/api/bookings`, `/api/owner/bookings` |
| Payments | `/api/payments` |
| Reviews | `/api/reviews` |
| Favorites/comparison | `/api/favorites`, `/api/comparison` |
| Complaints | `/api/complaints` |
| Verification | `/api/verification` |
| Notifications | `/api/notifications` |
| AI assistant | `/api/ai` |
| Administration | `/api/admin` |

Spring Security protects role-specific endpoints for students, owners, and administrators. Public endpoints include property discovery, public property information, authentication endpoints, and the Stripe webhook.

## Validation and API errors

Requests are validated with Jakarta Bean Validation and service-level business checks. Multipart image and document uploads are also checked against configured size limits and actual detected image content.

Bean-validation failures use this response shape:

```json
{
  "success": false,
  "message": "Request validation failed",
  "data": {
    "email": "must be a well-formed email address"
  },
  "timestamp": "2026-01-01T00:00:00Z"
}
```

The frontend extracts `data` field errors and maps them to their corresponding fields while retaining a general error fallback.

## MongoDB scripts

The repository includes manual schema migration scripts:

- `smartboarding/database/update-user-auth-schema.js`
- `smartboarding/database/update-owner-verification-schema.js`
- `smartboarding/database/update-owner-registration-property-schema.js`

Back up MongoDB and review each script before execution. These scripts are not run automatically.

## Testing

### Frontend

```powershell
cd frontend
npm run build
npm run lint
```

Shared frontend validation tests are in `frontend/src/utils/validation.test.js`.

### Backend unit and integration tests

From the repository root:

```powershell
.\smartboarding\mvnw.cmd -f .\smartboarding\pom.xml '-Dselenium.enabled=false' test
```

This is the normal non-browser backend suite.

Test areas include authentication, OTP, JWT/security, user profiles, property search and moderation, rooms and bed reservations, bookings, Stripe payment services, reviews, complaints, notifications, AI, Supabase Storage, verification uploads, and MongoDB integrations.

Surefire reports are written to:

```text
smartboarding/target/surefire-reports/
```

### Selenium E2E tests

E2E tests require an isolated MongoDB database and test-only local fixtures. Do not point them at production or a shared database.

The isolated E2E backend runs on port `8082`, while the E2E frontend runs on port `5175`. These ports are intentionally separate from the development backend on `8081` and the normal frontend server.

Use the existing guides before running browser tests:

- `docs/SELENIUM_TESTING_GUIDE.md`
- `Selenium.md`
- `smartboarding/scripts/e2e/load-e2e-environment.ps1`

Compile test sources:

```powershell
.\smartboarding\mvnw.cmd -f .\smartboarding\pom.xml clean test-compile
```

Run Selenium only after the isolated environment is configured:

```powershell
.\smartboarding\mvnw.cmd -f .\smartboarding\pom.xml '-Dselenium.enabled=true' '-Dtest=*E2ETest' test
```

Selenium screenshots are written to:

```text
smartboarding/target/selenium-screenshots/
```

Never put real passwords, OTPs, JWT secrets, Stripe secrets, Supabase keys, or Groq keys in README examples or Maven command-line arguments.

## Docker

The root `docker-compose.yml` runs the Nginx-served frontend and Spring Boot backend. It does not start MongoDB; configure `MONGODB_URI` to connect directly to the existing Atlas database.

```powershell
Copy-Item .env.example .env
# Set the Atlas URI, JWT secret, and required service credentials in .env.
docker compose build
docker compose up -d
docker compose ps
```

Open `http://localhost:8080` by default. See [`DOCKER.md`](DOCKER.md) for Atlas network access, environment variables, health checks, troubleshooting, and deployment guidance.

## Security notes

- JWT secrets, refresh tokens, and password values must remain server-side or environment-managed
- Admin provisioning requires `ADMIN_PROVISIONING_KEY`
- Supabase service-role keys are server-only secrets
- Stripe webhook requests use the configured signing secret
- Booking prices and payment amounts are derived from server-side MongoDB records
- Property and bed prices must not be trusted from browser requests
- Ownership and role checks are enforced in controllers and services
- Verification, property, complaint, and payment records are isolated by owner/student/admin authorization
- Frontend validation is for usability; backend validation is the security boundary

## Swagger/OpenAPI

When the backend is running, the SpringDoc/OpenAPI UI is typically available at:

```text
http://localhost:8081/api/swagger-ui.html
```

The API document is also exposed through SpringDoc; exact availability can depend on the active Spring profile and configuration.

## Troubleshooting

### Frontend cannot reach the backend

- Confirm the backend is running on port `8081`
- Confirm `frontend/.env` contains the intended `VITE_API_BASE_URL`
- Restart Vite after changing `.env`
- Check `FRONTEND_ORIGIN`/CORS configuration

### MongoDB connection fails

- Confirm MongoDB is running
- Verify `MONGODB_URI`
- Use an isolated database for tests

### OTP email is not delivered

- Verify SMTP host, port, credentials, sender address, STARTTLS settings, and provider sender verification
- OTP delivery depends on provider and network egress from the backend host

### Stripe, Supabase, or Groq features are unavailable

- Configure isolated test credentials only
- Restart the backend after changing environment values
- Do not substitute production credentials for local/E2E testing
