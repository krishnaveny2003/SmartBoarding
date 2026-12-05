# SmartBoarding Selenium E2E Test Report

## Reviews and complaints run

### Test results

The review and complaint module was executed on **2026-12-03** with disposable accounts and records in `smartboarding_selenium_test`.

| Coverage | Passed | Failed | Errors | Skipped | Blocked/Not tested |
|---|---:|---:|---:|---:|---|
| New review/complaint Selenium and API class | 10 | 0 | 0 | 0 | Existing admin/owner complaint browser mutation screens |

`ReviewComplaintE2ETest` result: **10 tests, 0 failures, 0 errors, 0 skipped**.

Executed coverage includes:

- Completed-booking review eligibility
- Rejection of an ineligible/confirmed booking
- Duplicate review conflict
- Invalid rating and comment validation
- Property review retrieval and `verifiedStay`/ownership response fields
- Cross-student review update protection
- Student complaint creation through the Selenium UI
- Student complaint history and complaint detail isolation
- Owner complaint list visibility
- Owner status-mutation rejection
- Admin complaint resolution and resolution notes
- Student-visible resolved status and administrator response
- Student rejection of direct status mutation
- Invalid complaint category and property reference rejection

### API versus UI evidence

- Selenium UI: review viewing, complaint creation, and resolved-status display were executed.
- Backend API: review eligibility, duplicate/conflict behavior, rating/comment validation, cross-student review protection, complaint ownership, owner/admin authorization, status mutation, and invalid payload behavior were executed.
- Java 27 was used for the Maven test run.
- E2E frontend target: `http://localhost:5175`
- E2E backend: `http://localhost:8082/api`
- MongoDB: `smartboarding_selenium_test`
- Development backend port 8081 was not modified or stopped.

### Defects found and fixed

- The first fixture run exposed fixed ObjectIds that were 25 characters instead of MongoDB's 24-character ObjectId length. The disposable property and booking IDs were corrected.
- API list assertions were corrected to handle the actual unwrapped arrays returned by the test HTTP helper.
- Existing Page Objects were extended with actual review and complaint modal selectors.
- No application authorization or validation defect was found during this module run.

### Files changed

- `smartboarding/src/test/java/com/example/smartboarding/e2e/pages/ReviewPage.java`
- `smartboarding/src/test/java/com/example/smartboarding/e2e/pages/ComplaintPage.java`
- `smartboarding/src/test/java/com/example/smartboarding/e2e/tests/review/ReviewComplaintE2ETest.java`
- `smartboarding/reports/e2e-test-report.md`

### Fixture and cleanup evidence

- Disposable student, second student, owner, and admin records were removed.
- Disposable owner profile and disposable property were removed.
- Disposable eligible/ineligible bookings were removed.
- Disposable reviews and complaints were removed.
- The prepared owner remained `ACTIVE`, `PAID`, and email-verified.
- The prepared student remained `ACTIVE` and email-verified.
- The prepared property and one-bed room remained unchanged, with no bed reservations.
- No booking-test records remained.

### Remaining gaps

- The existing `ReviewIntegrationTests` and `ComplaintIntegrationTests` remain hard-coded to `mongodb://localhost:27017/smartboarding_test`; they were not run and were not changed, so they do not count as E2E database evidence.
- Owner/admin browser mutation screens were not exercised end-to-end; owner/admin authorization and status behavior were verified through the isolated backend APIs.
- External integrations and production services were not used.

## Stripe registration payment run

### Registration payment Selenium and API coverage

The registration-payment browser/API group was executed on **2026-12-03** against `smartboarding_selenium_test` and the loopback Stripe mock on port 8091.

| Test area | Passed | Failed | Skipped | Not tested |
|---|---:|---:|---:|---:|
| Registration checkout UI/API | 10 | 0 | 0 | Live Stripe |
| Signed webhook backend unit coverage | 13 total PaymentService tests passed | 0 | 0 | Real provider delivery |

`RegistrationPaymentE2ETest` executed **10 tests, 0 failures, 0 errors, 0 skipped**. Cases covered:

- Registration checkout session creation through the UI and API
- Successful mock checkout completion
- Successful registration status verification
- Cancelled checkout and pending/cancelled UI behavior
- Failed/unsuccessful payment status handling
- Invalid and unknown session IDs
- Expired and unavailable session behavior
- Repeated status verification
- Duplicate paid-status processing
- Missing success-page session reference
- Final PAID/CANCELLED/FAILED frontend status behavior

### Webhook coverage

The focused `PaymentServiceTests` suite executed **13 tests, 0 failures, 0 errors, 0 skipped**. The suite includes:

- Invalid webhook signature rejection
- Signed registration webhook processing
- Duplicate signed webhook delivery without duplicate account/payment saves
- Malformed webhook payload rejection
- Unsupported event acknowledgement without dispatch
- Existing registration and booking payment status synchronization

The loopback mock was extended with a loopback-only failed-payment control that emits a correctly structured, HMAC-signed `payment_intent.payment_failed` event and a loopback-only session-completion control. The mock uses the configured local webhook secret and never connects to Stripe.

### Defects found and fixed

- The Maven build is now configured with Java reflection parameter names (`<parameters>true</parameters>`), which fixed Spring controller argument binding discovered during payment and room API tests.
- The registration payment submit control could be intercepted below the viewport. The Selenium page object now scrolls the control into view before clicking.
- Cancellation UI tests now restore the owner registration role in `sessionStorage`, so the real owner payment page renders instead of the student-free-registration page.
- Malformed webhook payload handling now returns a controlled `PaymentException` instead of leaking a runtime deserialization failure.
- The loopback mock failed-payment event now includes `api_version` and the failed-session status endpoint marks disposable payment and owner status as `FAILED`.

