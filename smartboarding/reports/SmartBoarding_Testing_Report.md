# SmartBoarding Software Testing Report

**Document type:** Software Testing Report  
**Project:** SmartBoarding  
**Report date:** 4 December 2026  
**Test scope:** Backend, frontend E2E, environment configuration, and local integration mocks  
**Status:** Local test suites passed; external-provider behavior remains unverified

## 1. Cover Page

**SmartBoarding Software Testing Report**  
Prepared for project and supervisor review  
Testing evidence reviewed: source code, PowerShell E2E scripts, Maven/Surefire reports, existing E2E documentation, screenshots, and the 4 December 2026 test execution output.

### Evidence Note

This report distinguishes three separate executions:

- The complete Selenium run executed 98 E2E methods and reported **98 passed, 0 failed, 0 errors, 0 skipped**.
- The full Maven run with Selenium disabled reported **304 tests, 205 passed, 0 failed, 0 errors, 99 skipped**. Its current Surefire XML files confirm these totals.
- The three focused environment checks reported **3 passed** using synthetic values. Two of these are the same `TestConfigTest` methods included in the 304-test Maven run; results from overlapping runs are not added as unique tests.

The full E2E execution occurred before the Selenium-disabled Maven run. That later run replaced the current E2E Surefire XML results: the current E2E XML files show the same 98 methods **skipped** because Selenium was disabled. Therefore, the E2E pass result is based on the captured full-run Maven console output, not on the current E2E XML files. The existing `reports/e2e-test-report.md` contains earlier module-specific and historical results; those are not substituted for the latest run.

## 2. Table of Contents

