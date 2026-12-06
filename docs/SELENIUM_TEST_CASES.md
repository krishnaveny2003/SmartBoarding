# Selenium Test Case Summary

`Actual result` records the last safe local run. Selenium is opt-in, so browser scenarios were not exercised in that run. A skipped case is not a pass.

| ID | Feature | Test scenario | Preconditions | Steps | Expected result | Actual result | Status |
| --- | --- | --- | --- | --- | --- | --- | --- |
| SB-E2E-001 | Student login | Student enters the student portal | E2E enabled; dedicated student account and isolated DB | Open login; sign in; wait for student dashboard | Student dashboard route loads | Skipped; E2E disabled in recorded run | Not run |
| SB-E2E-002 | Owner login | Owner enters the owner portal | E2E enabled; dedicated owner account and isolated DB | Open login; sign in; wait for owner dashboard | Owner dashboard route loads | Skipped; E2E disabled in recorded run | Not run |
| SB-E2E-003 | Admin login | Authorized admin enters admin portal | E2E enabled; authorized test admin and isolated DB | Open login; sign in; wait for admin dashboard | Admin dashboard route loads | Skipped; E2E disabled in recorded run | Not run |
| SB-E2E-004 | Student registration | Registration route loads | E2E enabled; frontend available | Open student registration route | Registration page is displayed | Skipped; E2E disabled in recorded run | Not run |
| SB-E2E-005 | Bed selection | Student selects an available bed | E2E enabled; student account; dedicated property, room and currently available bed | Sign in; open property; select the configured available bed | Selected accommodation shows the configured room and bed; no booking/payment is submitted | Skipped; E2E disabled in recorded run | Not run |
| SB-E2E-006 | Booking history | Student opens booking history | E2E enabled; student account | Sign in; open booking history | Booking history page loads | Skipped; E2E disabled in recorded run | Not run |
| SB-E2E-007 | Complaints | Student opens complaint tab | E2E enabled; student account | Sign in; open reviews/complaints; select complaint tab | Complaint tab is displayed | Skipped; E2E disabled in recorded run | Not run |
| SB-E2E-008 | Owner dashboard | Owner dashboard loads | E2E enabled; owner account | Sign in as owner | Owner dashboard route loads | Skipped; E2E disabled in recorded run | Not run |
| SB-E2E-009 | Room management | Owner opens property and room/bed management | E2E enabled; owner account and owned test property | Sign in; navigate to property/room management | Management pages load | Skipped; E2E disabled in recorded run | Not run |
| SB-E2E-010 | Payment history | Student opens payments without charging | E2E enabled; student account | Sign in; open payment history | Payment history page loads without starting a charge | Skipped; E2E disabled in recorded run | Not run |
| SB-E2E-011 | Reviews | Student opens review tab | E2E enabled; student account | Sign in; open reviews/complaints; select review tab | Review tab is displayed | Skipped; E2E disabled in recorded run | Not run |
| SB-E2E-012 | Favorites | Student favorites a property and sees it in favorites | E2E enabled; student account; property fixture; isolated DB | Sign in; open property; save to wishlist; open favorites | Property changes to saved state and appears in favorites | Skipped; E2E disabled in recorded run | Not run |
| SB-E2E-013 | Property details | Student opens configured property and room | E2E enabled; student account; active property and room fixture | Sign in; open property details; inspect configured room | Property details and configured room are displayed | Skipped; E2E disabled in recorded run | Not run |
| SB-E2E-014 | Property search | Student searches for the configured property | E2E enabled; student account; searchable property fixture | Sign in; search by configured keyword | Matching property is displayed | Skipped; E2E disabled in recorded run | Not run |
| SB-E2E-015 | Student dashboard | Student dashboard loads | E2E enabled; student account | Sign in as student | Student dashboard route loads | Skipped; E2E disabled in recorded run | Not run |
| SB-E2E-016 | Admin dashboard | Authorized admin opens admin dashboard | E2E enabled; authorized test admin | Sign in; open admin dashboard | Admin dashboard loads | Skipped; E2E disabled in recorded run | Not run |
| SB-E2E-017 | AI assistant | Empty prompt cannot be submitted | E2E enabled; student account | Sign in; open assistant; leave prompt empty | Send action remains disabled | Skipped; E2E disabled in recorded run | Not run |

## Manual or blocked scenarios

These scenarios are not represented as automated passes. Add controlled fixtures and provider mocks/sandboxes before automating them:

- Student registration validations, duplicate registration, OTP resend/expiry, and successful verification (requires a controlled test SMTP/OTP integration).
- Full booking request, backend availability transition, cancellation/expiry, concurrent booking, booking history state, and owner-side booking visibility.
- Stripe Checkout success, failure, cancellation, and duplicate payment prevention (Stripe test mode only).
- Room-specific photo upload/removal and proving room galleries do not share unintended images (isolated Supabase Storage bucket).
- Admin property approval/rejection, user activation/suspension, and complaint administration (authorized test admin and seeded records).
- Review eligibility/submission and complaint submission/ownership/response restrictions (eligible test booking and isolated records).
- Owner sees a notification after a student favorites the owner's property (dedicated student/owner/property fixture and verified notification workflow).
- AI answers based on actual property/room/bed data and provider-error behavior (mock Groq provider or isolated test key).
- Search/filter combinations, comparison, location/price/property/room filters, gender eligibility, and backend/frontend result consistency.

## Recorded suite results

On the current implementation, clean test compilation passed. The backend Maven suite reported 198 tests, with 0 failures and 0 errors; 181 passed and the 17 Selenium tests were skipped because browser E2E is disabled by default. This is not a successful Selenium run.
