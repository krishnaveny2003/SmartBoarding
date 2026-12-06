# Selenium E2E Testing Guide

## Inspection report

The application has a React/Vite frontend and a Java 17/Spring Boot backend. The backend serves the API on port `8081` under `/api`; Vite defaults to `http://localhost:5173` and may select another port if that one is busy. `frontend/src/services/api.js` can override the API base URL with `VITE_API_BASE_URL`.

The existing backend test stack already includes JUnit 5 through `spring-boot-starter-test` and runs on Maven Surefire. Selenium Java `4.33.0` has been added in test scope. Selenium Manager is used by Selenium to resolve ChromeDriver; there is no machine-specific driver path. Existing integration and unit tests remain in place.

The routes inspected include `/login`, `/register/student`, `/register/owner`, student routes under `/student`, owner routes under `/owner`, and admin routes under `/admin`. The browser stores JWT-backed session state in local storage. E2E tests use dedicated accounts and fixture IDs supplied by environment variables.

No `data-testid` selectors were present in the inspected React source. The current Page Objects use existing labels, placeholders, visible text, and route paths. Adding stable `data-testid` attributes to frequently tested controls (favorites, room/bed selection, filters, and upload inputs) is recommended if those controls are later redesigned.

Email OTP requires SMTP and there is no approved test OTP bypass. Stripe, Supabase Storage, and the Groq AI provider require isolated sandbox/test configuration before those external workflows can be exercised. No real email, payment, account, or production-data tests are enabled by default.

## Architecture and folder structure

The framework lives under `smartboarding/src/test/java/com/example/smartboarding/e2e/`:

- `base/`: per-test browser lifecycle and Chrome WebDriver factory.
- `config/`: properties/environment-based configuration and the test-database guard.
- `pages/`: Page Objects for authentication, dashboards, search/details, favorites/comparison, room/bed management, booking, payments, reviews, complaints, notifications, and AI.
- `tests/`: role, student, owner, booking, payment, review, complaint, admin, and AI browser tests.
- `utils/`: explicit waits, screenshot capture, and environment-only test data.
- `listeners/`: failure screenshot capture and driver cleanup.
- `smartboarding/src/test/resources/selenium.properties`: safe defaults; Selenium E2E is disabled by default.

Each test receives its own Chrome instance. Chrome runs normally by default; `-Dheadless=true` enables headless mode. Explicit waits are used instead of fixed sleeps. Selenium failure screenshots are written to `smartboarding/target/selenium-screenshots/`, and Maven Surefire XML/text reports are written to `smartboarding/target/surefire-reports/`.

## Requirements and installation

- Java 17
- Google Chrome
- Node.js/npm for the frontend
- MongoDB configured for a dedicated non-production test database
- Maven wrapper (included in `smartboarding/`)

No separate ChromeDriver installation is required. Selenium Manager downloads/resolves the compatible driver on first browser startup.

## Start the application safely

1. Configure the backend to use an isolated test MongoDB database and test-only integrations.
2. From the repository root, start the frontend with `cd frontend; npm install; npm run dev`.
3. From another terminal, start the backend with `cd smartboarding; .\mvnw.cmd spring-boot:run`.
4. Confirm the printed frontend URL and backend health before enabling browser tests.

The E2E guard requires `E2E_DATABASE_NAME` to contain `test`, but this is a safety confirmation only: it does **not** change the database used by the running backend. Verify the backend's effective MongoDB configuration independently before running E2E tests. Existing backend integration tests use `smartboarding_test`; do not point E2E tests at production or a shared database.

## Configuration and test accounts

Set configuration in the shell or CI secret store. Do not commit credentials or put them in Maven command-line arguments.

| Variable | Purpose |
| --- | --- |
| `FRONTEND_URL` | Frontend origin; defaults to `http://localhost:5173`. |
| `BROWSER` | Browser name; currently Chrome. |
| `HEADLESS` | Set to `true` for headless Chrome. |
| `EXPLICIT_WAIT_SECONDS` | Explicit wait timeout; defaults to 10 seconds. |
| `SELENIUM_E2E_ENABLED` | Set to `true` to enable browser tests. |
| `E2E_DATABASE_NAME` | Name of the dedicated backend test database; must contain `test`. |
| `E2E_STUDENT_EMAIL`, `E2E_STUDENT_PASSWORD` | Dedicated student account credentials. |
| `E2E_OWNER_EMAIL`, `E2E_OWNER_PASSWORD` | Dedicated owner account credentials. |
| `E2E_ADMIN_EMAIL`, `E2E_ADMIN_PASSWORD` | Authorized, pre-provisioned test admin credentials. |
| `E2E_PROPERTY_ID`, `E2E_PROPERTY_NAME`, `E2E_PROPERTY_KEYWORD` | Dedicated active, verified property fixture. |
| `E2E_ROOM_NUMBER`, `E2E_BED_NUMBER` | A room and currently available bed in that fixture. |