### Files changed

- `smartboarding/src/test/java/com/example/smartboarding/e2e/pages/RegistrationPaymentPage.java`
- `smartboarding/src/test/java/com/example/smartboarding/e2e/tests/payment/RegistrationPaymentE2ETest.java`
- `smartboarding/src/test/java/com/example/smartboarding/payment/PaymentServiceTests.java`
- `smartboarding/src/main/java/com/example/smartboarding/payment/PaymentService.java`
- `smartboarding/pom.xml`
- `smartboarding/scripts/e2e/local_test_providers.py`
- `smartboarding/reports/e2e-test-report.md`

### Safety and cleanup evidence

- MongoDB database: `smartboarding_selenium_test`
- E2E backend: port 8082
- Frontend E2E API target: `http://localhost:8082/api`
- Payment mock: loopback port 8091
- Development backend on port 8081 was not modified or stopped.
- Prepared owner remained `ACTIVE`, paid, and email-verified.
- Prepared student remained `ACTIVE` and email-verified.
- Prepared room remained at `totalBeds: 1`, with no bed reservations.
- Booking test records remained at zero.
- The disposable `e2e-disposable-owner@smartboarding.test` user and owner profile were removed by `@AfterAll`.
- No disposable registration payments remained linked to the disposable owner.

### Screenshots and artifacts

- Selenium screenshots are under `smartboarding/target/selenium-screenshots/`.
- Registration Selenium report: `smartboarding/target/surefire-reports/com.example.smartboarding.e2e.tests.payment.RegistrationPaymentE2ETest.txt`
- Payment unit report: `smartboarding/target/surefire-reports/com.example.smartboarding.payment.PaymentServiceTests.txt`

### Remaining limitations

- Live Stripe cards, charges, real webhooks, and external checkout delivery were not used.
- Real provider session expiry timing was not tested; expiry/cancellation was reproduced through the loopback mock and status endpoint.
- Real network delivery of Stripe webhooks was not tested; signed webhook deserialization/dispatch and duplicate handling were executed only through the isolated backend unit suite and loopback mock control.

## Booking availability and end-to-end run

### Booking test results

| Area | Total | Passed | Failed |
|---|---:|---:|---:|
| Available-bed selection and booking UI | 12 | 12 | 0 |

The booking group was exercised on **2026-12-03** against `smartboarding_selenium_test` with the prepared owner and property fixture. The new `BookingPageE2ETest` class passed **11/11** Selenium methods. The already-passing `BedSelectionE2ETest` remains part of the 12-case booking coverage without rerunning it unnecessarily.

New coverage includes:

- Available beds through the API and student property UI
- Valid bed selection and booking submission
- Local mock payment and holding-fee confirmation
- Booking appearance in student history
- Owner request visibility
- Owner accept and reject decisions
- Confirmed and rejected status updates
- Rejection of duplicate/unavailable bed bookings
- Gender-incompatible booking restriction
- Individual bed reservation independence
- Other bed availability after one bed is booked
- Opening and browsing booking history

### Actual execution evidence

- Surefire: `com.example.smartboarding.e2e.tests.booking.BookingPageE2ETest`
- Result: **11 tests, 0 failures, 0 errors, 0 skipped**
- API verification: the rooms availability endpoint returned two configured beds and correctly marked one reserved bed unavailable while the other remained available.
- UI verification: booking submission reached the loopback Stripe mock checkout, the mock holding fee was confirmed, and the student history showed the request.
- Owner verification: owner booking requests showed the property, room and bed; accept and reject actions both updated the student-visible status.
- Database cleanup: no disposable `E2E-BOOKING-*` bookings remained, test bed reservations were empty, the prepared room remained at its original `totalBeds: 1`, and the student gender was restored to `MALE`.

### Defects found and fixed

- Spring could not bind room availability controller parameters because Java classes were compiled without reflection parameter names. Maven now compiles with `<parameters>true</parameters>`, restoring API binding for `/properties/{propertyId}/rooms` and other controller arguments.
- The test environment initially started the frontend without `VITE_API_BASE_URL`; the frontend was restarted to target the isolated backend on port 8082.
- The Selenium modal title and browser-origin assumptions were corrected to match the actual UI and keep authentication/session state on `localhost:5175`.

### Remaining blockers

- No booking-group blocker remains for the implemented availability, submission, history, owner decision, or individual-bed cases.
- Live Stripe, real SMTP delivery, and external Supabase credentials are outside the loopback E2E scope and remain intentionally mocked or not used.

## Admin verification and property moderation run

The admin property moderation and verification classes were run together on **2026-12-03** against the E2E backend on port 8082, frontend on port 5175, and MongoDB `smartboarding_selenium_test`, using Java 27.

| Class | Tests | Passed | Failed | Errors | Skipped |
|---|---:|---:|---:|---:|---:|
| `AdminPropertyApprovalE2ETest` | 9 | 9 | 0 | 0 | 0 |
| `AdminModerationE2ETest` | 12 | 12 | 0 | 0 | 0 |
| **Combined admin run** | **21** | **21** | **0** | **0** | **0** |

Surefire evidence: `target/surefire-reports/com.example.smartboarding.e2e.tests.admin.AdminPropertyApprovalE2ETest.txt` and `target/surefire-reports/com.example.smartboarding.e2e.tests.admin.AdminModerationE2ETest.txt`. Focused backend tests also passed: `PropertyServiceTests` **23/23** and `AdminServiceTests` **3/3**. The final Java 27 `test-compile` passed. The frontend production build and targeted `oxlint` checks on the changed admin UI files passed; the earlier repository-wide npm lint attempt is not treated as clean because it traversed `node_modules`.

