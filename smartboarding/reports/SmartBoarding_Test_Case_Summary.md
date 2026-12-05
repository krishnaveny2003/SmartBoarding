# SmartBoarding Test Case Summary

**Source:** E2E test methods in `src/test/java/com/example/smartboarding/e2e/tests/` and the captured complete Selenium execution on 4 December 2026.  
**Result:** 98 methods, 98 passed, 0 failed, 0 errors, 0 skipped.

The table lists actual test methods from the current Surefire E2E test-case inventory. Test names are retained as source identifiers. Expected results summarize each method's stated scenario and assertions. “Passed” means the method completed without failure in the captured full Selenium execution.

| Test ID | Test Scenario | Expected Result | Actual Result | Status |
|---|---|---|---|---|
| E2E-001 | `AdminDashboardE2ETest#authorizedAdminCanOpenAdminDashboard` | Authorized administrator reaches the admin dashboard. | Dashboard access assertion passed. | PASS |
| E2E-002 | `AdminModerationE2ETest#verifiedActivePropertiesRemainVisibleToMaleAndFemaleStudents` | Eligible active properties remain discoverable for both student genders. | Discovery assertions passed. | PASS |
| E2E-003 | `AdminModerationE2ETest#hiddenPropertyDoesNotRemainPublic` | A hidden property is excluded from public discovery. | Visibility assertion passed. | PASS |
| E2E-004 | `AdminModerationE2ETest#adminCanViewPendingVerificationQueueAndEvidenceThroughUi` | Admin can view the pending verification queue and evidence. | UI assertions passed. | PASS |
| E2E-005 | `AdminModerationE2ETest#adminCanRejectPendingOwnerAndStatusPersists` | Rejection persists the expected owner status. | Status assertions passed. | PASS |
| E2E-006 | `AdminModerationE2ETest#adminCanApprovePendingOwnerAndAuditPersists` | Approval persists and creates the expected audit record. | Status and audit assertions passed. | PASS |
| E2E-007 | `AdminModerationE2ETest#unauthorizedUsersCannotAccessVerificationAdminActions` | Non-admin users are denied admin verification actions. | Authorization assertions passed. | PASS |
| E2E-008 | `AdminModerationE2ETest#unverifiedOwnerCannotActivateProperty` | An unverified owner cannot activate a property. | Activation restriction assertion passed. | PASS |
| E2E-009 | `AdminModerationE2ETest#adminCanViewAllPropertyModerationListings` | Admin can view property moderation listings. | Listing assertions passed. | PASS |
| E2E-010 | `AdminModerationE2ETest#genderCompatibilityIsEnforcedAtBookingWithoutDiscoveryHiding` | Gender eligibility is enforced at booking without hiding discovery results. | Discovery and booking assertions passed. | PASS |
| E2E-011 | `AdminModerationE2ETest#approvedOwnerCanActivateAndDeactivateProperty` | An approved owner can activate and deactivate an eligible property. | Lifecycle assertions passed. | PASS |
| E2E-012 | `AdminModerationE2ETest#rejectedOwnerPropertyDoesNotAppearInPublicDiscovery` | A rejected owner's property is absent from public discovery. | Visibility assertion passed. | PASS |
| E2E-013 | `AdminModerationE2ETest#adminCanChangeListingStatusWithoutChangingModerationOrOwnerVerification` | Listing status changes do not alter moderation or owner verification. | Status isolation assertions passed. | PASS |
| E2E-014 | `AdminPropertyApprovalE2ETest#onlyAdminsCanReadAndModerateProperties` | Only admins can read and moderate properties. | Authorization assertions passed. | PASS |
| E2E-015 | `AdminPropertyApprovalE2ETest#rejectionRequiresReasonAndPersistsReviewerAndAudit` | Rejection requires a reason and persists reviewer/audit data. | Validation and persistence assertions passed. | PASS |
| E2E-016 | `AdminPropertyApprovalE2ETest#adminCanInspectSubmittedPropertyAndOwnerEvidenceInUi` | Admin can inspect submitted property and owner evidence. | UI assertions passed. | PASS |
| E2E-017 | `AdminPropertyApprovalE2ETest#adminCanApproveAndRejectPropertiesInTheUi` | Admin can approve and reject properties through the UI. | UI decision assertions passed. | PASS |
| E2E-018 | `AdminPropertyApprovalE2ETest#discoveryShowsApprovedActivePropertiesToBothGendersOnly` | Discovery exposes eligible approved and active properties to both genders. | Discovery assertions passed. | PASS |
| E2E-019 | `AdminPropertyApprovalE2ETest#pendingActivePropertyCannotBeBookedThroughDirectApi` | A pending property cannot be booked through the direct API. | API authorization/business-rule assertion passed. | PASS |
| E2E-020 | `AdminPropertyApprovalE2ETest#pendingOwnerPropertyCanBeApprovedWithoutActivatingItOrVerifyingTheOwner` | Moderation approval does not implicitly activate the property or verify its owner. | State-separation assertions passed. | PASS |
| E2E-021 | `AdminPropertyApprovalE2ETest#adminListingSupportsModerationFiltersAndPropertyDetails` | Admin listing filters and property details behave as expected. | Listing and detail assertions passed. | PASS |
| E2E-022 | `AdminPropertyApprovalE2ETest#invalidAndMissingPropertyIdsReturnNotFound` | Invalid and missing property identifiers return not-found responses. | API assertions passed. | PASS |
| E2E-023 | `AiAssistantE2ETest#emptyAssistantQuestionCannotBeSubmitted` | The UI prevents submitting an empty assistant question. | UI validation assertion passed. | PASS |
| E2E-024 | `AiAssistantE2ETest#assistantReturnsDeterministicLocalMockResponseAndCleansUpConversation` | Assistant returns the configured local mock response and the test cleans up its conversation. | Response and cleanup assertions passed. | PASS |
| E2E-025 | `AiAssistantLifecycleE2ETest#acceptsMaximumMessageLengthAndRejectsOversize` | The maximum supported message is accepted and oversized input is rejected. | Boundary assertions passed. | PASS |
| E2E-026 | `AiAssistantLifecycleE2ETest#authenticatedStudentGetsResponseAndConversationIsStored` | An authenticated student receives a response and a conversation is stored. | Response and persistence assertions passed. | PASS |
| E2E-027 | `AiAssistantLifecycleE2ETest#repeatedMessagesShareHistoryAndRemainPrivate` | Repeated messages share conversation history without exposing it to another user. | History and privacy assertions passed. | PASS |
| E2E-028 | `AiAssistantLifecycleE2ETest#rejectsInvalidConversationIds` | Invalid conversation identifiers are rejected. | API validation assertions passed. | PASS |
| E2E-029 | `AiAssistantLifecycleE2ETest#uiDisplaysProviderFailureFallbackWithoutLeakingProviderDetails` | UI displays a safe provider-error fallback without provider details. | UI fallback assertions passed. | PASS |
| E2E-030 | `AiAssistantLifecycleE2ETest#malformedProviderResponseReturnsSafeFallback` | Malformed provider data produces a safe fallback. | Fallback assertion passed. | PASS |
| E2E-031 | `AiAssistantLifecycleE2ETest#providerTimeoutReturnsSafeFallback` | Provider timeout produces a safe fallback. | Fallback assertion passed. | PASS |
| E2E-032 | `AiAssistantLifecycleE2ETest#emptyChatStartsWithWelcomeAndPreventsEmptySubmission` | Empty chat shows the welcome state and blocks an empty submission. | UI assertions passed. | PASS |
| E2E-033 | `AiAssistantLifecycleE2ETest#assistantCannotCreateBookingsAndRequiresStudentAuthorization` | Assistant actions require student authorization and cannot create bookings. | Authorization/business-rule assertions passed. | PASS |
| E2E-034 | `AiAssistantLifecycleE2ETest#rejectsEmptyMissingAndMalformedRequests` | Empty, missing, and malformed requests are rejected. | Request validation assertions passed. | PASS |
| E2E-035 | `AiAssistantLifecycleE2ETest#uiShowsLoadingResponseAndRestoresHistoryAfterRefresh` | UI shows loading/response states and restores history after refresh. | UI lifecycle assertions passed. | PASS |
| E2E-036 | `AiAssistantLifecycleE2ETest#providerHttpFailureReturnsSafeFallback` | Provider HTTP failure produces a safe fallback. | Fallback assertion passed. | PASS |
| E2E-037 | `AiAssistantLifecycleE2ETest#recommendationsUseVerifiedActiveListingsAndRequestedGender` | Recommendations use eligible verified/active listings and the requested gender filter. | Recommendation assertions passed. | PASS |
| E2E-038 | `NotificationsE2ETest#studentCanViewNotificationsAndFilterUnreadWithoutChangingReadState` | Student can view notifications and filter unread items without changing read states. | Notification/filter/read-state assertions passed individually and in the full suite. | PASS |
| E2E-039 | `RoleLoginE2ETest#loginRequiresBothFields` | Login requires both email and password. | Validation assertion passed. | PASS |
| E2E-040 | `RoleLoginE2ETest#ownerCannotOpenAdminDashboard` | Owner is denied access to the admin dashboard. | Authorization assertion passed. | PASS |
| E2E-041 | `RoleLoginE2ETest#ownerCanLogInToOwnerPortal` | Owner can authenticate and reach the owner portal. | Login assertion passed. | PASS |
| E2E-042 | `RoleLoginE2ETest#ownerCanLogOut` | Owner can log out. | Logout assertion passed. | PASS |
| E2E-043 | `RoleLoginE2ETest#studentCanLogOutAndProtectedRoutesRequireAuthentication` | Student logout clears access and protected routes require authentication. | Session and route assertions passed. | PASS |
| E2E-044 | `RoleLoginE2ETest#authorizedAdminCanLogInToAdminPortal` | Authorized administrator can authenticate to the admin portal. | Login assertion passed. | PASS |
| E2E-045 | `RoleLoginE2ETest#studentCanLogInToStudentPortal` | Student can authenticate and reach the student portal. | Login assertion passed. | PASS |
| E2E-046 | `RoleLoginE2ETest#invalidCredentialsShowAnError` | Invalid credentials produce a visible login error. | Error-state assertion passed. | PASS |
| E2E-047 | `RoleLoginE2ETest#studentCannotOpenAdminDashboard` | Student is denied access to the admin dashboard. | Authorization assertion passed. | PASS |
| E2E-048 | `RoleLoginE2ETest#adminCanLogOut` | Administrator can log out. | Logout assertion passed. | PASS |
| E2E-049 | `StudentRegistrationPageE2ETest#studentRegistrationRouteLoads` | Student registration route loads. | Route assertion passed. | PASS |
| E2E-050 | `BedSelectionE2ETest#studentCanSelectAnActuallyAvailableBedWithoutSubmittingBooking` | Student can select an actually available bed without submitting a booking. | Availability and selection assertions passed. | PASS |
| E2E-051 | `BookingPageE2ETest#bookingOneBedDoesNotMarkEveryBedInRoomBooked` | Booking one bed does not mark every bed in the room as booked. | Bed-state assertions passed. | PASS |
| E2E-052 | `BookingPageE2ETest#otherAvailableBedsRemainAvailable` | Other available beds remain available after a booking. | Availability assertion passed. | PASS |
| E2E-053 | `BookingPageE2ETest#studentCannotBookUnavailableBed` | Student cannot book an unavailable bed. | API/business-rule assertion passed. | PASS |
| E2E-054 | `BookingPageE2ETest#ownerCanRejectBookingRequestAndStatusUpdates` | Owner can reject a booking request and the status updates. | Owner action and status assertions passed. | PASS |
| E2E-055 | `BookingPageE2ETest#studentCannotBookGenderIncompatibleProperty` | Student cannot book a gender-incompatible property. | Booking restriction assertion passed. | PASS |
| E2E-056 | `BookingPageE2ETest#studentCanViewAvailableBedsThroughApiAndUi` | Available-bed state is consistent through API and UI. | API/UI assertions passed. | PASS |
| E2E-057 | `BookingPageE2ETest#bookingConfirmationIsDisplayedAfterMockHoldingFeePayment` | UI confirms booking after the local mock holding-fee flow. | Mock checkout and confirmation assertions passed. | PASS |
| E2E-058 | `BookingPageE2ETest#studentCanSubmitValidBooking` | Valid student booking submission is accepted. | Booking submission assertion passed. | PASS |
| E2E-059 | `BookingPageE2ETest#studentCanOpenBookingHistory` | Student can open booking history. | Route/content assertion passed. | PASS |
| E2E-060 | `BookingPageE2ETest#ownerCanViewAndAcceptBookingRequest` | Owner can view and accept a booking request. | Owner action assertion passed. | PASS |
| E2E-061 | `BookingPageE2ETest#bookingAppearsInStudentHistory` | A created booking appears in student history. | History assertion passed. | PASS |
| E2E-062 | `ComplaintPageE2ETest#studentCanOpenComplaintTab` | Student can open the complaint tab. | Route/tab assertion passed. | PASS |
| E2E-063 | `NotificationLifecycleE2ETest#studentCanViewHistoryAndMarkNotificationsReadInUiAndApi` | Student can view notification history and mark notifications read through UI/API. | UI and API assertions passed. | PASS |
| E2E-064 | `NotificationLifecycleE2ETest#paidBookingNotifiesOwnerAndStudentOnlyAfterPaymentAndDoesNotDuplicateOnRetry` | Payment triggers the expected notifications once; retry does not duplicate them. | Trigger and duplicate-safety assertions passed. | PASS |
| E2E-065 | `NotificationLifecycleE2ETest#ownerRejectingPaidBookingNotifiesStudent` | Owner rejection generates a student notification. | Notification assertion passed in the latest full run. | PASS |
| E2E-066 | `NotificationLifecycleE2ETest#studentNotificationPageShowsEmptyState` | Empty notification list shows the empty state. | UI assertion passed. | PASS |
| E2E-067 | `NotificationLifecycleE2ETest#notificationsArePrivateToTheirStudentAndRequireAuthentication` | Notifications are private and require authentication. | Privacy and authentication assertions passed. | PASS |
| E2E-068 | `NotificationLifecycleE2ETest#ownerAcceptingPaidBookingNotifiesStudent` | Owner acceptance generates a student notification. | Notification assertion passed in the latest full run. | PASS |
| E2E-069 | `OwnerDashboardE2ETest#ownerCanOpenOwnerDashboard` | Owner can open the owner dashboard. | Dashboard assertion passed. | PASS |
| E2E-070 | `RoomManagementE2ETest#ownerCanOpenPropertyAndBedManagementPages` | Owner can open property and bed management pages. | Page navigation assertions passed. | PASS |
| E2E-071 | `PaymentPageE2ETest#studentCanOpenPaymentHistoryWithoutStartingACharge` | Student can open payment history without initiating a charge. | History/no-charge assertions passed. | PASS |
| E2E-072 | `RegistrationPaymentE2ETest#pendingSuccessPageShowsPendingPaymentUi` | Pending payment renders the pending state on the success page. | UI assertion passed. | PASS |
| E2E-073 | `RegistrationPaymentE2ETest#invalidAndUnknownSessionIdsAreRejected` | Invalid and unknown session identifiers are rejected. | API assertions passed. | PASS |
| E2E-074 | `RegistrationPaymentE2ETest#duplicatePaidStatusProcessingDoesNotChangeFinalStatus` | Repeated paid-status processing leaves final status unchanged. | Duplicate-safety assertions passed. | PASS |
| E2E-075 | `RegistrationPaymentE2ETest#registrationCheckoutSessionCreationSucceedsThroughUi` | Registration checkout reaches the loopback Stripe mock through the UI. | Checkout URL and UI assertions passed. | PASS |
| E2E-076 | `RegistrationPaymentE2ETest#repeatedStatusRequestsRemainDuplicateSafe` | Repeated status requests remain consistent and do not duplicate payment state. | Status/reference assertions passed. | PASS |
| E2E-077 | `RegistrationPaymentE2ETest#expiredSessionIsReportedAsCancelled` | Cancelled/expired-session path is represented as cancelled. | Local mock status assertions passed; real provider expiry was not exercised. | PASS |
| E2E-078 | `RegistrationPaymentE2ETest#missingSessionReferenceShowsUiError` | Missing session reference displays a UI error. | UI assertion passed. | PASS |
| E2E-079 | `RegistrationPaymentE2ETest#failedPaymentUpdatesDisposableOwnerStatus` | Mock failed payment updates the disposable owner's payment state. | Status/UI assertions passed. | PASS |
| E2E-080 | `RegistrationPaymentE2ETest#cancelledCheckoutKeepsRegistrationPending` | Cancelled checkout leaves registration pending. | Status/UI assertions passed. | PASS |
| E2E-081 | `RegistrationPaymentE2ETest#successfulCheckoutStatusAndUiConfirmation` | Mock successful checkout updates status and shows confirmation. | Status/UI assertions passed. | PASS |
| E2E-082 | `ReviewComplaintE2ETest#studentCanCreateAndViewOwnComplaintThroughUi` | Student can create and view their own complaint. | UI assertions passed. | PASS |
| E2E-083 | `ReviewComplaintE2ETest#studentCanViewRelevantReviews` | Student can view relevant property reviews. | Review display assertions passed. | PASS |
| E2E-084 | `ReviewComplaintE2ETest#eligibleStudentCanSubmitAndViewReviewThroughUi` | Eligible student can submit and view a review. | UI/API assertions passed. | PASS |
| E2E-085 | `ReviewComplaintE2ETest#studentCannotDirectlyModifyComplaintStatus` | Student cannot directly modify complaint status. | Authorization assertion passed. | PASS |
| E2E-086 | `ReviewComplaintE2ETest#invalidComplaintDataAndOwnerAuthorizationAreRejected` | Invalid complaint data and unauthorized owner actions are rejected. | Validation/authorization assertions passed. | PASS |
| E2E-087 | `ReviewComplaintE2ETest#duplicateReviewsAndInvalidRatingsAreRejected` | Duplicate reviews and invalid ratings are rejected. | Validation assertions passed. | PASS |
| E2E-088 | `ReviewComplaintE2ETest#adminCanResolveComplaintAndStudentSeesUpdate` | Admin can resolve a complaint and the student sees the update. | Admin/student assertions passed. | PASS |
| E2E-089 | `ReviewComplaintE2ETest#studentCannotViewAnotherStudentsComplaintAndOwnerCannotChangeStatus` | Student cannot view another student's complaint; owner cannot change its status. | Privacy/authorization assertions passed. | PASS |
| E2E-090 | `ReviewComplaintE2ETest#unauthorizedStudentCannotModifyAnotherStudentsReview` | Student cannot modify another student's review. | Authorization assertion passed. | PASS |
| E2E-091 | `ReviewComplaintE2ETest#studentCannotReviewWithoutEligibleBooking` | Student without an eligible booking cannot submit a review. | Eligibility assertion passed. | PASS |
| E2E-092 | `ReviewPageE2ETest#studentCanOpenReviewTab` | Student can open the review tab. | Tab assertion passed. | PASS |
| E2E-093 | `FavoriteE2ETest#studentCanFavoriteAPropertyAndSeeItInFavorites` | Student can favorite a property and see it in favorites. | Favorite UI/data assertions passed. | PASS |
| E2E-094 | `PropertyDetailsE2ETest#studentCanInspectConfiguredPropertyAndRoom` | Student can inspect the configured property and room. | Detail assertions passed. | PASS |
| E2E-095 | `PropertySearchE2ETest#maximumPriceFilterShowsEmptyStateAndCanBeCleared` | Maximum-price filter shows the expected empty state and can be cleared. | Filter assertions passed. | PASS |
| E2E-096 | `PropertySearchE2ETest#studentFindsConfiguredTestPropertyBySearchKeyword` | Student finds the configured test property by keyword. | Search assertions passed. | PASS |
| E2E-097 | `PropertySearchE2ETest#studentCanFilterPropertyGenderAndClearFilters` | Student can apply a gender filter and clear filters. | Filter assertions passed. | PASS |
| E2E-098 | `StudentDashboardE2ETest#studentDashboardOpensAfterAuthentication` | Authenticated student can open the student dashboard. | Dashboard assertion passed. | PASS |

## Environment Configuration Tests

These are separate environment checks; two overlap with the full Maven run's `TestConfigTest` results.

| Test ID | Test Scenario | Expected Result | Actual Result | Status |
|---|---|---|---|---|
| ENV-01 | `TestConfigTest#readsRequiredEnvironmentValue` | Required value is returned from the supplied environment lookup. | Synthetic value returned. | PASS |
| ENV-02 | `TestConfigTest#reportsMissingEnvironmentValueWithSetupInstructions` | Missing variable produces an actionable same-session error. | Variable name and setup guidance assertions passed. | PASS |
| ENV-03 | `TestDataFactoryEnvironmentTest#readsStudentOwnerAndAdminAccountsFromSurefireEnvironment` | Student, owner, and admin account getters read all six synthetic values in the Surefire JVM. | All assertions passed; no values were printed. | PASS |

The PowerShell loader check additionally verified the six account variables were present in the current process without printing their contents.
