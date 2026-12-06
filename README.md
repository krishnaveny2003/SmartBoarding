# Smart Student Boarding & Rental Management System

The project contains a React frontend in `frontend/` and a Spring Boot backend in `smartboarding/`.

## Backend

- Java 17 and Spring Boot 4.1.4-SNAPSHOT
- MongoDB with Spring Data MongoDB
- Spring Security, JWT authentication, and BCrypt password hashing
- OTP email delivery through configurable SMTP
- Default API base path: `/api`

### Local configuration

The backend imports an optional `.env` file from either the backend directory or the workspace root. The local file is ignored by Git; do not commit credentials. Required settings are:

```powershell
Copy-Item .env.example .env
```

Set `MONGODB_URI` and replace `JWT_SECRET` with a Base64-encoded secret of at least 32 bytes. OTP delivery uses an external SMTP provider (the sample uses Brevo SMTP at `smtp-relay.brevo.com:587` with required STARTTLS). Create and verify a sender with the provider, then set `MAIL_USERNAME` to its SMTP login, `MAIL_PASSWORD` to its SMTP key, and `MAIL_FROM` to the verified sender address. Keep these values only in the backend environment; never put them in the frontend or commit them. SMTP connection and read/write timeouts are configurable with `MAIL_CONNECTION_TIMEOUT_MS`, `MAIL_TIMEOUT_MS`, and `MAIL_WRITE_TIMEOUT_MS`.

The SMTP connection is made by the backend host, not by the student's browser. If the backend itself runs on a network that blocks outbound SMTP, run it on a publicly reachable host whose egress permits the provider's submission endpoint (or use the provider's HTTPS API). The student's Wi-Fi/mobile network does not need to reach SMTP directly. Delivery still depends on valid provider credentials, sender verification, provider policies, and the recipient's mail service.

Admin provisioning is disabled unless `ADMIN_PROVISIONING_KEY` is configured.

Generate a JWT secret in PowerShell with:

```powershell
[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
```

### Run and test

From `smartboarding/` in PowerShell:

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

The backend listens on port `8081` by default; override it with `SERVER_PORT`. The frontend API client defaults to `http://localhost:8088/api`, so set `VITE_API_BASE_URL` in the frontend environment to match the backend port when using the default backend configuration.

### Database migrations

Scripts in `smartboarding/database/` update existing MongoDB validators and indexes. Back up the database and review the scripts before running them against your database; they are not executed automatically.