Implemented admin routes:

- `GET /admin/properties` with moderation/listing filters and search, and `GET /admin/properties/{propertyId}` for property, owner, images, and evidence details.
- `POST /admin/properties/{propertyId}/approve` and `POST /admin/properties/{propertyId}/reject` (JSON `{ "reason": "..." }`).
- The existing frontend status route, `PUT /admin/properties/{propertyId}/status`, now updates listing activation/suspension separately from moderation.

Executed coverage includes pending/approved/rejected property listings, details and synthetic submitted evidence, approval/rejection persistence and audit entries, invalid IDs/reasons and duplicate decisions, student/owner denial of admin actions, and the UI decision flow. Tests verify property moderation does not approve an owner or activate a listing; student discovery requires eligible owner verification plus approved and active property status; both male and female students can browse all eligible properties; and gender compatibility is enforced at booking rather than by hiding listings.

The existing verification class also passed: pending requests and uploaded evidence are visible to admins, approvals/rejections persist with audit records, and students/owners cannot use admin-only verification endpoints. Owner activation/deactivation remains owner-authorized and requires a hidden listing, approved moderation, and verified owner status.

### Defects found and fixed

- Implemented the missing admin moderation service/routes and UI controls. Moderation is stored separately from owner verification and listing status; rejection reasons are recorded, duplicate decisions conflict, and existing audit logging is reused.
- Public discovery and direct booking now enforce moderation eligibility; approving a property does not approve its owner or activate it.
- Selenium exposed Spring path-variable binding failures when parameter names were unavailable. Explicit path names were added to the new admin and verification routes and to the existing property controller routes; this restored owner activation and authenticated evidence retrieval.
- Corrected the owner activation E2E setup to start from a hidden listing, so activation and the pending-owner authorization rejection exercise the intended business rules.
- The initial owner-evidence run had one error and the initial owner lifecycle regression run had two failures. After the binding and fixture corrections, the evidence case passed individually and both complete classes passed. Failure screenshots remain under `smartboarding/target/selenium-screenshots/`, including `unverifiedOwnerCannotActivateProperty__-20261203-111021.png`, `approvedOwnerCanActivateAndDeactivateProperty__-20261203-111034.png`, and `approvedOwnerCanActivateAndDeactivateProperty__-20261203-111120.png`.

### Isolation and cleanup

- MongoDB post-run checks found zero disposable users, owners, properties, images, rooms, bookings, verification requests/uploads, and property/owner moderation audit records.
- The prepared `SmartBoarding Selenium Test House` remained `ACTIVE`; its owner remained active, email-verified, and `APPROVED`. The prepared fixture was not deleted or modified.
- The E2E isolation guard confirmed `smartboarding_selenium_test`. Port 8082 served the E2E backend; no listener was present on development port 8081, which was not modified.
- Evidence preview used synthetic local GridFS files only. No production evidence, Supabase service, or external payment/storage service was used.

### Files changed for property moderation

- Backend: `AdminController.java`, `AdminPropertyService.java`, `PropertyRejectionRequest.java`, `Property.java`, `PropertyModerationStatus.java`, `PropertyModerationConflictException.java`, `PropertyResponse.java`, `PropertyService.java`, `PropertySearchService.java`, `BookingService.java`, `GlobalExceptionHandler.java`, `PropertyController.java`, and `VerificationController.java`.
- Frontend: `frontend/src/services/adminService.js` and `frontend/src/pages/admin/PropertyAdminManagement.jsx`.
- Tests: `AdminPropertyApprovalE2ETest.java`, `AdminModerationE2ETest.java`, `PropertyServiceTests.java`, `OwnerDashboardServiceTests.java`, and `AdminPropertyPage.java`.
- Report: `smartboarding/reports/e2e-test-report.md`.

### Remaining gaps

- No SRS document was found during inspection; property resubmission after rejection was not introduced or tested.
- Owner evidence was tested with synthetic local GridFS content only; external storage integration and production uploads remain out of scope.
- The 21-test admin execution is a focused module run, not a new all-modules Selenium acceptance run.

## Summary

The historical consolidated Selenium suite completed on **2026-12-02 at 22:00:27 +05:30**. All 28 Selenium test methods passed; none failed, errored, or were skipped. The two admin classes were later run separately as a focused module invocation and passed **21/21** tests; no new all-modules consolidated run was performed. These results are not represented as one combined 49-test execution.

| Module | Total | Passed | Failed | Blocked | Not Tested |
|---|---:|---:|---:|---:|---|
| Authentication | 11 | 11 | 0 | 0 | OTP submission and full registration workflow |
| Student discovery | 5 | 5 | 0 | 0 | Female-student fixture; pending/rejected/inactive visibility matrix |
| Owner dashboard | 2 | 2 | 0 | 0 | Property creation/edit restrictions, room mutations, image upload, unauthorized modification |
| Room and beds | 1 | 1 | 0 | 0 | Multi-bed booking effects, invalid bed IDs, concurrent booking |
| Booking | 1 | 1 | 0 | 0 | Booking submission/confirmation, owner decisions, cancellation, gender-incompatible booking |
| Registration payment | 1 | 1 | 0 | 0 | Checkout creation, success/cancel/failure and registration-status flow; the passing test is payment-history UI only |
| Reviews and complaints | 2 | 2 | 0 | 0 | Submission, eligibility, authorization and admin management |
| Favorites and comparison | 1 | 1 | 0 | 0 | Comparison flow and duplicate/add/remove cases |
| Admin | 1 | 1 | 0 | 0 | User/evidence review, approval/rejection and complaint management |
| AI and notifications | 3 | 3 | 0 | 0 | Full conversation-history behavior and notification read/unread lifecycle |
| **Total** | **28** | **28** | **0** | **0** | See coverage limitations below |

