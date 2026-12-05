package com.example.smartboarding.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verifyNoInteractions;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.smartboarding.booking.BookingRepository;
import com.example.smartboarding.booking.Booking;
import com.example.smartboarding.booking.BookingService;
import com.example.smartboarding.booking.BookingStatus;
import com.example.smartboarding.notification.NotificationService;
import com.example.smartboarding.notification.NotificationType;
import com.example.smartboarding.room.BedReservationService;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;
import com.stripe.model.checkout.Session;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTests {
	private static final String OWNER_ID = "507f1f77bcf86cd799439011";
	private static final String SESSION_ID = "cs_test_owner_registration";
	private static final String ATTEMPT_ID = "registration-attempt";
	private static final String WEBHOOK_SECRET = "whsec_test_configured";

	@Mock
	private PaymentRepository paymentRepository;

	@Mock
	private BookingRepository bookingRepository;

	@Mock
	private BookingService bookingService;

	@Mock
	private BedReservationService bedReservationService;

	@Mock
	private NotificationService notificationService;

	@Mock
	private UserRepository userRepository;

	@Mock
	private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

	@Test
	void confirmsOwnerRegistrationPaymentWithoutActivatingBeforeEmailVerification() {
		var owner = new User();
		owner.setId(OWNER_ID);
		owner.setEmail("owner@example.com");
		owner.setRole(UserRole.OWNER);
		owner.setStatus(UserStatus.PENDING_VERIFICATION);
		owner.setPaymentStatus(PaymentStatus.PENDING);

		var payment = new PaymentRecord();
		payment.setId(new ObjectId().toHexString());
		payment.setOwnerId(new ObjectId(OWNER_ID));
		payment.setAmount(new BigDecimal("250.00"));
		payment.setCurrency("LKR");
		payment.setPaymentStatus(PaymentStatus.PENDING);
		payment.setPaymentPurpose("Owner registration fee");
		payment.setStripeSessionId(SESSION_ID);
		payment.setStripeAttemptId(ATTEMPT_ID);

		var session = mock(Session.class);
		when(session.getId()).thenReturn(SESSION_ID);
		when(session.getMetadata()).thenReturn(Map.of(
				"registrationId", OWNER_ID,
				"registrationRole", "OWNER",
				"registrationAttemptId", ATTEMPT_ID));
		when(session.getAmountTotal()).thenReturn(25_000L);
		when(session.getCurrency()).thenReturn("lkr");
		when(session.getPaymentStatus()).thenReturn("paid");
		when(session.getPaymentIntent()).thenReturn("pi_test_owner_registration");

		when(paymentRepository.findByStripeSessionId(SESSION_ID)).thenReturn(Optional.of(payment));
		when(paymentRepository.save(any(PaymentRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));
		when(userRepository.findById(OWNER_ID)).thenReturn(Optional.of(owner));
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

		try (MockedStatic<Session> stripeSession = mockStatic(Session.class)) {
			stripeSession.when(() -> Session.retrieve(SESSION_ID)).thenReturn(session);

			var result = service().verifyRegistrationPayment(SESSION_ID);

			assertEquals("PAID", result.status());
			assertEquals("OWNER", result.registrationRole());
			assertEquals(owner.getEmail(), result.email());
			assertEquals(false, result.emailVerified());
			assertEquals(OWNER_ID, payment.getOwnerId().toHexString());
			assertEquals(null, payment.getStudentId());
			assertEquals(PaymentStatus.PAID, owner.getPaymentStatus());
			assertEquals(UserStatus.PENDING_VERIFICATION, owner.getStatus());
		}
	}

	@Test
	void studentRegistrationCheckoutIsRejected() {
		var student = new User();
		student.setEmail("student@example.com");
		student.setPassword("encoded-password");
		student.setRole(UserRole.STUDENT);
		when(userRepository.findByEmailIgnoreCase("student@example.com")).thenReturn(Optional.of(student));
		when(passwordEncoder.matches("password123", "encoded-password")).thenReturn(true);

		assertThrows(PaymentException.class,
				() -> service().createRegistrationCheckout("student@example.com", "password123"));
	}

	@Test
	void createsStripeCheckoutForOneHundredLkrHoldingFee() {
		var studentId = new ObjectId();
		var bookingId = new ObjectId();
		var booking = new Booking();
		booking.setId(bookingId.toHexString());
		booking.setStudentId(studentId);
		booking.setOwnerId(new ObjectId());
		booking.setPropertyId(new ObjectId());
		booking.setBookingStatus(BookingStatus.PENDING);
		booking.setTotalAmount(new BigDecimal("36000.00"));
		booking.setStudentName("Test Student");
		booking.setStudentEmail("student@example.com");
		booking.setPropertyName("Test Boarding");
		booking.setRoomNumber("101");
		booking.setOwnerName("Test Owner");
		var student = new User();
		student.setId(studentId.toHexString());
		student.setEmail("student@example.com");
		student.setRole(UserRole.STUDENT);
		var principal = new UserPrincipal(student);
		var session = mock(Session.class);
		when(session.getId()).thenReturn("cs_test_holding_fee");
		when(session.getUrl()).thenReturn("https://checkout.stripe.test/holding-fee");
		when(bookingRepository.findById(bookingId.toHexString())).thenReturn(Optional.of(booking));
		when(paymentRepository.findFirstByBookingIdAndPaymentPurposeOrderByCreatedAtDesc(
				eq(bookingId), eq("Booking Holding Fee"))).thenReturn(Optional.empty());
		when(paymentRepository.save(any(PaymentRecord.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		try (MockedStatic<Session> stripeSession = mockStatic(Session.class)) {
			stripeSession.when(() -> Session.create(any(com.stripe.param.checkout.SessionCreateParams.class)))
					.thenReturn(session);

			var result = service().createBookingHoldingFeeCheckout(bookingId.toHexString(), principal);

			assertEquals("https://checkout.stripe.test/holding-fee", result.checkoutUrl());
			assertEquals(new BigDecimal("200.00"), result.amount());
			var savedPayment = org.mockito.ArgumentCaptor.forClass(PaymentRecord.class);
			verify(paymentRepository).save(savedPayment.capture());
			assertEquals(new BigDecimal("200.00"), savedPayment.getValue().getAmount());
			assertEquals("Booking Holding Fee", savedPayment.getValue().getPaymentPurpose());
			var sessionParams = org.mockito.ArgumentCaptor.forClass(
					com.stripe.param.checkout.SessionCreateParams.class);
			stripeSession.verify(() -> Session.create(sessionParams.capture()));
			assertEquals(20_000L, sessionParams.getValue().getLineItems().get(0)
					.getPriceData().getUnitAmount());
			assertEquals(
					"http://localhost:5173/student/bookings?payment=holding_fee_success&session_id={CHECKOUT_SESSION_ID}",
					sessionParams.getValue().getSuccessUrl());
		}
	}

	@Test
	void verifiesSuccessfulHoldingFeeCheckoutAndUpdatesBookingWithoutWebhook() {
		var studentId = new ObjectId();
		var bookingId = new ObjectId();
		var propertyId = new ObjectId();
		var ownerId = new ObjectId();
		var roomId = new ObjectId();
		var booking = new Booking();
		booking.setId(bookingId.toHexString());
		booking.setStudentId(studentId);
		booking.setOwnerId(ownerId);
		booking.setPropertyId(propertyId);
		booking.setRoomId(roomId);
		booking.setBookingStatus(BookingStatus.PENDING);
		booking.setPropertyName("Test Boarding");
		booking.setRoomNumber("200");
		booking.setStudentName("Test Student");
		var payment = new PaymentRecord();
		payment.setId(new ObjectId().toHexString());
		payment.setBookingId(bookingId);
		payment.setStudentId(studentId);
		payment.setOwnerId(ownerId);
		payment.setPropertyId(propertyId);
		payment.setAmount(new BigDecimal("200.00"));
		payment.setPaymentStatus(PaymentStatus.PENDING);
		payment.setPaymentPurpose("Booking Holding Fee");
		payment.setStripeSessionId("cs_test_holding_fee_return");
		var student = new User();
		student.setId(studentId.toHexString());
		student.setRole(UserRole.STUDENT);
		var principal = new UserPrincipal(student);
		var session = mock(Session.class);
		when(session.getId()).thenReturn(payment.getStripeSessionId());
		when(session.getPaymentStatus()).thenReturn("paid");
		when(session.getAmountTotal()).thenReturn(20_000L);
		when(session.getCurrency()).thenReturn("lkr");
		when(session.getPaymentIntent()).thenReturn("pi_test_holding_fee");
		when(paymentRepository.findByStripeSessionId(payment.getStripeSessionId()))
				.thenReturn(Optional.of(payment));
		when(bookingRepository.findById(bookingId.toHexString())).thenReturn(Optional.of(booking));
		when(paymentRepository.save(any(PaymentRecord.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		when(bookingRepository.save(any(Booking.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		try (MockedStatic<Session> stripeSession = mockStatic(Session.class)) {
			stripeSession.when(() -> Session.retrieve(payment.getStripeSessionId())).thenReturn(session);

			var result = service().verifyBookingHoldingFeePayment(payment.getStripeSessionId(), principal);

			assertEquals("Paid", result.status());
			assertEquals(true, booking.isHoldingFeePaid());
			assertEquals("STRIPE-" + payment.getStripeSessionId(), booking.getHoldingFeeTransactionId());
			verify(bedReservationService).activate(roomId.toHexString(), bookingId.toHexString());
			verify(notificationService).create(
					eq(ownerId),
					eq(NotificationType.BOOKING_CREATED),
					eq("New booking request"),
					eq("Test Student requested 200 at Test Boarding"),
					eq(bookingId),
					eq(new ObjectId(payment.getId())));
			verify(notificationService).create(
					eq(studentId),
					eq(NotificationType.PAYMENT_SUCCESS),
					eq("Booking holding fee paid"),
					eq("Your Rs. 200 holding fee for Test Boarding was confirmed."),
					eq(bookingId),
					eq(new ObjectId(payment.getId())));
		}
	}

	@Test
	void retryingCompletedHoldingCheckoutSynchronizesPaymentInsteadOfReopeningIt() {
		var studentId = new ObjectId();
		var bookingId = new ObjectId();
		var propertyId = new ObjectId();
		var ownerId = new ObjectId();
		var roomId = new ObjectId();
		var booking = new Booking();
		booking.setId(bookingId.toHexString());
		booking.setStudentId(studentId);
		booking.setOwnerId(ownerId);
		booking.setPropertyId(propertyId);
		booking.setRoomId(roomId);
		booking.setBookingStatus(BookingStatus.PENDING);
		booking.setPropertyName("Test Boarding");
		booking.setRoomNumber("200");
		booking.setStudentName("Test Student");
		var payment = new PaymentRecord();
		payment.setId(new ObjectId().toHexString());
		payment.setBookingId(bookingId);
		payment.setStudentId(studentId);
		payment.setOwnerId(ownerId);
		payment.setPropertyId(propertyId);
		payment.setAmount(new BigDecimal("200.00"));
		payment.setPaymentStatus(PaymentStatus.PENDING);
		payment.setPaymentPurpose("Booking Holding Fee");
		payment.setStripeSessionId("cs_test_holding_fee_retry");
		var student = new User();
		student.setId(studentId.toHexString());
		student.setEmail("student@example.com");
		student.setRole(UserRole.STUDENT);
		var session = mock(Session.class);
		when(session.getId()).thenReturn(payment.getStripeSessionId());
		when(session.getPaymentStatus()).thenReturn("paid");
		when(session.getAmountTotal()).thenReturn(20_000L);
		when(session.getCurrency()).thenReturn("lkr");
		when(session.getPaymentIntent()).thenReturn("pi_test_holding_fee_retry");
		when(bookingRepository.findById(bookingId.toHexString())).thenReturn(Optional.of(booking));
		when(paymentRepository.findFirstByBookingIdAndPaymentPurposeOrderByCreatedAtDesc(
				bookingId, "Booking Holding Fee")).thenReturn(Optional.of(payment));
		when(paymentRepository.findByStripeSessionId(payment.getStripeSessionId()))
				.thenReturn(Optional.of(payment));
		when(paymentRepository.save(any(PaymentRecord.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		when(bookingRepository.save(any(Booking.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		try (MockedStatic<Session> stripeSession = mockStatic(Session.class)) {
			stripeSession.when(() -> Session.retrieve(payment.getStripeSessionId())).thenReturn(session);

			var result = service().createBookingHoldingFeeCheckout(
					bookingId.toHexString(), new UserPrincipal(student));

			assertEquals("Paid", result.status());
			assertEquals(null, result.checkoutUrl());
			assertEquals(true, booking.isHoldingFeePaid());
			assertEquals(PaymentStatus.PAID, payment.getPaymentStatus());
		}
	}

	@Test
	void createsFinalCheckoutForAcceptedBookingWithHoldingFeePaid() {
		var studentId = new ObjectId();
		var bookingId = new ObjectId();
		var booking = new Booking();
		booking.setId(bookingId.toHexString());
		booking.setStudentId(studentId);
		booking.setOwnerId(new ObjectId());
		booking.setPropertyId(new ObjectId());
		booking.setBookingStatus(BookingStatus.CONFIRMED);
		booking.setHoldingFeePaid(true);
		booking.setTotalAmount(new BigDecimal("36000.00"));
		booking.setStudentName("Test Student");
		booking.setStudentEmail("student@example.com");
		booking.setPropertyName("Test Boarding");
		booking.setRoomNumber("101");
		booking.setOwnerName("Test Owner");
		var student = new User();
		student.setId(studentId.toHexString());
		student.setEmail("student@example.com");
		student.setRole(UserRole.STUDENT);
		var principal = new UserPrincipal(student);
		var session = mock(Session.class);
		when(session.getId()).thenReturn("cs_test_final_payment");
		when(session.getUrl()).thenReturn("https://checkout.stripe.test/final-payment");
		when(bookingRepository.findById(bookingId.toHexString())).thenReturn(Optional.of(booking));
		when(paymentRepository.findFirstByBookingIdAndPaymentPurposeOrderByCreatedAtDesc(
				eq(bookingId), eq("First Month Rent & Security Deposit"))).thenReturn(Optional.empty());
		when(paymentRepository.save(any(PaymentRecord.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

		try (MockedStatic<Session> stripeSession = mockStatic(Session.class)) {
			stripeSession.when(() -> Session.create(any(com.stripe.param.checkout.SessionCreateParams.class)))
					.thenReturn(session);

			var result = service().createCheckout(bookingId.toHexString(), principal);

			assertEquals("https://checkout.stripe.test/final-payment", result.checkoutUrl());
			assertEquals(new BigDecimal("36000.00"), result.amount());
			var sessionParams = org.mockito.ArgumentCaptor.forClass(
					com.stripe.param.checkout.SessionCreateParams.class);
			stripeSession.verify(() -> Session.create(sessionParams.capture()));
			assertEquals(
					"http://localhost:5173/student/payments?payment=final_payment_success&session_id={CHECKOUT_SESSION_ID}",
					sessionParams.getValue().getSuccessUrl());
		}
	}

	@Test
	void verifiesCompletedFinalPaymentAndUpdatesBookingWithoutWebhook() {
		var studentId = new ObjectId();
		var bookingId = new ObjectId();
		var propertyId = new ObjectId();
		var booking = new Booking();
		booking.setId(bookingId.toHexString());
		booking.setStudentId(studentId);
		booking.setPropertyId(propertyId);
		booking.setBookingStatus(BookingStatus.CONFIRMED);
		booking.setHoldingFeePaid(true);
		booking.setTotalAmount(new BigDecimal("5000.00"));
		booking.setPropertyName("Test Boarding");
		var payment = new PaymentRecord();
		payment.setId(new ObjectId().toHexString());
		payment.setBookingId(bookingId);
		payment.setStudentId(studentId);
		payment.setPropertyId(propertyId);
		payment.setAmount(new BigDecimal("5000.00"));
		payment.setCurrency("LKR");
		payment.setPaymentStatus(PaymentStatus.PENDING);
		payment.setPaymentPurpose("First Month Rent & Security Deposit");
		payment.setStripeSessionId("cs_test_final_payment_return");
		var student = new User();
		student.setId(studentId.toHexString());
		student.setRole(UserRole.STUDENT);
		var session = mock(Session.class);
		when(session.getId()).thenReturn(payment.getStripeSessionId());
		when(session.getPaymentStatus()).thenReturn("paid");
		when(session.getAmountTotal()).thenReturn(500_000L);
		when(session.getCurrency()).thenReturn("lkr");
		when(session.getPaymentIntent()).thenReturn("pi_test_final_payment");
		when(bookingRepository.findById(bookingId.toHexString())).thenReturn(Optional.of(booking));
		when(paymentRepository.findFirstByBookingIdAndPaymentPurposeOrderByCreatedAtDesc(
				bookingId, "First Month Rent & Security Deposit")).thenReturn(Optional.of(payment));
		when(paymentRepository.findByStripeSessionId(payment.getStripeSessionId())).thenReturn(Optional.of(payment));
		when(paymentRepository.save(any(PaymentRecord.class))).thenAnswer(invocation -> invocation.getArgument(0));
		when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

		try (MockedStatic<Session> stripeSession = mockStatic(Session.class)) {
			stripeSession.when(() -> Session.retrieve(payment.getStripeSessionId())).thenReturn(session);

			var result = service().verifyBookingFinalPayment(bookingId.toHexString(), new UserPrincipal(student));

			assertEquals("Paid", result.status());
			assertEquals(PaymentStatus.PAID, payment.getPaymentStatus());
			assertEquals(com.example.smartboarding.booking.PaymentStatus.PAID, booking.getPaymentStatus());
			assertEquals("STRIPE-" + payment.getStripeSessionId(), booking.getTransactionId());
		}
	}

	@Test
	void paidStripePaymentResponseUsesStoredCheckoutAndUpdateTimeWhenReceiptFieldsAreMissing() {
		var studentId = new ObjectId();
		var paidAtFallback = Instant.parse("2026-11-27T03:30:00Z");
		var payment = new PaymentRecord();
		payment.setId(new ObjectId().toHexString());
		payment.setStudentId(studentId);
		payment.setStripeSessionId(SESSION_ID);
		payment.setPaymentStatus(PaymentStatus.PAID);
		payment.setUpdatedAt(paidAtFallback);
		when(paymentRepository.findById(payment.getId())).thenReturn(Optional.of(payment));

		var student = new User();
		student.setId(studentId.toHexString());
		student.setRole(UserRole.STUDENT);
		var response = service().receipt(payment.getId(), new UserPrincipal(student));

		assertEquals("STRIPE-" + SESSION_ID, response.transactionRef());
		assertEquals(paidAtFallback, response.paidAt());
	}

	@Test
	void unpaidPaymentCannotProduceAReceipt() {
		var studentId = new ObjectId();
		var payment = new PaymentRecord();
		payment.setId(new ObjectId().toHexString());
		payment.setStudentId(studentId);
		payment.setPaymentStatus(PaymentStatus.PENDING);
		when(paymentRepository.findById(payment.getId())).thenReturn(Optional.of(payment));

		var student = new User();
		student.setId(studentId.toHexString());
		student.setRole(UserRole.STUDENT);

		assertThrows(PaymentException.class,
				() -> service().receipt(payment.getId(), new UserPrincipal(student)));
	}

	@Test
	void invalidWebhookSignatureIsRejectedBeforePaymentRecordsAreRead() {
		assertThrows(PaymentException.class,
				() -> service().webhook("{\"id\":\"evt_invalid_signature\"}", "t=1,v1=invalid"));

		verifyNoInteractions(paymentRepository, bookingRepository, bookingService,
				bedReservationService, notificationService, userRepository);
	}

	@Test
	void malformedWebhookPayloadIsRejectedWithoutReadingPaymentRecords() throws Exception {
		var payload = "{not-valid-json";
		var signature = signatureHeader(payload);
		assertThrows(PaymentException.class, () -> service().webhook(payload, signature));
		verifyNoInteractions(paymentRepository, bookingRepository, bookingService,
				bedReservationService, notificationService, userRepository);
	}

	@Test
	void unsupportedWebhookEventIsAcknowledgedWithoutDispatch() throws Exception {
		var payload = """
				{
				  "id":"evt_test_unsupported",
				  "object":"event",
				  "type":"account.updated",
				  "data":{"object":{"id":"acct_test","object":"account"}}
				}
				""";
		var signature = signatureHeader(payload);
		assertEquals("Webhook processed", service().webhook(payload, signature));
		verifyNoInteractions(paymentRepository, bookingRepository, bookingService,
				bedReservationService, notificationService, userRepository);
	}

	@Test
	void signedRegistrationWebhookUpdatesOwnerAndIgnoresDuplicateDelivery() throws Exception {
		var owner = new User();
		owner.setId(OWNER_ID);
		owner.setEmail("owner@example.com");
		owner.setRole(UserRole.OWNER);
		owner.setStatus(UserStatus.PENDING_VERIFICATION);
		owner.setPaymentStatus(PaymentStatus.PENDING);

		var payment = new PaymentRecord();
		payment.setId(new ObjectId().toHexString());
		payment.setOwnerId(new ObjectId(OWNER_ID));
		payment.setAmount(new BigDecimal("250.00"));
		payment.setCurrency("LKR");
		payment.setPaymentStatus(PaymentStatus.PENDING);
		payment.setPaymentPurpose("Owner registration fee");
		payment.setStripeSessionId(SESSION_ID);
		payment.setStripeAttemptId(ATTEMPT_ID);

		when(paymentRepository.findByStripeSessionId(SESSION_ID)).thenReturn(Optional.of(payment));
		when(paymentRepository.save(any(PaymentRecord.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		when(userRepository.findById(OWNER_ID)).thenReturn(Optional.of(owner));
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

		var payload = """
				{
				  "id": "evt_test_registration_completed",
				  "object": "event",
				  "api_version": "2026-11-18.endive",
				  "type": "checkout.session.completed",
				  "data": {
				    "object": {
				      "id": "%s",
				      "object": "checkout.session",
				      "amount_total": 25000,
				      "currency": "lkr",
				      "payment_intent": "pi_test_owner_registration",
				      "payment_status": "paid",
				      "metadata": {
				        "registrationId": "%s",
				        "registrationRole": "OWNER",
				        "registrationAttemptId": "%s"
				      }
				    }
				  }
				}
				""".formatted(SESSION_ID, OWNER_ID, ATTEMPT_ID);
		var signature = signatureHeader(payload);

		assertEquals("Webhook processed", service().webhook(payload, signature));
		assertEquals(PaymentStatus.PAID, payment.getPaymentStatus());
		assertEquals(PaymentStatus.PAID, owner.getPaymentStatus());
		assertEquals(UserStatus.PENDING_VERIFICATION, owner.getStatus());
		assertEquals(java.util.List.of("STRIPE-" + SESSION_ID), owner.getPaymentHistory());

		assertEquals("Webhook processed", service().webhook(payload, signature));
		assertEquals(java.util.List.of("STRIPE-" + SESSION_ID), owner.getPaymentHistory());
		verify(paymentRepository, times(1)).save(any(PaymentRecord.class));
		verify(userRepository, times(1)).save(any(User.class));
	}

	private static String signatureHeader(String payload) throws Exception {
		var timestamp = Instant.now().getEpochSecond();
		var mac = Mac.getInstance("HmacSHA256");
		mac.init(new SecretKeySpec(WEBHOOK_SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
		var signedPayload = timestamp + "." + payload;
		var digest = mac.doFinal(signedPayload.getBytes(StandardCharsets.UTF_8));
		return "t=" + timestamp + ",v1=" + HexFormat.of().formatHex(digest);
	}

	private PaymentService service() {
		return new PaymentService(
				paymentRepository,
				bookingRepository,
				bookingService,
				bedReservationService,
				notificationService,
				userRepository,
				passwordEncoder,
				"sk_test_configured",
				WEBHOOK_SECRET,
				"http://localhost:5173/student/payments?payment=cancelled",
				"http://localhost:5173/student/bookings?payment=holding_fee_success&session_id={CHECKOUT_SESSION_ID}",
				"http://localhost:5173/student/payments?payment=final_payment_success&session_id={CHECKOUT_SESSION_ID}",
				"http://localhost:5173/registration-payment/success?session_id={CHECKOUT_SESSION_ID}",
				"http://localhost:5173/registration-payment?payment=cancelled");
	}
}
