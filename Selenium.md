# SmartBoarding Selenium E2E

## Overview

Selenium 4.33, JUnit 5, Maven Surefire, Chrome, and Page Objects test the React UI and Spring Boot API. Latest consolidated result: **98 tests / 22 classes; 96 passed, 2 failed**. Both failures concern booking notifications missing from the student's list.

## 1. Architecture & Design Pattern

The suite uses the **Page Object Model**: test classes describe user workflows, while Page Objects encapsulate page locators and actions.

```text
e2e/
├── base/       BaseTest, DriverFactory
├── config/     TestConfig
├── listeners/  TestExecutionListener
├── pages/      Page Objects
├── tests/      Feature-grouped JUnit 5 tests
└── utils/      WaitUtils, TestDataFactory, ScreenshotUtils
```

`BaseTest` checks the Selenium flag and isolated database, then opens the frontend. `DriverFactory` creates thread-local Chrome drivers; `TestExecutionListener` captures failure screenshots and closes drivers. `WaitUtils` provides explicit waits, and `TestDataFactory` reads prepared E2E data and credentials.

## Prerequisites and Ports

Java 17 is declared; prepared tests use JDK 27. Use `smartboarding\mvnw.cmd` (Maven 3.10.1), Node/npm, Chrome, and MongoDB. E2E database: `smartboarding_selenium_test`; MongoDB `27017`; backend `8082`; frontend `5175`; local mocks `8090`/`8091`; SMTP `1025`. Development backend is `8081` (frontend `5173`): **never disturb it**.

## E2E Environment Setup

From the project root, start the E2E stack and load the synthetic test credentials into the same PowerShell session that will run Maven. The script starts or verifies the loopback provider mocks, SMTP sink, isolated backend, and Vite frontend in dependency order. It refuses to replace occupied ports and writes process output to `smartboarding\target\e2e-logs\`.

```powershell
Set-Location .\smartboarding
. .\scripts\e2e\start-e2e-environment.ps1 -Headless
```

The script returns only after port 8090 and 8091 mock health checks, local SMTP port 1025, backend `GET /api/facilities`, and frontend HTTP readiness succeed. MongoDB must already be listening on loopback port 27017. It never uses or changes development ports 5173/8081. To run Chrome visibly, omit `-Headless`.

Before testing, verify MongoDB from a terminal in `smartboarding\`:

```powershell
mongosh.exe 'mongodb://127.0.0.1:27017/smartboarding_selenium_test' --quiet --eval 'db.getName()'
```

It must print `smartboarding_selenium_test`. Preserve prepared E2E fixtures; the backend guard enforces database isolation.

## Test Credentials

Dot-source `. .\scripts\e2e\load-e2e-environment.ps1` to load synthetic DPAPI-protected accounts into the current PowerShell process. `TestDataFactory` reads these environment variables; never print passwords or pass them as Maven properties.

| Account | Variables |
|---|---|
| Student | `E2E_STUDENT_EMAIL`, `E2E_STUDENT_PASSWORD` |
| Owner | `E2E_OWNER_EMAIL`, `E2E_OWNER_PASSWORD` |
| Admin | `E2E_ADMIN_EMAIL`, `E2E_ADMIN_PASSWORD` |

## Running Selenium Tests

Run from `smartboarding\`; use the prepared JDK 27. The complete-suite selector includes all 22 current Selenium classes.

### **Run the Complete Selenium Test Suite**

Set JDK 27 and load credentials in the Maven terminal:

```powershell
$jdk = Get-ChildItem "$env:USERPROFILE\.jdks" -Directory | Where-Object Name -Like 'openjdk-27*' | Select-Object -First 1
if (-not $jdk) { throw 'OpenJDK 27 not found.' }
$env:JAVA_HOME = $jdk.FullName
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"
```

Headless Chrome:

```powershell
.\mvnw.cmd '-Dselenium.enabled=true' '-Dtest=*E2ETest' test
```

The startup script waits for the frontend before handing off; `BaseTest` also checks the configured frontend URL before creating Chrome and fails with a bounded readiness timeout if it goes away.

Run role subsets or one test after loading credentials:

```powershell
.\mvnw.cmd '-Dselenium.enabled=true' '-Dtest=StudentDashboardE2ETest,PropertySearchE2ETest,PropertyDetailsE2ETest,FavoriteE2ETest,StudentRegistrationPageE2ETest' test
.\mvnw.cmd '-Dselenium.enabled=true' '-Dtest=OwnerDashboardE2ETest,RoomManagementE2ETest' test
.\mvnw.cmd '-Dselenium.enabled=true' '-Dtest=AdminDashboardE2ETest,AdminModerationE2ETest,AdminPropertyApprovalE2ETest' test
.\mvnw.cmd '-Dselenium.enabled=true' '-Dtest=RoleLoginE2ETest' test
```

Backend tests are separate: `.\mvnw.cmd '-Dselenium.enabled=false' test`. There is no E2E Maven profile.

## Test Coverage

| Area | Coverage and outstanding gaps |
|---|---|
| Auth/student | `RoleLoginE2ETest`, `StudentRegistrationPageE2ETest`, `StudentDashboardE2ETest`, `PropertySearchE2ETest`, `PropertyDetailsE2ETest`, `FavoriteE2ETest`; full registration/OTP not verified. |
| Owner/admin | `OwnerDashboardE2ETest`, `RoomManagementE2ETest`, `AdminDashboardE2ETest`, `AdminModerationE2ETest`, `AdminPropertyApprovalE2ETest`; dashboard, rooms/beds, owner verification, moderation. |
| Booking | `BedSelectionE2ETest`, `BookingPageE2ETest`; individual bed availability, history, owner decisions. Focused reruns: 12/12 passed. |
| Payments | `PaymentPageE2ETest`, `RegistrationPaymentE2ETest`: 11/11 against local mock; real Stripe/webhooks not tested. |
| Reviews/complaints | `ReviewPageE2ETest`, `ReviewComplaintE2ETest`, `ComplaintPageE2ETest`; complaint notifications are not implemented. |
| Notifications | `NotificationLifecycleE2ETest`, `ai/NotificationsE2ETest`: **5/7 passed**; two booking-decision notifications are missing from the student list (unresolved). |
| AI | `AiAssistantE2ETest`, `AiAssistantLifecycleE2ETest`: 15/15 against local mock; real Groq not tested. |

Focused reruns: `BookingPageE2ETest` 11/11 and `FavoriteE2ETest` 1/1. OTP email delivery was not verified; Mailpit was unavailable. The Selenium suite is **not fully passed**.

## Reports and Troubleshooting

- Surefire: `smartboarding\target\surefire-reports\`; screenshots: `smartboarding\target\selenium-screenshots\`.
- Detailed results: `smartboarding\reports\e2e-test-report.md`.
- For Java/Chrome startup issues, check `.\mvnw.cmd -version` and confirm JDK 27/Chrome.
- For auth or database failures, load credentials in the same PowerShell process and confirm the isolated DB.
- For UI/API failures, confirm frontend `--mode e2e` targets backend `8082`; use existing Page Objects and explicit waits.

Last recorded smoke check: compilation succeeded and `RoleLoginE2ETest#loginRequiresBothFields` passed 1/1. The full suite was not rerun for this documentation edit.