This table describes only the historical 2026-12-02 consolidated run; later module-specific results are documented above. `Total` counts Selenium methods actually executed. The `Not Tested` column names uncovered workflows; they are not included in that total.

## Environment and isolation

- Frontend: `http://localhost:5175` — HTTP 200.
- E2E backend: `http://localhost:8082` — public property API returned HTTP 200.
- MongoDB: `smartboarding_selenium_test`. The effective backend database was verified during the E2E isolation setup; this run also pinged that exact database successfully. The mock-only isolation guard suite passed 9/9 tests.
- Development backend on port 8081 was not changed. The backend on port 8082 was not replaced or restarted during this historical consolidated run; it was later restarted under the guarded E2E startup script for the 2026-12-03 admin run.
- Browser: Chrome 158.0.8127.37; ChromeDriver 158.0.8127.91 resolved through Selenium Manager; Selenium 4.33.0; runtime Java 27.0.1.0.3.
- Synthetic prepared accounts and property/room fixtures were reused. No broad deletion, collection clearing, or database dropping was performed. The configured student had zero favorites after the run; the AI test removed its own conversation.

## Test results

The 28 methods were run first in controlled groups and then as a consolidated regression suite. The final Surefire result covers 16 E2E classes: **28 tests, 0 failures, 0 errors, 0 skipped**.

The suite exercised login validation and role dashboards, property discovery/search/details, owner and room views, selecting an available bed, booking/payment history views, review/complaint tabs, favorites, admin dashboard, AI response, and notifications. It did not submit bookings, payments, reviews, complaints, or admin decisions.

Additional backend checks reported in the preceding grouped run: **39 Mockito service unit tests passed** across booking, payment, property, bed reservation, and occupancy services. This includes focused payment webhook service tests for invalid signature rejection, signed event dispatch, and duplicate delivery. The 9 isolation guard tests were rerun successfully in this pass.

`ReviewIntegrationTests` and `ComplaintIntegrationTests` were **not run**: their test configuration hard-codes `mongodb://localhost:27017/smartboarding_test`, not the authorized E2E database. Running them could violate the database-only restriction. No integration-test database override was attempted.

## Defects and fixes

- The API returned `verificationStatus=APPROVED` without `isVerified`, while student property details and owner property management only recognized `isVerified`. Both views now display verified status for either representation.
- Several Selenium Page Objects used selectors/text that did not match the actual UI. The test selectors and waits were corrected; they were not treated as application defects.
- Earlier group attempts also encountered the frontend being offline. Only the free E2E frontend port was restarted; the development backend was left untouched. All affected groups passed on rerun.

## Integrations and limitations

- **SMTP:** The 2026-12-03 follow-up identified the loopback listener on port 1025 as `aiosmtpd`, not Mailpit; Mailpit UI/API ports 8025/8026 were unavailable. No OTP email delivery was verified.
- **Supabase/storage:** Integration is disabled; upload tests were not run. The property-details test only verified the prepared property's displayed image.
- **Stripe:** The loopback mock on port 8091 is listening. The payment-history UI smoke test passed; checkout/session and registration-status browser flows were not exercised.
- **Stripe webhooks:** The mock does not emit webhook events; its control flow updates registration status directly. Signature validation and duplicate event behavior were tested only through in-memory service unit tests. Real Stripe, live keys, charges, and webhook delivery were not used or verified.
- **Groq:** The local mock on port 8090 is listening. The AI test observed the expected deterministic response prefix. The active backend process predates the latest compiled AI class, and it was intentionally not replaced; response echo/history behavior is therefore not verified against the latest backend build.
- **Fixture coverage in the 2026-12-02 run:** The prepared room has one bed, so multi-bed independence could not be demonstrated in that run. No synthetic female student or disposable owner/admin approval fixtures were created in that run. Shared approved fixtures were not altered.
- **Backend authorization/business rules in the 2026-12-02 run:** Mockito service tests passed, but browser submission flows and the Mongo-backed review/complaint integration tests were not verified in that consolidated run. Later module-specific evidence is recorded above.

## Build, lint, artifacts

- Frontend production build passed. Vite emitted its existing chunk-size warning for the 741.49 kB minified JavaScript bundle.
- `oxlint` passed on both modified frontend files. `oxlint src` exited successfully with 105 existing warnings and no errors. The package-wide `npm run lint` invocation during the parallel build also scanned `node_modules` and generated `dist`; its nonzero result is not treated as a source-code failure.
- Earlier attempt screenshots remain under `smartboarding/target/selenium-screenshots/`. The final consolidated run had no failing tests and generated no failure artifacts.

## Commands used

```powershell
. .\smartboarding\scripts\e2e\load-e2e-environment.ps1 -Headless
.\smartboarding\mvnw.cmd -f smartboarding\pom.xml '-Dselenium.enabled=true' '-Dtest=*E2ETest' test
.\smartboarding\mvnw.cmd -f smartboarding\pom.xml '-Dtest=E2eMongoIsolationConfigurationTests' test
Push-Location frontend
npm run build
.\node_modules\.bin\oxlint.cmd src
.\node_modules\.bin\oxlint.cmd src\pages\student\PropertyDetails.jsx src\pages\owner\PropertyManagement.jsx
Pop-Location
```

The protected E2E environment loader was used without printing credentials or secrets.

## Recommendation

Treat these as passing isolated module runs, not a single consolidated full-acceptance run. Admin property moderation is implemented and verified by its focused backend and E2E tests. Keep the existing review/complaint integration tests off `smartboarding_test` unless their database configuration is safely changed and verified.