1. [Cover Page](#1-cover-page)
2. [Table of Contents](#2-table-of-contents)
3. [Project Introduction](#3-project-introduction)
4. [Project Overview](#4-project-overview)
5. [Testing Objectives](#5-testing-objectives)
6. [Scope of Testing](#6-scope-of-testing)
7. [Testing Environment and Technologies](#7-testing-environment-and-technologies)
8. [Testing Methodology](#8-testing-methodology)
9. [Test Architecture](#9-test-architecture)
10. [Unit Testing](#10-unit-testing)
11. [Integration Testing](#11-integration-testing)
12. [Selenium End-to-End Testing](#12-selenium-end-to-end-testing)
13. [Individual Test Case Results](#13-individual-test-case-results)
14. [Environment Configuration Testing](#14-environment-configuration-testing)
15. [Test Execution Summary](#15-test-execution-summary)
16. [Issues Identified During Testing](#16-issues-identified-during-testing)
17. [Root Cause Analysis](#17-root-cause-analysis)
18. [Fixes and Improvements Implemented](#18-fixes-and-improvements-implemented)
19. [Screenshots and Test Evidence](#19-screenshots-and-test-evidence)
20. [Failed, Skipped and Pending Tests](#20-failed-skipped-and-pending-tests)
21. [External Service Integration Testing Status](#21-external-service-integration-testing-status)
22. [Remaining Testing Activities](#22-remaining-testing-activities)
23. [Overall Testing Assessment](#23-overall-testing-assessment)
24. [Conclusion](#24-conclusion)

## 3. Project Introduction

SmartBoarding is a student accommodation platform with student, property-owner, and administrator workflows. The inspected backend includes authentication and OTP services, property discovery, bookings, payments, notifications, reviews and complaints, AI assistance, owner management, and administrative moderation. The companion frontend is a React application served through Vite.

This report documents the tests present in the project and the results available from the current source and execution evidence. It does not claim that external production services were exercised.

## 4. Project Overview

The backend is a Maven/Spring Boot application. Its Java source is organized by domain packages such as `auth`, `property`, `booking`, `payment`, `notification`, `review`, `complaint`, `ai`, `storage`, `admin`, and `verification`. MongoDB repositories persist the domain records.

The frontend package identifies React 19.2.7 and Vite 8.1.1. Its E2E mode is configured to bind the frontend to loopback port 5175 and to call the isolated backend at `http://127.0.0.1:8082/api`.

The Selenium fixture manifest and DPAPI-protected account files are read by the E2E PowerShell loader. The E2E backend guard requires the dedicated Mongo database `smartboarding_selenium_test`; it also pins Stripe, Supabase-compatible storage, Groq-compatible AI, and SMTP settings to local test services.

## 5. Testing Objectives

- Verify backend service, validation, authorization, persistence, and integration behavior covered by JUnit.
- Verify browser-visible student, owner, and administrator workflows through Selenium.
- Confirm that required test credentials reach Maven and forked Surefire processes without logging secrets.
- Preserve E2E isolation and ensure local mock endpoints are used instead of production providers.
- Record known gaps separately from passing local mock or unit tests.

## 6. Scope of Testing

**Included:** 63 Surefire test classes; backend unit and integration tests; 22 Selenium E2E classes with 98 methods; E2E environment loading; Mongo isolation guards; local Stripe/Groq/storage/SMTP configuration; existing screenshots and test documentation.

**Not established by these results:** real Stripe test-mode API calls, live Stripe webhook delivery, production Supabase storage, live Groq connectivity, real email delivery, or a complete email-based student registration/OTP journey.

## 7. Testing Environment and Technologies

| Component | Observed configuration |
|---|---|
| Operating system | Windows 11 |
| Java | Java 17.0.12 in the Selenium execution environment; POM targets Java 17 |
| Backend framework | Spring Boot 4.1.4-SNAPSHOT, Spring MVC, Spring Security, Spring Data MongoDB |
| Build and test runner | Maven Wrapper; Maven Surefire 3.5.6; JUnit Platform provider |
| Browser automation | Selenium Java 4.33.0; Chrome/ChromeDriver 158 |
| Frontend | React 19.2.7, Vite 8.1.1 |
| E2E database | MongoDB on loopback port 27017; database `smartboarding_selenium_test` |
| Frontend E2E origin | `http://localhost:5175` |
| E2E backend | `127.0.0.1:8082` |
| Supabase/Groq-compatible local mock | Loopback port 8090 |
| Stripe-compatible local mock | Loopback port 8091 |
| SMTP sink | Loopback port 1025 (`aiosmtpd` in the startup script) |

The E2E startup and isolation configuration requires loopback services and the dedicated E2E database. Development backend port 8081 was not modified or used as the E2E backend.

## 8. Testing Methodology

1. Inspected Java test sources, E2E scripts, frontend E2E settings, test properties, Surefire XML/text reports, screenshots, and existing testing documentation.
2. Ran focused configuration tests with synthetic account values to avoid using or printing actual credentials.
3. Sourced the secure E2E environment in the same PowerShell process used to invoke Maven.
4. Started E2E services through the existing guarded startup script; did not bypass the Mongo, port, or mock-provider safeguards.
5. Ran the requested individual Notifications E2E case, then the complete E2E suite.
6. Ran the full Maven suite with Selenium disabled and the E2E environment sourced.
7. Reported skipped tests as skipped, not passed. Separate and overlapping test executions are kept distinct.

## 9. Test Architecture

```text
DPAPI-protected E2E files
        |
        v
Dot-sourced PowerShell environment loader
        |
        v
Maven Wrapper -> Surefire fork -> JUnit 5
        |
        +-> Spring Boot backend (127.0.0.1:8082)
        |       |
        |       +-> MongoDB: smartboarding_selenium_test
        |       +-> local storage/Groq mock: 127.0.0.1:8090
        |       +-> local Stripe mock: 127.0.0.1:8091
        |       +-> local SMTP sink: 127.0.0.1:1025
        |
        +-> Selenium WebDriver -> Chrome -> React/Vite frontend (:5175)
```

`BaseTest` opt-in checks Selenium, validates the E2E database, checks frontend readiness, and creates the WebDriver. Page Objects encapsulate browser actions. `TestExecutionListener` captures screenshots only when a test fails. The backend's `E2eMongoIsolationConfiguration` verifies the effective Mongo database and rejects provider settings that do not match the loopback test configuration.

The POM does not define a custom Surefire environment allowlist. The synthetic Surefire test demonstrated that environment variables set in the parent PowerShell process were available in the test JVM.

## 10. Unit Testing

The JUnit suite covers service and domain logic across authentication/OTP, bookings, payments, properties, rooms and bed reservations, owners, facilities, security, reviews, complaints, verification, storage, AI parsing, and administrative services. Tests use JUnit 5 and Mockito where appropriate; Spring test dependencies are also present.

The `OtpServiceTests` source covers OTP hashing before persistence, valid/invalid/expired codes, resend replacement and cooldown, attempt limits, and cleanup when email sending fails. These are service-level tests; they do not prove that an SMTP server or mailbox received a real message.

The full Selenium-disabled Maven execution passed 205 tests. Counts are reported in [Test Execution Summary](#15-test-execution-summary); this report does not allocate unverified per-module totals.

## 11. Integration Testing

The repository includes Spring/Mongo-oriented integration classes, including `ComplaintIntegrationTests`, `MemberFourIntegrationTests`, `OwnerManagementIntegrationTests`, `PropertySearchIntegrationTests`, `ReviewIntegrationTests`, `SmartboardingApplicationTests`, `StudentDashboardIntegrationTests`, `StudentProfileIntegrationTests`, and `BedReservationIntegrationTests`. The current full Maven execution completed with zero failures and errors.

`E2eMongoIsolationConfigurationTests` verifies E2E database/provider safeguards. Historical testing notes in `reports/e2e-test-report.md` describe earlier risks from integration tests configured for `smartboarding_test`; those records are historical. The current E2E startup guard and active E2E test configuration target `smartboarding_selenium_test`.

The report does not treat unit tests or local-mock interactions as proof of production integrations.

## 12. Selenium End-to-End Testing

The suite contains 22 E2E test classes and 98 test methods across authentication, student discovery, booking, owner actions, moderation, complaints/reviews, notifications, payments, and AI. The command used for the complete run was:

```powershell
.\mvnw.cmd '-Dselenium.enabled=true' '-Dheadless=false' '-Dtest=*E2ETest' test
```

The captured execution result was **98 tests run, 98 passed, 0 failed, 0 errors, 0 skipped**. The requested Notifications case passed individually and is also part of the full 98-test run; it must not be counted twice as a unique test case.

Per-class results from the complete E2E execution:

| E2E test class | Run | Passed | Failed | Errors | Skipped |
|---|---:|---:|---:|---:|---:|
| `AdminDashboardE2ETest` | 1 | 1 | 0 | 0 | 0 |
| `AdminModerationE2ETest` | 12 | 12 | 0 | 0 | 0 |
| `AdminPropertyApprovalE2ETest` | 9 | 9 | 0 | 0 | 0 |
| `AiAssistantE2ETest` | 2 | 2 | 0 | 0 | 0 |
| `AiAssistantLifecycleE2ETest` | 13 | 13 | 0 | 0 | 0 |
| `NotificationsE2ETest` | 1 | 1 | 0 | 0 | 0 |
| `RoleLoginE2ETest` | 10 | 10 | 0 | 0 | 0 |
| `StudentRegistrationPageE2ETest` | 1 | 1 | 0 | 0 | 0 |
| `BedSelectionE2ETest` | 1 | 1 | 0 | 0 | 0 |
| `BookingPageE2ETest` | 11 | 11 | 0 | 0 | 0 |
| `ComplaintPageE2ETest` | 1 | 1 | 0 | 0 | 0 |
| `NotificationLifecycleE2ETest` | 6 | 6 | 0 | 0 | 0 |
| `OwnerDashboardE2ETest` | 1 | 1 | 0 | 0 | 0 |
| `RoomManagementE2ETest` | 1 | 1 | 0 | 0 | 0 |
| `PaymentPageE2ETest` | 1 | 1 | 0 | 0 | 0 |
| `RegistrationPaymentE2ETest` | 10 | 10 | 0 | 0 | 0 |
| `ReviewComplaintE2ETest` | 10 | 10 | 0 | 0 | 0 |
| `ReviewPageE2ETest` | 1 | 1 | 0 | 0 | 0 |
| `FavoriteE2ETest` | 1 | 1 | 0 | 0 | 0 |
| `PropertyDetailsE2ETest` | 1 | 1 | 0 | 0 | 0 |
| `PropertySearchE2ETest` | 3 | 3 | 0 | 0 | 0 |
| `StudentDashboardE2ETest` | 1 | 1 | 0 | 0 | 0 |
| **Total** | **98** | **98** | **0** | **0** | **0** |

## 13. Individual Test Case Results

The detailed test-case table is in [`SmartBoarding_Test_Case_Summary.md`](SmartBoarding_Test_Case_Summary.md). It lists the 98 actual E2E methods found in the Surefire test-case inventory and source tree, with expected and actual results. All 98 passed in the full Selenium execution.

The table is deliberately limited to method-level E2E results; unit and integration methods are represented by their Surefire aggregate, not inferred into additional case scenarios.

## 14. Environment Configuration Testing

| Test ID | Test scenario | Expected result | Actual result | Status |
|---|---|---|---|---|
| ENV-01 | `TestConfigTest.readsRequiredEnvironmentValue` | Return the supplied required value. | Synthetic value returned. | Passed |
| ENV-02 | `TestConfigTest.reportsMissingEnvironmentValueWithSetupInstructions` | Missing value identifies the variable and same-session setup. | Clear exception checked without printing values. | Passed |
| ENV-03 | `TestDataFactoryEnvironmentTest.readsStudentOwnerAndAdminAccountsFromSurefireEnvironment` | Read all six synthetic student/owner/admin account values in the Surefire JVM. | All assertions passed with synthetic values. | Passed |
| ENV-04 | Dot-source `load-e2e-environment.ps1` | Export required account values to the current process without printing secrets. | All six required variables were present; no values were displayed. | Passed |

ENV-01 and ENV-02 are included in the full Maven run's 304 count. ENV-03 is conditionally enabled by `-De2e.environment.verify=true`, was run in the focused synthetic verification, and was skipped in the Selenium-disabled full Maven invocation. These are overlapping executions, not additive case counts.

## 15. Test Execution Summary

| Execution | Tests | Passed | Failed | Errors | Skipped | Evidence |
|---|---:|---:|---:|---:|---:|---|
| Focused environment verification | 3 | 3 | 0 | 0 | 0 | Captured Maven output; synthetic values |
| Individual `NotificationsE2ETest` | 1 | 1 | 0 | 0 | 0 | Captured Maven output; secure loader and guarded E2E services |
| Complete Selenium E2E suite | 98 | 98 | 0 | 0 | 0 | Captured full-run Maven console output |
| Full Maven, Selenium disabled | 304 | 205 | 0 | 0 | 99 | Current Surefire XML totals |

The 304-test execution includes 98 E2E methods skipped by the Selenium-disabled setting and one opt-in Surefire environment test skipped because its verification property was not set. Skipped tests were not executed and do not count as passed.

Do not sum the 98 E2E run, the individual Notifications run, or the focused configuration run with the 304-test invocation to claim new unique tests: the executions overlap. The current Surefire XML files were generated by the last Selenium-disabled Maven run and therefore show 98 E2E skips; they do not retain the earlier full E2E pass outcomes.

## 16. Issues Identified During Testing

| Issue | Evidence and impact | Root cause | Resolution / current status |
|---|---|---|---|
| Frontend unavailable on port 5175 (reported as connection refused) | The existing E2E report records earlier runs where the frontend was offline. During this report's service check, port 5175 returned HTTP 200. | Vite E2E server was not running or was not ready when the browser test started. | The existing startup script validates Vite dependencies and `.env.e2e`, starts `npm run dev:e2e` on loopback port 5175 when needed, and waits for HTTP readiness. No exact connection-refused stack trace was present in the inspected current reports. |
| `E2E_STUDENT_EMAIL` missing | The first reported failure occurred in `TestDataFactory.studentEmail()` after Chrome opened. | Test account variables are process-scoped and were absent from the Maven process environment. | Loader writes/verifies process environment values; `TestConfig` gives same-session dot-source instructions; `BaseTest` validates test accounts before starting Chrome. Verified with synthetic Surefire values and the DPAPI-backed loader. |
| E2E backend connection error | In the first local Notifications attempt, frontend port 5175 was HTTP 200 but port 8082 had no listener; the browser displayed “Network Error.” | Frontend was available, but the isolated backend and mocks had not been started. | Used the existing guarded `start-e2e-environment.ps1`; backend and mocks became ready on their configured loopback ports. Notifications then passed individually and in the full suite. |
| Process-scoped variable inheritance misunderstood | A separate shell/process cannot read values set only in another process. Maven/Surefire did inherit synthetic values when launched by the same parent process. | Process environment is inherited by child processes, not shared between sibling terminals or persisted after the loader's process ends. | Run the loader and Maven in the same PowerShell session. Loader now sets through the PowerShell `Env:` provider and verifies each value. No custom Surefire environment forwarding was required. |

Historical issue: the existing 3 December report records two earlier `NotificationLifecycleE2ETest` failures involving owner decision notifications. The complete 4 December E2E execution passed all six methods in that class. The earlier failure was not reproduced; this report does not infer a specific code fix from the later pass.

## 17. Root Cause Analysis

The missing-credential exception was caused by process boundaries, not an incorrect `System.getenv()` lookup or a Surefire environment allowlist. The secure loader intentionally sets process-only environment values and must be dot-sourced. A Maven process launched from another terminal does not inherit values from the terminal that ran the loader. The `-Dselenium.enabled` switch enables tests but does not supply account credentials; account values remain environment-only.

The first local browser retry exposed a separate service-readiness issue: the frontend was reachable, but the backend on port 8082 was not running. Starting the guarded E2E stack resolved that issue without changing the development backend.

## 18. Fixes and Improvements Implemented

The E2E environment fix implemented before this documentation task:

- Uses PowerShell's `Env:` provider to set each process environment variable and verifies the value is present without displaying it.
- Retains DPAPI-protected credential-file loading and the existing fixture/database checks.
- Provides an actionable missing-variable message naming the variable and requiring dot-sourcing in the same PowerShell session.
- Validates the six required account values before browser startup.
- Adds focused tests for required values, missing-value diagnostics, all six account mappings, and Maven/Surefire inheritance using synthetic values.

No application behavior, E2E assertions, database fixtures, or provider safety guards were changed while producing this report.

## 19. Screenshots and Test Evidence

The project contains 106 PNG files in `target/selenium-screenshots`. `TestExecutionListener` invokes `ScreenshotUtils` only after a test exception, so these files are diagnostic failure snapshots, not a screenshot set proving the latest passing run. The full successful E2E run generated no failure screenshot.

The initial backend-unavailable attempt produced `studentCanViewNotificationsAndFilterUnreadWithoutChangingReadState__-20261204-102304.png`, which shows the frontend network error. It also exposes a logged-in test-account identifier, so it is not embedded in this report. Other historical screenshots were not treated as evidence of the current full-suite pass. The successful run is supported by its Maven test output, not a screenshot.

## 20. Failed, Skipped and Pending Tests

- **Current complete Selenium run:** no failures, errors, or skips.
- **Current Selenium-disabled full Maven run:** 99 skipped, not passed. XML confirms 98 E2E methods were skipped and the conditional environment inheritance test was skipped.
- **Earlier Notifications attempt:** failed because backend port 8082 was not listening; it passed after the guarded startup workflow was used.
- **Earlier historical notification failures:** two owner-decision notification cases were recorded in the 3 December report; all six methods passed in the later complete E2E run. Root cause/fix of the historical discrepancy is not established by this report.
- **External integrations:** remain pending where a real provider or message delivery was not exercised; see the next section.

## 21. External Service Integration Testing Status

| Integration | Verified in this project | Status of real provider |
|---|---|---|
| Stripe checkout | `RegistrationPaymentE2ETest` covers checkout, mock completion, cancellation/failure, status, and duplicate-safe behavior using the loopback Stripe mock. | **Pending / not verified.** No real Stripe test-mode API request, card, charge, or hosted checkout was used. |
| Stripe webhook | Backend `PaymentServiceTests` include signed-event, signature rejection, malformed/unsupported event, and duplicate processing coverage. E2E startup pins the SDK to the local mock. | **Pending / not verified.** No genuine external webhook delivery or Stripe CLI forwarding was exercised. |
| Supabase storage | E2E config points to the local provider mock; historical reports describe synthetic local evidence/fixture handling. | **Pending / not verified.** No production Supabase endpoint, credential, or external upload was tested. |
| Groq API | AI E2E and backend tests exercise deterministic local mock responses and provider-error fallbacks. | **Pending / not verified.** No live Groq API request or key was used. |
| SMTP email | Backend targets the loopback sink at 127.0.0.1:1025; OTP service tests check sender behavior and failure cleanup. | **Pending / not verified.** No delivered OTP message was inspected; the existing report notes Mailpit UI/API was unavailable. |
| Student registration and OTP | Registration page route smoke test passed; OTP service and registration validation have JUnit coverage. | **Partially verified.** Full student signup, inbox delivery, and end-to-end OTP verification were not established. |

## 22. Remaining Testing Activities

1. Run student registration through actual OTP delivery and verification using an approved local mail capture service; do not use a personal or production mailbox.
2. If required for acceptance, run separate authorized Stripe test-mode checkout and genuine signed webhook delivery tests with test-only credentials and explicit approval.
3. Verify Supabase uploads only against an approved non-production project; retain the local mock as the default E2E provider.
4. Verify Groq connectivity and response behavior separately from the deterministic mock suite.
5. Investigate the historical owner-decision notification discrepancy if it recurs, despite the later passing full suite.
6. If a durable E2E pass record is required, preserve the successful run's Surefire output before another Maven invocation overwrites those reports.

## 23. Overall Testing Assessment

The latest captured local E2E execution is green at 98/98, including the Notifications case. The full Maven execution is also green for the tests it executed: 205 passed, with 99 explicitly skipped because Selenium was disabled or the environment verification property was not enabled. The focused synthetic environment checks passed.

This supports a positive assessment of the implemented local test coverage. It is not a sign-off for real external provider behavior or the complete student OTP email journey. Earlier report findings are retained as historical evidence rather than silently rewritten as current results.

## 24. Conclusion

The SmartBoarding test implementation provides backend unit and integration coverage plus a broad Selenium suite running against loopback services and an isolated MongoDB database. The E2E environment-variable failure was traced to process scope and addressed without hardcoding credentials or weakening validation. The Notifications case and complete Selenium suite passed after the guarded services were started.

Real Stripe, webhook delivery, external Supabase, live Groq, SMTP delivery, and complete registration/OTP remain unverified. No PDF was generated because no existing project PDF-generation tool or dependency was found; no dependency was added for this documentation task.