Use synthetic accounts and a dedicated test property. Provision the admin account through an authorized setup process; do not promote a normal account through public registration. Reset fixtures safely between runs without deleting existing user data. The favorite test writes a real favorite and may trigger the application's owner-side side effect.

On PowerShell, set the variables for the current process before invoking Maven, for example:

```powershell
$env:SELENIUM_E2E_ENABLED = "true"
$env:E2E_DATABASE_NAME = "smartboarding_e2e_test"
$env:FRONTEND_URL = "http://localhost:5173"
# Set the dedicated E2E_* account and fixture values in your local secure shell.
.\smartboarding\mvnw.cmd -f .\smartboarding\pom.xml -Dselenium.enabled=true test
```

Java system properties override environment variables, which override `selenium.properties`.

## Run tests

From the repository root:

```powershell
# Compile production and test sources
.\smartboarding\mvnw.cmd -f .\smartboarding\pom.xml clean test-compile

# Run the backend suite; Selenium tests remain skipped by default
.\smartboarding\mvnw.cmd -f .\smartboarding\pom.xml test

# Run Selenium E2E tests (requires the isolated environment and all applicable E2E_* values)
.\smartboarding\mvnw.cmd -f .\smartboarding\pom.xml -Dselenium.enabled=true test

# Run headless Selenium tests
.\smartboarding\mvnw.cmd -f .\smartboarding\pom.xml -Dselenium.enabled=true -Dheadless=true test

# Authentication and registration route tests
.\smartboarding\mvnw.cmd -f .\smartboarding\pom.xml -Dselenium.enabled=true -Dtest="*RoleLoginE2ETest,*StudentRegistrationPageE2ETest" test

# Booking page and safe bed-selection tests
.\smartboarding\mvnw.cmd -f .\smartboarding\pom.xml -Dselenium.enabled=true -Dtest="*BedSelectionE2ETest,*BookingPageE2ETest" test
```

Do not pass real passwords, OTPs, JWTs, payment secrets, or other credentials as Maven command-line properties; command lines may be retained in shell history and build logs.

## Reports and troubleshooting

- Surefire XML/text reports: `smartboarding/target/surefire-reports/`
- Failure screenshots: `smartboarding/target/selenium-screenshots/`
- Chrome startup failures: confirm Google Chrome is installed and the machine can reach Selenium Manager's driver metadata/download service.
- Browser cannot reach the app: verify the actual Vite port and set `FRONTEND_URL`.
- API/CORS failures: confirm the frontend API base URL and that the backend is running with the E2E database/configuration.
- E2E tests fail before browser startup: confirm `E2E_DATABASE_NAME` includes `test`; each test also requires its listed account/fixture environment variables.
- Missing elements: re-check the frontend route and visible labels. Prefer adding stable `data-testid` attributes to the application controls over brittle CSS-position selectors.
- A Stripe, SMTP, Supabase, or AI provider error means the isolated provider setup is missing; do not substitute production credentials.

## Current automated coverage and limits

There are 17 Selenium test methods covering login for each role, student registration route loading, student dashboard/search/property details, favorite creation and listing, owner dashboard/room management navigation, selecting an available bed without creating a booking, booking/payment page navigation, review/complaint tabs, admin dashboard access, and empty AI prompt validation.

These are initial browser smoke/workflow checks, not complete coverage of the application. In particular, registration submission and OTP, full booking and cancellation, bed state after booking, Stripe outcomes, room-photo upload/isolation, property verification/user administration, review/complaint submission, owner favorite notification, and AI factual responses still need dedicated safe test fixtures and/or provider mocks. See `docs/SELENIUM_TEST_CASES.md` for the case-level results and manual/blocked work.

## Execution results recorded for this change

- `.\smartboarding\mvnw.cmd -f .\smartboarding\pom.xml clean test-compile`: passed (234 production and 78 test source files compiled with Java 17).
- `.\smartboarding\mvnw.cmd -f .\smartboarding\pom.xml test`: passed, 198 tests total, 0 failures, 0 errors; 181 passed and 17 Selenium tests skipped because E2E is opt-in.
- No Selenium browser test has been claimed as passed. Browser E2E execution remains blocked until the dedicated frontend/backend test environment, test accounts, and fixtures are configured.