## Notifications E2E follow-up (2026-12-03)

### Results

`NotificationLifecycleE2ETest` ran against `smartboarding_selenium_test`, the E2E backend on port 8082, and the frontend configured with `VITE_API_BASE_URL=http://localhost:8082/api`.

| Executed coverage | Passed | Failed | Errors | Skipped |
|---|---:|---:|---:|---:|
| Notification Selenium/API class | 4 | 2 | 0 | 0 |
| **Total** | **4** | **2** | **0** | **0** |

The full class executed 6 tests. The owner-accept and owner-reject tests were also run individually; each failed on the missing student notification. The full class reproduced both failures.

| Additional requested area | Passed | Failed | Blocked / not tested |
|---|---:|---:|---:|
| Student/owner OTP email and verification E2E scenarios | 0 | 0 | 8 |
| Complaint notification scenarios | 0 | 0 | 5 |

Passed: booking holding-fee payment generated the owner `BOOKING_CREATED` and student `PAYMENT_SUCCESS` notifications; repeating the payment-status check did not duplicate them; the student UI showed notification history and unread count, and mark-all-read persisted; the empty state rendered; cross-student access and unauthenticated access were rejected.

Failed: owner acceptance did update the booking to `Confirmed`, and rejection updated it to `Rejected`, but the student's `GET /notifications` response did not include `BOOKING_CONFIRMED` or `BOOKING_REJECTED`. Screenshots: `smartboarding/target/selenium-screenshots/ownerAcceptingPaidBookingNotifiesStudent__-20261203-101208.png` and `ownerRejectingPaidBookingNotifiesStudent__-20261203-101155.png`. A diagnostic query during the acceptance run found a matching `BOOKING_CONFIRMED` document for the disposable booking and student in the isolated MongoDB, while the list API returned only `PAYMENT_SUCCESS`. The rejection event's persistence was not independently confirmed. No production code change was made; this API visibility defect remains unresolved.

### Email, complaint, and webhook coverage

- **OTP:** The 8 focused `OtpServiceTests` passed within the previously executed backend suite (31/31 backend tests total: auth 8, OTP 8, booking 2, payment 13). They cover correct/incorrect/expired codes, resend replacement/cooldown behavior, and cleanup after sender failure. They do not prove SMTP delivery. The 8 email/verification E2E scenarios above remain untested.
- **Email delivery: BLOCKED / NOT TESTED.** The E2E profile targets loopback SMTP `127.0.0.1:1025`, where `aiosmtpd` was listening. No Mailpit interface/API was available on 8025/8026. No email was sent or inspected; student/owner OTP delivery, resend delivery, and delivery-failure behavior remain unverified end-to-end.
- **Complaints: NOT TESTED.** The 5 requested complaint-notification scenarios (student creation, admin/owner recipient notification, admin status update, student receipt, and student UI display) were not executed. No complaint notification type or trigger exists in the inspected implementation, so these scenarios are unsupported rather than passing.
- **Payment notifications:** Holding-fee payment notifications were exercised through the loopback checkout flow; no real Stripe credentials, cards, charges, or external payment service were used.
- **Webhooks:** No webhook was exercised in this notification run. The previously executed `PaymentServiceTests` suite includes 13 passing payment tests; those results are separate and were not rerun as part of this notification group.

### Isolation, cleanup, and changed files

- Disposable student/owner accounts, owner profile, property, room, bookings, payments, notifications, and audit records were created only in `smartboarding_selenium_test`. Post-run checks found zero disposable users, owner profiles, property, room, bookings, payments, notifications, and audit records.
- The prepared owner remained `ACTIVE`, `PAID`, and email-verified; the prepared student remained `ACTIVE` and email-verified; the prepared property remained `ACTIVE`.
- The frontend used the E2E API URL. Port 8081 was not listening or modified; port 8082 remained the E2E backend.
- Files changed for the notification work: `smartboarding/src/test/java/com/example/smartboarding/auth/OtpServiceTests.java`, `smartboarding/src/test/java/com/example/smartboarding/payment/PaymentServiceTests.java`, `smartboarding/src/test/java/com/example/smartboarding/e2e/pages/NotificationsPage.java`, `smartboarding/src/test/java/com/example/smartboarding/e2e/tests/notification/NotificationLifecycleE2ETest.java`, and this report.

### Remaining blockers

- Fix and verify the booking decision notification visibility path before considering the notification E2E group complete.
- Start/confirm a local Mailpit service and verify actual OTP messages before reporting email delivery as tested.
- Implement complaint notification behavior before adding successful complaint-notification coverage.

## AI boarding assistant E2E follow-up (2026-12-03)

### Results

The final `AiAssistantLifecycleE2ETest` run against the E2E backend completed **13 tests, 13 passed, 0 failed, 0 errors, 0 skipped**. Focused AI backend unit tests completed **7 tests, 7 passed, 0 failed, 0 errors, 0 skipped**: `GroqAiServiceTests` (3) and `AiSearchFilterParserTests` (4). These were separate executions, not a combined suite.

The Selenium/API coverage exercised authenticated chat, response and conversation/message persistence, empty/missing/malformed/oversize input validation, the 2,000-character boundary, invalid conversation IDs, repeated messages, conversation privacy and authorization, and history persistence after refresh. Recommendation API tests verified approved/active listing data and requested gender filters, with hidden listings and listings owned by an unverified owner excluded. Tests also verified that the assistant cannot create bookings, the UI prevents empty submission, shows loading and responses, and displays a safe provider-error fallback without provider details.

The local Groq-compatible mock was used exclusively. HTTP 503, malformed provider JSON, and a response exceeding the backend's 30-second read timeout each returned the application's safe fallback. This confirms behavior against the deterministic loopback mock only; it does not demonstrate connectivity to Groq.

### Defects found and fixed

- The Spring `RestClient` sends the provider request with chunked transfer encoding. The local mock previously read only `Content-Length`, treated requests as empty, and therefore did not exercise the requested prompt or failure controls. The loopback mock now safely reads bounded chunked JSON bodies; the final class verified ordinary prompt forwarding and all three provider-failure scenarios.
- Malformed client JSON previously fell through the generic exception handler as HTTP 500. `GlobalExceptionHandler` now maps unreadable request bodies to HTTP 400 with a controlled error response. The final API test verified this behavior.
- An initial test guard required the Groq URL in the Maven test runner's environment even though the E2E backend owns that configuration. The guard now verifies the loopback mock health endpoint; the backend startup configuration continues to explicitly set the mock URL and local-only key.

### Isolation, configuration, and cleanup

- Selenium/API tests used only `smartboarding_selenium_test`, disposable synthetic students/owners/properties/rooms, the frontend at port 5175, and the E2E backend at port 8082. `frontend/.env.e2e` points to `http://localhost:8082/api`.
- Frontend code inspection confirmed the assistant uses backend API routes; no direct MongoDB connection from the browser was found.
- The Groq-compatible mock was verified on `127.0.0.1:8090`; no live Groq credentials or external AI service were used. Development backend port 8081 was not listening or modified.
- Post-run MongoDB checks found zero disposable users, owner profiles, properties, rooms, chat sessions, and chat messages.
- Prepared fixtures remained unchanged: the prepared owner stayed `ACTIVE`, `PAID`, and email-verified; the prepared student stayed `ACTIVE` and email-verified; the prepared property stayed `ACTIVE`; and its prepared room remained `ACTIVE` with one bed.

### Evidence and files changed

- Final E2E Surefire report: `smartboarding/target/surefire-reports/com.example.smartboarding.e2e.tests.ai.AiAssistantLifecycleE2ETest.txt` — 13/13 passed.
- Unit Surefire reports: `smartboarding/target/surefire-reports/com.example.smartboarding.ai.GroqAiServiceTests.txt` — 3/3 passed; `smartboarding/target/surefire-reports/com.example.smartboarding.ai.AiSearchFilterParserTests.txt` — 4/4 passed.
- Selenium failure screenshots from diagnostic attempts remain under `smartboarding/target/selenium-screenshots/`; the final class run had no failing tests.
- Files changed for this module: `smartboarding/src/main/java/com/example/smartboarding/common/GlobalExceptionHandler.java`, `smartboarding/scripts/e2e/local_test_providers.py`, `smartboarding/src/test/java/com/example/smartboarding/ai/GroqAiServiceTests.java`, `smartboarding/src/test/java/com/example/smartboarding/e2e/pages/AiAssistantPage.java`, `smartboarding/src/test/java/com/example/smartboarding/e2e/tests/ai/AiAssistantLifecycleE2ETest.java`, and this report.

### Remaining limitations

- Real Groq service connectivity, response quality, live credentials, and external provider availability were intentionally not tested. Timeout and provider failure cases use synthetic loopback controls.
- Recommendation gender filtering is verified when a gender is requested; the assistant does not infer a gender filter from the authenticated student's profile.

## Final consolidated regression (2026-12-03)

### Results

| Suite | Classes | Executed | Passed | Failed | Errors | Skipped |
|---|---:|---:|---:|---:|---:|---:|
| Backend unit tests | 29 | 137 | 137 | 0 | 0 | 0 |
| Mongo isolation guard | 1 | 9 | 9 | 0 | 0 | 0 |
| Mongo-backed integration tests | 9 | 57 | 57 | 0 | 0 | 0 |
| Selenium E2E | 22 | 98 | 96 | 2 | 0 | 0 |
| **Consolidated total** | **61** | **301** | **299** | **2** | **0** | **0** |

Selenium coverage by module:

| Module | Executed | Passed | Failed |
|---|---:|---:|---:|
| Authentication | 11 | 11 | 0 |
| Owner dashboard and room management | 2 | 2 | 0 |
| Student discovery, details, dashboard, and favorites | 6 | 6 | 0 |
| Booking and bed selection | 12 | 12 | 0 |
| Registration and payment pages | 11 | 11 | 0 |
| Reviews and complaints | 12 | 12 | 0 |
| Notifications | 7 | 5 | 2 |
| AI assistant | 15 | 15 | 0 |
| Admin dashboard and moderation | 22 | 22 | 0 |
| **Total** | **98** | **96** | **2** |

The nine Mongo-backed integration classes were rerun after correcting their database configuration and fixture assumptions: **57/57 passed**. The first isolated run had 13 failures; explicit controller parameter names fixed observed HTTP 400 binding failures, owner activation fixtures now represent admin-approved properties, and property-search tests use a unique test city and no longer assume the prepared property is absent.

### Environment and isolation

- Tests used OpenJDK **27.0.1.0.3** and Maven **3.10.1**. An initial Selenium launch under the default Java 17 failed before test methods ran because the compiled classes require a newer runtime; the suite was rerun with JDK 27.
- The effective Mongo database was `smartboarding_selenium_test`. The 9 isolation guard tests passed.
- The E2E backend on port **8082**, frontend on **5175**, storage/Groq mock on **8090**, and Stripe mock on **8091** returned successful loopback checks. `frontend/.env.e2e` targets `http://localhost:8082/api`.
- Development port **8081** had no listener and was not modified.
- SMTP port 1025 had a loopback listener, but Mailpit UI/API ports 8025/8026 were unavailable. OTP email delivery was therefore **not verified**. No live email, Stripe, Groq, or production service was used.

### Failures, fixes, and follow-up

- **Unresolved notification defect:** `ownerAcceptingPaidBookingNotifiesStudent` and `ownerRejectingPaidBookingNotifiesStudent` failed in the full Selenium run and failed again in focused reruns. The owner UI screenshots show the booking transitioned to Confirmed/Rejected. On the focused rerun, MongoDB contained the corresponding `BOOKING_CONFIRMED`/`BOOKING_REJECTED` record for the correct synthetic student and booking, while `GET /notifications` returned only `PAYMENT_SUCCESS`. This is an application/API visibility defect, not a Selenium selector failure. Its root cause remains unresolved, so no speculative notification-service change was made.
- The full `NotificationLifecycleE2ETest` was rerun after the cleanup fix: **6 tests, 4 passed, 2 failed, 0 errors, 0 skipped**. The two failed cases are the notification visibility checks above. The primary 301-test aggregate excludes this follow-up rerun.
- A first diagnostic-only invocation had 2 errors because its test failure-message query attempted to serialize a Mongo cursor before materializing it. The diagnostic query was corrected; the subsequent focused run reproduced the two application failures and captured the API/database discrepancy.
- The notification E2E cleanup had another cursor-materialization bug that left two synthetic payment records behind. Cleanup now calls `toArray()` before using booking IDs in `$in` filters. The two already-created records were individually verified against the disposable booking/student/owner IDs and deleted. After the full notification-class rerun, checks found zero notification-fixture users, owner profiles, properties, rooms, bookings, notifications, or payments linked to its prefixed bookings.
- Prepared fixtures remained unchanged: the prepared property and owner account stayed active, owner verification stayed approved, the owner remained email-verified, and the prepared room stayed active with one bed and zero reservations. No booking remained for that property.

### Build, lint, artifacts, and remaining gaps

- Frontend production build passed. Vite reported the existing large-bundle warning (749.33 kB minified JavaScript).
- `npm exec oxlint -- src` exited successfully with existing warnings. Package-wide `npm run lint` exited nonzero after scanning dependencies/generated output as well as application files; no frontend files were changed in this regression.
- Failure screenshots: `target/selenium-screenshots/ownerAcceptingPaidBookingNotifiesStudent__-20261203-114038.png`, `ownerRejectingPaidBookingNotifiesStudent__-20261203-114023.png`, `ownerAcceptingPaidBookingNotifiesStudent__-20261203-115319.png`, and `ownerRejectingPaidBookingNotifiesStudent__-20261203-115307.png`. Selenium/Surefire logs are under `target/surefire-reports/`; the notification class report records 6 tests, 2 failures, 0 errors, 0 skipped.
- OTP delivery through Mailpit remains blocked; complaint notification triggers remain unsupported; real Stripe webhook delivery and real Groq connectivity were not tested. Signed webhook handling was covered by the 13 passing `PaymentServiceTests`, not by a live provider.
- **Readiness: NOT fully tested / not ready for full acceptance.** The notification-list defect and unavailable Mailpit prevent sign-off; external provider behavior remains intentionally unverified.

### Files changed during this consolidated regression

- Controller binding: `src/main/java/com/example/smartboarding/admin/AdminController.java`, `booking/BookingController.java`, `complaint/StudentComplaintController.java`, `comparison/StudentComparisonController.java`, `favorite/StudentFavoriteController.java`, `notification/NotificationController.java`, `payment/PaymentController.java`, `ai/AiController.java`, `review/StudentReviewController.java`, `property/PropertyImageController.java`, and `room/RoomController.java`.
- Isolated integration configuration and fixture expectations: `src/test/java/com/example/smartboarding/ComplaintIntegrationTests.java`, `MemberFourIntegrationTests.java`, `OwnerManagementIntegrationTests.java`, `PropertySearchIntegrationTests.java`, `ReviewIntegrationTests.java`, `StudentDashboardIntegrationTests.java`, `StudentProfileIntegrationTests.java`, `SmartboardingApplicationTests.java`, and `room/BedReservationIntegrationTests.java`.
- Notification failure/cleanup diagnostics: `src/test/java/com/example/smartboarding/e2e/tests/notification/NotificationLifecycleE2ETest.java`.
- This report.

### Focused booking and fixture-cleanup follow-up (2026-12-03)

| Class | Final rerun | Passed | Failed | Errors | Skipped |
|---|---:|---:|---:|---:|---:|
| `BookingPageE2ETest` | 11 | 11 | 0 | 0 | 0 |
| `FavoriteE2ETest` | 1 | 1 | 0 | 0 | 0 |

`FavoriteE2ETest` first failed to compile because its new Mongo cleanup helper was nested inside the test method. The helper was moved to class scope; the class then reran successfully (Surefire: 1 test, 0 failures, 0 errors, 0 skipped). That initial failed attempt is not included in the final-rerun counts above. The booking rerun uses its disposable room and cloned student; Surefire confirms 11/11 passed.

Cleanup was limited to records previously matched to these E2E runs in `smartboarding_selenium_test`: 8 orphan payment records, 16 booking/payment notifications, and 1 stale favorite notification. All were removed and their exact identifiers now return zero matches. Verification also found zero disposable booking users, rooms, or bookings, and zero favorite records for the prepared student/property. Prepared fixtures remain unchanged: the student is male, owner is active and email-verified, property is active, and the prepared room has one bed and zero reservations.

These are focused follow-up reruns, not a rerun of the full 301-test regression; the historical consolidated result remains 299 passed and 2 failed. The two unresolved notification-list visibility failures and readiness limitations above are unchanged.

Follow-up files changed: `src/test/java/com/example/smartboarding/e2e/tests/booking/BookingPageE2ETest.java` (disposable fixtures), `src/test/java/com/example/smartboarding/e2e/tests/student/FavoriteE2ETest.java` (notification cleanup and helper placement), and this report. Execution records: `target/surefire-reports/com.example.smartboarding.e2e.tests.booking.BookingPageE2ETest.txt` and `target/surefire-reports/com.example.smartboarding.e2e.tests.student.FavoriteE2ETest.txt`.

## Stripe test-mode integration verification (2026-12-03)

### Outcome: BLOCKED before test execution

No authorized Stripe test-mode integration tests were run: **0 executed, 0 passed, 0 failed, 0 skipped**. The Stripe API secret and webhook signing secret were absent from the process/user/machine environment and the ignored backend `.env` configuration. Credential values were not printed or used, and no Stripe API calls, test payments, charges, or webhook deliveries were initiated.

The currently running E2E backend is not a Stripe test-mode backend. Its `e2e` profile requires the exact local mock credentials, overrides the Stripe SDK API base to `http://127.0.0.1:8091`, and uses `smartboarding_selenium_test`. The guarded E2E startup script refuses arbitrary Stripe credentials. This local setup was not altered or bypassed.

| Coverage requested | Stripe test-mode tests executed | Result |
|---|---:|---|
| Registration checkout, amount/currency, success, cancellation, failure, status, duplicate requests, account status | 0 | BLOCKED — no application test-mode API/webhook credentials |
| Booking holding/final payment association, amount/currency, success, cancellation, failure, persistence, duplicate processing | 0 | BLOCKED — no application test-mode API/webhook credentials |
| Genuine signed webhook delivery, invalid/malformed/unsupported events, duplicate delivery, update and retry | 0 | BLOCKED — no configured test-mode webhook secret or forwarding |

### Implementation baseline inspected (no payment logic changed)

- Registration checkout is an owner registration flow; student registration is free. The configured owner fee is **LKR 250.00** (`25000` minor units). Payment status is persisted in `payments` and reflected on the linked account.
- Booking holding-fee checkout is **LKR 200.00**. Final booking checkout uses the booking's persisted total amount. Booking ID, student, property, payment purpose, currency (`LKR`), session ID, and status are stored in the payment record; ownership and booking eligibility are checked before checkout.
- `/payments/webhook` is permitted through Spring Security but requires a valid `Stripe-Signature` in `PaymentService`. The service handles checkout completion/expiry, failed intents, and refunds; completed payment state short-circuits repeated completion handling. No separate persisted Stripe event-ID ledger was found in the inspected implementation.
- Registration success and cancellation routes are `/registration-payment/success` and `/registration-payment?payment=cancelled`; booking success/cancel URLs are configured separately. The existing final-payment UI also exposes non-Stripe payment methods, so those paths are not evidence of Stripe test-mode checkout.
- The previous **10/10** registration Selenium tests and **13/13** `PaymentServiceTests` were run against the local mock/unit fixtures, not Stripe test mode. They are retained as local baseline results only and are not counted as current Stripe verification. No existing mock tests were repeated.

**Remaining blocker:** an authorized Stripe test-mode API secret and corresponding webhook setup must be provided through a secure test-only runtime configuration that does not change or bypass the guarded local E2E profile. Until then, registration, booking, and real provider webhook behavior remain **NOT TESTED**. Files changed for this verification: this report only.

## Stripe webhook delivery verification (2026-12-03)

### Outcome: NOT VERIFIED

The application receiver is `POST /api/payments/webhook` with the `Stripe-Signature` header. The only configured backend URL available for this run was the local E2E receiver at `http://127.0.0.1:8082/api/payments/webhook`; the E2E profile redirects Stripe SDK API calls to the loopback mock on port 8091 and enforces a local-only signing secret. No externally reachable Stripe test-mode webhook destination or `stripe listen --forward-to` setup could be confirmed in project configuration. Stripe API and webhook secrets remained absent from the environment and backend `.env`.

| Evidence | Actual Stripe test-mode delivery |
|---|---|
| Genuine events received | 0 |
| Registration event / account update | NOT VERIFIED |
| Booking payment event / payment update | NOT VERIFIED |
| Invalid-signature handling | NOT VERIFIED with Stripe; one local E2E endpoint probe using an intentionally invalid signature returned HTTP 400 |
| Duplicate event-ID delivery / idempotency | NOT VERIFIED with Stripe |
| Malformed and unsupported provider events | NOT VERIFIED with Stripe |
| Event-processing failure logs and secret redaction | NOT VERIFIED with Stripe |
| HTTP response returned to Stripe | None observed; no provider delivery occurred |
| Delivery timestamp | N/A — no provider event was delivered |

The existing local `PaymentServiceTests` cover a generated-HMAC registration completion, duplicate invocation, invalid signature, malformed payload, and unsupported event; these remain unit-test evidence only. They were not rerun for this request. The inspected webhook dispatch handles `checkout.session.completed`, `checkout.session.expired`, `payment_intent.payment_failed`, and `charge.refunded`; there is no persisted Stripe event-ID ledger in the inspected service. Booking completion logic is implemented, but no genuine provider event was received to verify it.

Logging observation: the dedicated `PaymentException` handler returns HTTP 400 without logging the handled exception. Unhandled exceptions are logged by the generic handler, but no real provider processing failure was generated, so failure logging and secret redaction remain unverified. No credentials were exposed and no payment or external webhook request was sent. **Files changed:** this report only. The exact blocker remains the absence of an authorized test-mode signing secret and configured provider-to-backend test webhook delivery path.
