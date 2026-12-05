package com.example.smartboarding.payment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.example.smartboarding.booking.Booking;
import com.example.smartboarding.booking.BookingException;
import com.example.smartboarding.booking.BookingNotFoundException;
import com.example.smartboarding.booking.BookingRepository;
import com.example.smartboarding.booking.BookingService;
import com.example.smartboarding.booking.BookingStatus;
import com.example.smartboarding.notification.NotificationService;
import com.example.smartboarding.notification.NotificationType;
import com.example.smartboarding.payment.dto.CheckoutResponse;
import com.example.smartboarding.payment.dto.PaymentResponse;
import com.example.smartboarding.payment.dto.RegistrationPaymentStatusResponse;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.room.BedReservationService;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.stripe.Stripe;
import com.stripe.exception.SignatureVerificationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Event;
import com.stripe.model.checkout.Session;
import com.stripe.net.Webhook;
import com.stripe.param.checkout.SessionCreateParams;

@Service
public class PaymentService {
	private static final String STUDENT_REGISTRATION_PAYMENT_PURPOSE = "Student registration fee";
	private static final String OWNER_REGISTRATION_PAYMENT_PURPOSE = "Owner registration fee";
	private static final String BOOKING_HOLDING_FEE_PURPOSE = "Booking Holding Fee";
	private static final String BOOKING_FINAL_PAYMENT_PURPOSE = "First Month Rent & Security Deposit";
	private static final BigDecimal REGISTRATION_FEE = new BigDecimal("250.00");
	private static final long REGISTRATION_FEE_MINOR_UNITS = 25_000L;
	private static final BigDecimal BOOKING_HOLDING_FEE = new BigDecimal("200.00");

	private final PaymentRepository paymentRepository;
	private final BookingRepository bookingRepository;
	private final BookingService bookingService;
	private final BedReservationService bedReservationService;
	private final NotificationService notificationService;
	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;
	private final String stripeSecretKey;
	private final String webhookSecret;
	private final String cancelUrl;
	private final String bookingSuccessUrl;
	private final String bookingFinalSuccessUrl;
	private final String registrationSuccessUrl;
	private final String registrationCancelUrl;

	public PaymentService(
			PaymentRepository paymentRepository,
			BookingRepository bookingRepository,
			BookingService bookingService,
			BedReservationService bedReservationService,
			NotificationService notificationService,
			UserRepository userRepository,
			PasswordEncoder passwordEncoder,
			@Value("${STRIPE_SECRET_KEY:${stripe.secret-key:}}") String stripeSecretKey,
			@Value("${STRIPE_WEBHOOK_SECRET:${stripe.webhook-secret:}}") String webhookSecret,
			@Value("${STRIPE_CANCEL_URL:${stripe.cancel-url:http://localhost:5173/student/payments?payment=cancelled}}") String cancelUrl,
			@Value("${STRIPE_BOOKING_SUCCESS_URL:${stripe.booking-success-url:http://localhost:5173/student/bookings?payment=holding_fee_success&session_id={CHECKOUT_SESSION_ID}}}")
			String bookingSuccessUrl,
			@Value("${STRIPE_BOOKING_FINAL_SUCCESS_URL:${stripe.booking-final-success-url:http://localhost:5173/student/payments?payment=final_payment_success&session_id={CHECKOUT_SESSION_ID}}}")
			String bookingFinalSuccessUrl,
			@Value("${STRIPE_REGISTRATION_SUCCESS_URL:http://localhost:5173/registration-payment/success?session_id={CHECKOUT_SESSION_ID}}")
			String registrationSuccessUrl,
			@Value("${STRIPE_REGISTRATION_CANCEL_URL:http://localhost:5173/registration-payment?payment=cancelled}")
			String registrationCancelUrl) {
		this.paymentRepository = paymentRepository;
		this.bookingRepository = bookingRepository;
		this.bookingService = bookingService;
		this.bedReservationService = bedReservationService;
		this.notificationService = notificationService;
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.stripeSecretKey = stripeSecretKey;
		this.webhookSecret = webhookSecret;
		this.cancelUrl = cancelUrl;
		this.bookingSuccessUrl = bookingSuccessUrl;
		this.bookingFinalSuccessUrl = bookingFinalSuccessUrl;
		this.registrationSuccessUrl = registrationSuccessUrl;
		this.registrationCancelUrl = registrationCancelUrl;
	}

	public CheckoutResponse createRegistrationCheckout(String email, String password) {
		var user = userRepository.findByEmailIgnoreCase(email.trim()).orElse(null);
		if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
			throw new PaymentException("Registration credentials are invalid.");
		}
		if (user.getRole() == UserRole.STUDENT) {
			throw new PaymentException("Student registration does not require a fee. Verify your email to sign in.");
		}
		if (user.getRole() != UserRole.OWNER) {
			throw new PaymentException("Registration credentials are invalid.");
		}
		if (user.getPaymentStatus() == PaymentStatus.PAID || user.getStatus() == UserStatus.ACTIVE) {
			throw new PaymentException("Registration payment is already complete. Please sign in.");
		}
		var isStudent = user.getRole() == UserRole.STUDENT;
		var isOwner = user.getRole() == UserRole.OWNER;
		if (isStudent && (!user.isEmailVerified() || user.getStatus() != UserStatus.PENDING_PAYMENT)) {
			throw new PaymentException("Verify your email before paying the student registration fee.");
		}
		if (isOwner && user.getStatus() != UserStatus.PENDING_VERIFICATION
				&& user.getStatus() != UserStatus.PENDING_PAYMENT) {
			throw new PaymentException("Owner registration payment is not available for this account.");
		}
		if (stripeSecretKey == null || stripeSecretKey.isBlank()) {
			throw new PaymentException("Stripe is not configured.");
		}

		Stripe.apiKey = stripeSecretKey;
		var studentId = new ObjectId(user.getId());
		var paymentPurpose = isOwner
				? OWNER_REGISTRATION_PAYMENT_PURPOSE : STUDENT_REGISTRATION_PAYMENT_PURPOSE;
		var existing = isOwner
				? paymentRepository.findFirstByOwnerIdAndPaymentPurposeOrderByCreatedAtDesc(studentId, paymentPurpose)
				: paymentRepository.findFirstByStudentIdAndPaymentPurposeOrderByCreatedAtDesc(studentId, paymentPurpose);
		if (existing.isPresent()) {
			var payment = existing.get();
			if (payment.getPaymentStatus() == PaymentStatus.PAID) {
				throw new PaymentException("Registration payment is already complete. Please sign in.");
			}
			if (payment.getPaymentStatus() == PaymentStatus.PENDING
					&& payment.getStripeSessionId() != null) {
				try {
					var session = Session.retrieve(payment.getStripeSessionId());
					if ("open".equalsIgnoreCase(session.getStatus())) {
						return registrationCheckoutResponse(payment);
					}
					if ("paid".equalsIgnoreCase(session.getPaymentStatus())) {
						handleCheckoutCompleted(session);
						throw new PaymentException("Registration payment is already complete. Please sign in.");
					}
					payment.setPaymentStatus(PaymentStatus.CANCELLED);
					payment.setUpdatedAt(Instant.now());
					paymentRepository.save(payment);
				} catch (StripeException exception) {
					throw new PaymentException("The existing Stripe checkout session could not be verified.");
				}
			}
		}

		var attemptId = UUID.randomUUID().toString();
		try {
			var params = SessionCreateParams.builder()
					.setMode(SessionCreateParams.Mode.PAYMENT)
					.setSuccessUrl(registrationSuccessUrl)
					.setCancelUrl(registrationCancelUrl)
					.setCustomerEmail(user.getEmail())
					.putMetadata("purpose", isOwner ? "owner_registration" : "student_registration")
					.putMetadata("registrationId", user.getId())
					.putMetadata("registrationRole", user.getRole().name())
					.putMetadata("registrationAttemptId", attemptId)
					.setPaymentIntentData(SessionCreateParams.PaymentIntentData.builder()
							.putMetadata("purpose", isOwner ? "owner_registration" : "student_registration")
							.putMetadata("registrationId", user.getId())
							.putMetadata("registrationRole", user.getRole().name())
							.putMetadata("registrationAttemptId", attemptId)
							.build())
					.addLineItem(SessionCreateParams.LineItem.builder()
							.setQuantity(1L)
							.setPriceData(SessionCreateParams.LineItem.PriceData.builder()
									.setCurrency("lkr")
									.setUnitAmount(REGISTRATION_FEE_MINOR_UNITS)
									.setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
											.setName(isOwner ? "Owner registration fee" : "Student registration fee")
											.build())
									.build())
							.build())
					.build();
			var session = Session.create(params);
			var payment = existing.orElseGet(PaymentRecord::new);
			payment.setBookingId(null);
			payment.setStudentId(isStudent ? studentId : null);
			payment.setPropertyId(null);
			payment.setOwnerId(isOwner ? studentId : null);
			payment.setAmount(REGISTRATION_FEE);
			payment.setCurrency("LKR");
			payment.setPaymentStatus(PaymentStatus.PENDING);
			payment.setStripeSessionId(session.getId());
			payment.setStripeAttemptId(attemptId);
			payment.setStripePaymentIntentId(null);
			payment.setPaymentPurpose(paymentPurpose);
			payment.setPaymentMethod("Stripe Checkout");
			payment.setCheckoutUrl(session.getUrl());
			payment.setStudentName(isStudent ? user.getFullName() : null);
			payment.setPropertyName(isOwner ? "Owner registration" : "Student registration");
			payment.setRoomNumber(null);
			payment.setOwnerName(isOwner ? user.getFullName() : null);
			payment.setCreatedAt(payment.getCreatedAt() == null ? Instant.now() : payment.getCreatedAt());
			payment.setUpdatedAt(Instant.now());
			var saved = paymentRepository.save(payment);
			user.setPaymentStatus(PaymentStatus.PENDING);
			user.setUpdatedAt(Instant.now());
			userRepository.save(user);
			return registrationCheckoutResponse(saved);
		} catch (StripeException exception) {
			throw new PaymentException("Stripe registration checkout could not be created.");
		}
	}

	private static CheckoutResponse registrationCheckoutResponse(PaymentRecord payment) {
		return new CheckoutResponse(
				payment.getId(),
				payment.getCheckoutUrl(),
				payment.getPaymentStatus().name(),
				null,
				REGISTRATION_FEE,
				"LKR");
	}

	public CheckoutResponse createBookingHoldingFeeCheckout(String bookingId, UserPrincipal principal) {
		var studentId = requireStudent(principal);
		var booking = findBooking(bookingId);
		if (!studentId.equals(booking.getStudentId())) {
			throw new PaymentException("This booking does not belong to the authenticated student.");
		}
		if (booking.getBookingStatus() != BookingStatus.PENDING) {
			throw new PaymentException("The booking holding fee is only available for pending bookings.");
		}
		if (booking.isHoldingFeePaid()) {
			throw new PaymentException("The booking holding fee has already been paid.");
		}

		var bookingObjectId = new ObjectId(bookingId);
		var existing = paymentRepository.findFirstByBookingIdAndPaymentPurposeOrderByCreatedAtDesc(
				bookingObjectId, BOOKING_HOLDING_FEE_PURPOSE);
		if (existing.isPresent() && existing.get().getStripeSessionId() != null
				&& existing.get().getPaymentStatus() == PaymentStatus.PENDING) {
			if (stripeSecretKey == null || stripeSecretKey.isBlank()) {
				throw new PaymentException("Stripe is not configured.");
			}
			Stripe.apiKey = stripeSecretKey;
			try {
				var existingSession = Session.retrieve(existing.get().getStripeSessionId());
				if ("paid".equalsIgnoreCase(existingSession.getPaymentStatus())) {
					handleCheckoutCompleted(existingSession);
					return new CheckoutResponse(
							existing.get().getId(), null, "Paid", bookingId, BOOKING_HOLDING_FEE, "LKR");
				}
				if ("open".equalsIgnoreCase(existingSession.getStatus())) {
					return new CheckoutResponse(
							existing.get().getId(),
							existing.get().getCheckoutUrl(),
							"Pending",
							bookingId,
							BOOKING_HOLDING_FEE,
							"LKR");
				}
				if ("expired".equalsIgnoreCase(existingSession.getStatus())) {
					markSessionCancelled(existingSession.getId());
					return new CheckoutResponse(
							existing.get().getId(), null, "Cancelled", bookingId, BOOKING_HOLDING_FEE, "LKR");
				}
				return new CheckoutResponse(
						existing.get().getId(), null, "Processing", bookingId, BOOKING_HOLDING_FEE, "LKR");
			} catch (StripeException exception) {
				throw new PaymentException("The existing Stripe holding-fee checkout could not be verified.");
			}
		}
		if (stripeSecretKey == null || stripeSecretKey.isBlank()) {
			throw new PaymentException("Stripe is not configured.");
		}

		Stripe.apiKey = stripeSecretKey;
		try {
			var params = SessionCreateParams.builder()
					.setMode(SessionCreateParams.Mode.PAYMENT)
					.setExpiresAt(booking.getReservationExpiresAt() == null
							? null : booking.getReservationExpiresAt().getEpochSecond())
					.setSuccessUrl(bookingSuccessUrl)
					.setCancelUrl(cancelUrl)
					.setCustomerEmail(principal.getUser().getEmail())
					.putMetadata("bookingId", bookingId)
					.putMetadata("studentId", studentId.toHexString())
					.putMetadata("purpose", BOOKING_HOLDING_FEE_PURPOSE)
					.addLineItem(SessionCreateParams.LineItem.builder()
							.setQuantity(1L)
							.setPriceData(SessionCreateParams.LineItem.PriceData.builder()
									.setCurrency("lkr")
									.setUnitAmount(BOOKING_HOLDING_FEE.movePointRight(2).longValueExact())
									.setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
											.setName("Booking reservation holding fee")
											.build())
									.build())
							.build())
					.build();
			var session = Session.create(params);
			var payment = existing.orElseGet(PaymentRecord::new);
			payment.setBookingId(bookingObjectId);
			payment.setStudentId(studentId);
			payment.setPropertyId(booking.getPropertyId());
			payment.setOwnerId(booking.getOwnerId());
			payment.setAmount(BOOKING_HOLDING_FEE);
			payment.setCurrency("LKR");
			payment.setPaymentStatus(PaymentStatus.PENDING);
			payment.setStripeSessionId(session.getId());
			payment.setStripePaymentIntentId(null);
			payment.setTransactionRef(null);
			payment.setReceiptNumber(null);
			payment.setPaymentPurpose(BOOKING_HOLDING_FEE_PURPOSE);
			payment.setPaymentMethod("Stripe Checkout");
			payment.setCheckoutUrl(session.getUrl());
			payment.setStudentName(booking.getStudentName());
			payment.setPropertyName(booking.getPropertyName());
			payment.setRoomNumber(booking.getRoomNumber());
			payment.setOwnerName(booking.getOwnerName());
			payment.setCreatedAt(payment.getCreatedAt() == null ? Instant.now() : payment.getCreatedAt());
			payment.setUpdatedAt(Instant.now());
			var saved = paymentRepository.save(payment);
			return new CheckoutResponse(
					saved.getId(),
					session.getUrl(),
					"Pending",
					bookingId,
					BOOKING_HOLDING_FEE,
					"LKR");
		} catch (StripeException exception) {
			throw new PaymentException(stripeCheckoutFailure(exception));
		}
	}

	public PaymentResponse verifyBookingHoldingFeePayment(String sessionId, UserPrincipal principal) {
		var studentId = requireStudent(principal);
		var payment = paymentRepository.findByStripeSessionId(sessionId)
				.orElseThrow(PaymentNotFoundException::new);
		if (!isBookingHoldingFee(payment)
				|| payment.getStudentId() == null
				|| !studentId.equals(payment.getStudentId())) {
			throw new PaymentNotFoundException();
		}

		if (payment.getPaymentStatus() != PaymentStatus.PAID) {
			if (stripeSecretKey == null || stripeSecretKey.isBlank()) {
				throw new PaymentException("Stripe is not configured.");
			}
			Stripe.apiKey = stripeSecretKey;
			try {
				var session = Session.retrieve(sessionId);
				if ("paid".equalsIgnoreCase(session.getPaymentStatus())) {
					handleCheckoutCompleted(session);
				} else if ("expired".equalsIgnoreCase(session.getStatus())) {
					markSessionCancelled(sessionId);
				} else if ("failed".equalsIgnoreCase(session.getPaymentStatus())) {
					payment.setPaymentStatus(PaymentStatus.FAILED);
					payment.setUpdatedAt(Instant.now());
					paymentRepository.save(payment);
					var linkedAccountId = payment.getOwnerId() != null
							? payment.getOwnerId() : payment.getStudentId();
					if (linkedAccountId != null) {
						userRepository.findById(linkedAccountId.toHexString()).ifPresent(user -> {
							user.setPaymentStatus(PaymentStatus.FAILED);
							user.setUpdatedAt(Instant.now());
							userRepository.save(user);
						});
					}
				}
			} catch (StripeException exception) {
				throw new PaymentException("Stripe holding-fee payment status could not be verified.");
			}
		}

		var refreshed = paymentRepository.findByStripeSessionId(sessionId)
				.orElseThrow(PaymentNotFoundException::new);
		return toResponse(refreshed);
	}

	public CheckoutResponse createCheckout(String bookingId, UserPrincipal principal) {
		var studentId = requireStudent(principal);
		var booking = findBooking(bookingId);
		if (!studentId.equals(booking.getStudentId())) {
			throw new PaymentException("This booking does not belong to the authenticated student.");
		}
		if (booking.getBookingStatus() != BookingStatus.CONFIRMED || !booking.isHoldingFeePaid()) {
			throw new PaymentException("The owner must accept the booking and the holding fee must be paid first.");
		}
		if (booking.getPaymentStatus() == com.example.smartboarding.booking.PaymentStatus.PAID) {
			throw new PaymentException("This booking has already been paid.");
		}
		var bookingObjectId = new ObjectId(bookingId);
		var existing = paymentRepository.findFirstByBookingIdAndPaymentPurposeOrderByCreatedAtDesc(
				bookingObjectId, BOOKING_FINAL_PAYMENT_PURPOSE);
		if (existing.isPresent() && existing.get().getPaymentStatus() == PaymentStatus.PAID) {
			markFinalBookingPaid(existing.get(), booking);
			return finalPaymentResponse(existing.get(), "Paid", null);
		}
		if (existing.isPresent() && existing.get().getStripeSessionId() != null
				&& existing.get().getPaymentStatus() == PaymentStatus.PENDING) {
			var status = verifyFinalPaymentSession(existing.get());
			if (!"Cancelled".equals(status.status())) {
				return status;
			}
		}
		if (stripeSecretKey == null || stripeSecretKey.isBlank()) {
			throw new PaymentException("Stripe is not configured.");
		}

		var amount = booking.getTotalAmount();
		if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
			throw new PaymentException("The booking amount is unavailable.");
		}
		amount = amount.setScale(2, RoundingMode.HALF_UP);
		var minorAmount = amount.movePointRight(2).longValueExact();
		Stripe.apiKey = stripeSecretKey;
		try {
			var params = SessionCreateParams.builder()
					.setMode(SessionCreateParams.Mode.PAYMENT)
					.setSuccessUrl(bookingFinalSuccessUrl)
					.setCancelUrl(cancelUrl)
					.setCustomerEmail(principal.getUser().getEmail())
					.putMetadata("bookingId", bookingId)
					.putMetadata("studentId", studentId.toHexString())
					.addLineItem(SessionCreateParams.LineItem.builder()
							.setQuantity(1L)
							.setPriceData(SessionCreateParams.LineItem.PriceData.builder()
									.setCurrency("lkr")
									.setUnitAmount(minorAmount)
									.setProductData(SessionCreateParams.LineItem.PriceData.ProductData.builder()
											.setName(BOOKING_FINAL_PAYMENT_PURPOSE + ": " + booking.getPropertyName())
											.build())
									.build())
							.build())
					.build();
			var session = Session.create(params);
			var payment = existing.orElseGet(PaymentRecord::new);
			payment.setBookingId(bookingObjectId);
			payment.setStudentId(studentId);
			payment.setPropertyId(booking.getPropertyId());
			payment.setOwnerId(booking.getOwnerId());
			payment.setAmount(amount);
			payment.setCurrency("LKR");
			payment.setPaymentStatus(PaymentStatus.PENDING);
			payment.setStripeSessionId(session.getId());
			payment.setPaymentPurpose(BOOKING_FINAL_PAYMENT_PURPOSE);
			payment.setPaymentMethod("Stripe Sandbox");
			payment.setCheckoutUrl(session.getUrl());
			payment.setStudentName(booking.getStudentName());
			payment.setPropertyName(booking.getPropertyName());
			payment.setRoomNumber(booking.getRoomNumber());
			payment.setOwnerName(booking.getOwnerName());
			payment.setCreatedAt(payment.getCreatedAt() == null ? Instant.now() : payment.getCreatedAt());
			payment.setUpdatedAt(Instant.now());
			var saved = paymentRepository.save(payment);
			booking.setPaymentStatus(com.example.smartboarding.booking.PaymentStatus.PENDING);
			booking.setUpdatedAt(Instant.now());
			bookingRepository.save(booking);
			return new CheckoutResponse(
					saved.getId(),
					session.getUrl(),
					"Pending",
					bookingId,
					amount,
					"LKR");
		} catch (StripeException exception) {
			throw new PaymentException(stripeCheckoutFailure(exception));
		}
	}

	public CheckoutResponse verifyBookingFinalPayment(String bookingId, UserPrincipal principal) {
		var studentId = requireStudent(principal);
		var booking = findBooking(bookingId);
		if (!studentId.equals(booking.getStudentId())) {
			throw new PaymentException("This booking does not belong to the authenticated student.");
		}
		var payment = paymentRepository.findFirstByBookingIdAndPaymentPurposeOrderByCreatedAtDesc(
				new ObjectId(bookingId), BOOKING_FINAL_PAYMENT_PURPOSE);
		if (payment.isEmpty()) {
			return new CheckoutResponse(null, null, "Unpaid", bookingId, booking.getTotalAmount(), "LKR");
		}
		if (payment.get().getPaymentStatus() == PaymentStatus.PAID) {
			markFinalBookingPaid(payment.get(), booking);
			return finalPaymentResponse(payment.get(), "Paid", null);
		}
		if (payment.get().getPaymentStatus() != PaymentStatus.PENDING
				|| payment.get().getStripeSessionId() == null) {
			return finalPaymentResponse(payment.get(), payment.get().getPaymentStatus().name(), null);
		}
		return verifyFinalPaymentSession(payment.get());
	}

	private CheckoutResponse verifyFinalPaymentSession(PaymentRecord payment) {
		if (stripeSecretKey == null || stripeSecretKey.isBlank()) {
			throw new PaymentException("Stripe is not configured.");
		}
		Stripe.apiKey = stripeSecretKey;
		try {
			var session = Session.retrieve(payment.getStripeSessionId());
			if ("paid".equalsIgnoreCase(session.getPaymentStatus())) {
				handleCheckoutCompleted(session);
				markFinalBookingPaid(payment, findBooking(payment.getBookingId().toHexString()));
				return finalPaymentResponse(payment, "Paid", null);
			}
			if ("expired".equalsIgnoreCase(session.getStatus())) {
				markSessionCancelled(session.getId());
				return finalPaymentResponse(payment, "Cancelled", null);
			}
			if ("complete".equalsIgnoreCase(session.getStatus())) {
				return finalPaymentResponse(payment, "Processing", null);
			}
			return finalPaymentResponse(payment, "Pending", payment.getCheckoutUrl());
		} catch (StripeException exception) {
			throw new PaymentException("Stripe final payment status could not be verified.");
		}
	}

	private void markFinalBookingPaid(PaymentRecord payment, Booking booking) {
		if (booking.getPaymentStatus() == com.example.smartboarding.booking.PaymentStatus.PAID) return;
		booking.setPaymentStatus(com.example.smartboarding.booking.PaymentStatus.PAID);
		booking.setTransactionId(payment.getTransactionRef() != null
				? payment.getTransactionRef() : "STRIPE-" + payment.getStripeSessionId());
		booking.setUpdatedAt(Instant.now());
		bookingRepository.save(booking);
	}

	private static CheckoutResponse finalPaymentResponse(PaymentRecord payment, String status, String checkoutUrl) {
		return new CheckoutResponse(
				payment.getId(),
				checkoutUrl,
				status,
				payment.getBookingId().toHexString(),
				payment.getAmount(),
				payment.getCurrency());
	}

	public String webhook(String payload, String signatureHeader) {
		if (webhookSecret == null || webhookSecret.isBlank()) {
			throw new PaymentException("Stripe webhook verification is not configured.");
		}
		final Event event;
		try {
			event = Webhook.constructEvent(payload, signatureHeader, webhookSecret);
		} catch (SignatureVerificationException exception) {
			throw new PaymentException("Invalid Stripe webhook signature.");
		} catch (RuntimeException exception) {
			throw new PaymentException("Malformed Stripe webhook payload.");
		}

		if ("checkout.session.completed".equals(event.getType())) {
			var deserializer = event.getDataObjectDeserializer();
			if (!deserializer.getObject().isPresent()
					|| !(deserializer.getObject().get() instanceof Session session)) {
				throw new PaymentException("Invalid checkout session webhook.");
			}
			handleCheckoutCompleted(session);
		} else if ("checkout.session.expired".equals(event.getType())) {
			var deserializer = event.getDataObjectDeserializer();
			if (deserializer.getObject().isPresent()
					&& deserializer.getObject().get() instanceof Session session) {
				markSessionCancelled(session.getId());
			}
		} else if ("payment_intent.payment_failed".equals(event.getType())) {
			var deserializer = event.getDataObjectDeserializer();
			if (deserializer.getObject().isPresent()
					&& deserializer.getObject().get() instanceof com.stripe.model.PaymentIntent intent) {
				handlePaymentFailed(intent);
			}
		} else if ("charge.refunded".equals(event.getType())) {
			var deserializer = event.getDataObjectDeserializer();
			if (deserializer.getObject().isPresent()
					&& deserializer.getObject().get() instanceof com.stripe.model.Charge charge) {
				handleRefund(charge.getPaymentIntent());
			}
		}
		return "Webhook processed";
	}

	private void handleCheckoutCompleted(Session session) {
		var payment = paymentRepository.findByStripeSessionId(session.getId()).orElse(null);
		if (payment == null || payment.getPaymentStatus() == PaymentStatus.PAID) return;
		if (!"paid".equalsIgnoreCase(session.getPaymentStatus())) {
			throw new PaymentException("Stripe has not confirmed payment for this checkout session.");
		}
		var expectedMinor = payment.getAmount().movePointRight(2).longValueExact();
		if (session.getAmountTotal() == null
				|| expectedMinor != session.getAmountTotal().longValue()
				|| session.getCurrency() == null
				|| !"lkr".equalsIgnoreCase(session.getCurrency())) {
			throw new PaymentException("Stripe payment amount or currency mismatch.");
		}
		if (isRegistrationPayment(payment)) {
			handleRegistrationCompleted(payment, session);
			return;
		}
		if (payment.getBookingId() == null) {
			throw new PaymentException("The payment is not linked to a booking.");
		}
		var booking = bookingRepository.findById(payment.getBookingId().toHexString())
				.orElseThrow(() -> new PaymentException("Associated booking was not found."));
		if (!payment.getStudentId().equals(booking.getStudentId())
				|| !payment.getPropertyId().equals(booking.getPropertyId())) {
			throw new PaymentException("Payment does not belong to the associated booking.");
		}
		var now = Instant.now();
		var holdingFeePayment = isBookingHoldingFee(payment);
		if (holdingFeePayment) {
			if (booking.getBookingStatus() != BookingStatus.PENDING || booking.isHoldingFeePaid()) {
				throw new PaymentException("The booking is no longer eligible for its holding fee.");
			}
		} else if (!BOOKING_FINAL_PAYMENT_PURPOSE.equals(payment.getPaymentPurpose())
				|| booking.getBookingStatus() != BookingStatus.CONFIRMED || !booking.isHoldingFeePaid()) {
			throw new PaymentException("The booking is not eligible for its final payment.");
		}
		payment.setPaymentStatus(PaymentStatus.PAID);
		payment.setStripePaymentIntentId(session.getPaymentIntent());
		payment.setPaidAt(now);
		payment.setUpdatedAt(now);
		payment.setTransactionRef("STRIPE-" + payment.getStripeSessionId());
		payment.setReceiptNumber("RCPT-" + payment.getId().toUpperCase());
		paymentRepository.save(payment);

		if (holdingFeePayment) {
			booking.setHoldingFeePaid(true);
			booking.setHoldingFeeTransactionId(payment.getTransactionRef());
			booking.setReservationExpiresAt(null);
			booking.setUpdatedAt(now);
			bookingRepository.save(booking);
			bedReservationService.activate(booking.getRoomId().toHexString(), booking.getId());
			notificationService.create(
					booking.getOwnerId(),
					NotificationType.BOOKING_CREATED,
					"New booking request",
					booking.getStudentName() + " requested " + booking.getRoomNumber() + " at "
							+ booking.getPropertyName(),
					new ObjectId(booking.getId()),
					new ObjectId(payment.getId()));
			notificationService.create(
					booking.getStudentId(),
					NotificationType.PAYMENT_SUCCESS,
					"Booking holding fee paid",
					"Your Rs. 200 holding fee for " + booking.getPropertyName() + " was confirmed.",
					new ObjectId(booking.getId()),
					new ObjectId(payment.getId()));
			return;
		}
		booking.setPaymentStatus(com.example.smartboarding.booking.PaymentStatus.PAID);
		booking.setTransactionId(payment.getTransactionRef());
		booking.setUpdatedAt(now);
		bookingRepository.save(booking);
		notificationService.create(
				booking.getStudentId(),
				NotificationType.PAYMENT_SUCCESS,
				"Payment successful",
				"Your payment for " + booking.getPropertyName() + " was confirmed.",
				new ObjectId(booking.getId()),
				new ObjectId(payment.getId()));
	}

	private void handleRegistrationCompleted(PaymentRecord payment, Session session) {
		var metadata = session.getMetadata();
		var registrationId = metadata == null ? null : metadata.get("registrationId");
		var registrationRole = metadata == null ? null : metadata.get("registrationRole");
		var isOwner = UserRole.OWNER.name().equals(registrationRole);
		var isStudent = UserRole.STUDENT.name().equals(registrationRole)
				|| (registrationRole == null
						&& STUDENT_REGISTRATION_PAYMENT_PURPOSE.equals(payment.getPaymentPurpose()));
		var linkedAccountId = isOwner ? payment.getOwnerId() : payment.getStudentId();
		if ((!isOwner && !isStudent) || !ObjectId.isValid(registrationId) || linkedAccountId == null
				|| !linkedAccountId.equals(new ObjectId(registrationId))
				|| metadata.get("registrationAttemptId") == null
				|| !metadata.get("registrationAttemptId").equals(payment.getStripeAttemptId())) {
			throw new PaymentException("Registration payment does not match the account.");
		}
		var user = userRepository.findById(linkedAccountId.toHexString())
				.orElseThrow(() -> new PaymentException("The registration account was not found."));
		if (user.getRole() != (isOwner ? UserRole.OWNER : UserRole.STUDENT)
				|| (isStudent && !user.isEmailVerified())) {
			throw new PaymentException("Registration payment is not eligible for this account.");
		}
		if (isOwner && user.getStatus() != UserStatus.PENDING_VERIFICATION
				&& user.getStatus() != UserStatus.PENDING_PAYMENT) {
			throw new PaymentException("Owner registration payment is not eligible for this account.");
		}

		var now = Instant.now();
		var transactionReference = "STRIPE-" + session.getId();
		var paymentHistory = user.getPaymentHistory() == null
				? new ArrayList<String>() : new ArrayList<>(user.getPaymentHistory());
		if (!paymentHistory.contains(transactionReference)) {
			paymentHistory.add(transactionReference);
		}
		user.setPaymentHistory(paymentHistory);
		user.setPaymentStatus(PaymentStatus.PAID);
		if (isStudent || user.isEmailVerified()) {
			user.setStatus(UserStatus.ACTIVE);
		} else {
			user.setStatus(UserStatus.PENDING_VERIFICATION);
		}
		user.setUpdatedAt(now);
		userRepository.save(user);

		payment.setPaymentStatus(PaymentStatus.PAID);
		payment.setStripePaymentIntentId(session.getPaymentIntent());
		payment.setPaidAt(now);
		payment.setUpdatedAt(now);
		payment.setTransactionRef(transactionReference);
		payment.setReceiptNumber("RCPT-" + payment.getId().toUpperCase(Locale.ROOT));
		paymentRepository.save(payment);
	}

	public RegistrationPaymentStatusResponse verifyRegistrationPayment(String sessionId) {
		if (sessionId == null || sessionId.isBlank()) {
			throw new PaymentNotFoundException();
		}
		var payment = paymentRepository.findByStripeSessionId(sessionId)
				.filter(PaymentService::isRegistrationPayment)
				.orElseThrow(PaymentNotFoundException::new);
		if (payment.getPaymentStatus() == PaymentStatus.PAID) {
			return registrationPaymentStatus(payment);
		}
		if (stripeSecretKey == null || stripeSecretKey.isBlank()) {
			throw new PaymentException("Stripe is not configured.");
		}
		Stripe.apiKey = stripeSecretKey;
		try {
			var session = Session.retrieve(sessionId);
			var metadata = session.getMetadata();
			var linkedAccountId = payment.getOwnerId() != null ? payment.getOwnerId() : payment.getStudentId();
			if (metadata == null || linkedAccountId == null
					|| !linkedAccountId.toHexString().equals(metadata.get("registrationId"))
					|| payment.getStripeAttemptId() == null
					|| !payment.getStripeAttemptId().equals(metadata.get("registrationAttemptId"))
					|| (metadata.get("registrationRole") != null
							&& !payment.getPaymentPurpose().equals(
									UserRole.OWNER.name().equals(metadata.get("registrationRole"))
											? OWNER_REGISTRATION_PAYMENT_PURPOSE
											: STUDENT_REGISTRATION_PAYMENT_PURPOSE))
					|| (metadata.get("registrationRole") == null
							&& !STUDENT_REGISTRATION_PAYMENT_PURPOSE.equals(payment.getPaymentPurpose()))) {
				throw new PaymentException("Stripe checkout session does not match the registration.");
			}
			if (session.getAmountTotal() == null
					|| session.getAmountTotal() != REGISTRATION_FEE_MINOR_UNITS
					|| !"lkr".equalsIgnoreCase(session.getCurrency())) {
				throw new PaymentException("Stripe payment amount or currency mismatch.");
			}
			if ("paid".equalsIgnoreCase(session.getPaymentStatus())) {
				handleCheckoutCompleted(session);
			} else if ("expired".equalsIgnoreCase(session.getStatus())) {
				markSessionCancelled(sessionId);
			}
			var refreshed = paymentRepository.findByStripeSessionId(sessionId)
					.orElseThrow(PaymentNotFoundException::new);
			return registrationPaymentStatus(refreshed);
		} catch (StripeException exception) {
			throw new PaymentException("Stripe registration payment status could not be verified.");
		}
	}

	private void markSessionCancelled(String sessionId) {
		paymentRepository.findByStripeSessionId(sessionId).ifPresent(payment -> {
			if (payment.getPaymentStatus() == PaymentStatus.PAID) return;
			payment.setPaymentStatus(PaymentStatus.CANCELLED);
			payment.setUpdatedAt(Instant.now());
			paymentRepository.save(payment);
			if (isRegistrationPayment(payment)) {
				var linkedAccountId = payment.getOwnerId() != null ? payment.getOwnerId() : payment.getStudentId();
				if (linkedAccountId == null) return;
				userRepository.findById(linkedAccountId.toHexString()).ifPresent(user -> {
					user.setPaymentStatus(PaymentStatus.CANCELLED);
					user.setUpdatedAt(Instant.now());
					userRepository.save(user);
				});
			} else if (isBookingHoldingFee(payment) && payment.getBookingId() != null) {
				bookingService.cancelUnpaidHoldingFeeReservation(
						payment.getBookingId().toHexString(),
						"Holding-fee checkout expired.",
						com.example.smartboarding.booking.PaymentStatus.CANCELLED);
			} else if (payment.getBookingId() != null
					&& BOOKING_FINAL_PAYMENT_PURPOSE.equals(payment.getPaymentPurpose())) {
				bookingRepository.findById(payment.getBookingId().toHexString()).ifPresent(booking -> {
					if (booking.getPaymentStatus() == com.example.smartboarding.booking.PaymentStatus.PENDING) {
						booking.setPaymentStatus(com.example.smartboarding.booking.PaymentStatus.UNPAID);
						booking.setUpdatedAt(Instant.now());
						bookingRepository.save(booking);
					}
				});
			}
		});
	}

	private void handleRefund(String paymentIntentId) {
		if (paymentIntentId == null) return;
		paymentRepository.findAll().stream()
				.filter(payment -> paymentIntentId.equals(payment.getStripePaymentIntentId()))
				.findFirst()
				.ifPresent(payment -> {
					if (payment.getPaymentStatus() == PaymentStatus.REFUNDED) return;
					payment.setPaymentStatus(PaymentStatus.REFUNDED);
					payment.setUpdatedAt(Instant.now());
					paymentRepository.save(payment);
					if (payment.getBookingId() == null || isBookingHoldingFee(payment)) return;
					bookingRepository.findById(payment.getBookingId().toHexString()).ifPresent(booking -> {
						booking.setPaymentStatus(com.example.smartboarding.booking.PaymentStatus.REFUNDED);
						booking.setUpdatedAt(Instant.now());
						bookingRepository.save(booking);
						notificationService.create(
								booking.getStudentId(),
								NotificationType.PAYMENT_REFUNDED,
								"Payment refunded",
								"Your payment for " + booking.getPropertyName() + " was refunded.",
								new ObjectId(booking.getId()),
								new ObjectId(payment.getId()));
					});
				});
	}

	private void handlePaymentFailed(com.stripe.model.PaymentIntent intent) {
		var foundPayment = paymentRepository.findAll().stream()
				.filter(payment -> intent.getId().equals(payment.getStripePaymentIntentId()))
				.findFirst()
				.orElse(null);
		if (foundPayment == null && intent.getMetadata() != null
				&& ObjectId.isValid(intent.getMetadata().get("registrationId"))) {
			var registrationId = new ObjectId(intent.getMetadata().get("registrationId"));
			var registrationPayment = UserRole.OWNER.name().equals(intent.getMetadata().get("registrationRole"))
					? paymentRepository.findFirstByOwnerIdAndPaymentPurposeOrderByCreatedAtDesc(
							registrationId, OWNER_REGISTRATION_PAYMENT_PURPOSE).orElse(null)
					: paymentRepository.findFirstByStudentIdAndPaymentPurposeOrderByCreatedAtDesc(
							registrationId, STUDENT_REGISTRATION_PAYMENT_PURPOSE).orElse(null);
			if (registrationPayment != null
					&& intent.getMetadata().get("registrationAttemptId") != null
					&& intent.getMetadata().get("registrationAttemptId")
							.equals(registrationPayment.getStripeAttemptId())) {
				foundPayment = registrationPayment;
			}
		}
		if (foundPayment == null) {
			return;
		}
		var payment = foundPayment;
		if (payment.getPaymentStatus() == PaymentStatus.PAID) return;
		payment.setStripePaymentIntentId(intent.getId());
		payment.setPaymentStatus(PaymentStatus.FAILED);
		payment.setUpdatedAt(Instant.now());
		paymentRepository.save(payment);
		if (isRegistrationPayment(payment)) {
			var linkedAccountId = payment.getOwnerId() != null ? payment.getOwnerId() : payment.getStudentId();
			if (linkedAccountId == null) return;
			userRepository.findById(linkedAccountId.toHexString()).ifPresent(user -> {
				user.setPaymentStatus(PaymentStatus.FAILED);
				user.setUpdatedAt(Instant.now());
				userRepository.save(user);
			});
			return;
		}
		if (payment.getBookingId() != null && isBookingHoldingFee(payment)) {
			bookingService.cancelUnpaidHoldingFeeReservation(
					payment.getBookingId().toHexString(),
					"Holding-fee payment failed.",
					com.example.smartboarding.booking.PaymentStatus.FAILED);
		} else if (payment.getBookingId() != null) {
			bookingRepository.findById(payment.getBookingId().toHexString()).ifPresent(booking -> {
						booking.setPaymentStatus(com.example.smartboarding.booking.PaymentStatus.FAILED);
						booking.setUpdatedAt(Instant.now());
						bookingRepository.save(booking);
						notificationService.create(
								booking.getStudentId(),
								NotificationType.PAYMENT_FAILED,
								"Payment failed",
								"Your payment for " + booking.getPropertyName() + " could not be completed.",
								new ObjectId(booking.getId()),
								new ObjectId(payment.getId()));
					});
		}
	}

	public List<PaymentResponse> list(UserPrincipal principal) {
		if (principal == null) throw new AccessDeniedException("Authentication is required.");
		if (principal.getRole() == UserRole.STUDENT) {
			var studentId = requireStudent(principal);
			return paymentRepository.findByStudentIdOrderByCreatedAtDesc(studentId).stream()
					.map(this::toResponse).toList();
		}
		if (principal.getRole() == UserRole.OWNER) {
			var ownerId = new ObjectId(principal.getUser().getId());
			return paymentRepository.findByOwnerIdOrderByCreatedAtDesc(ownerId).stream()
					.map(this::toResponse).toList();
		}
		if (principal.getRole() == UserRole.ADMIN) {
			return paymentRepository.findAll().stream().map(this::toResponse).toList();
		}
		throw new AccessDeniedException("You cannot view payments.");
	}

	public PaymentResponse get(String paymentId, UserPrincipal principal) {
		var payment = paymentRepository.findById(paymentId).orElseThrow(PaymentNotFoundException::new);
		authorizeRead(payment, principal);
		return toResponse(payment);
	}

	public PaymentResponse receipt(String paymentId, UserPrincipal principal) {
		var payment = getPayment(paymentId, principal);
		if (payment.getPaymentStatus() != PaymentStatus.PAID) {
			throw new PaymentException("A receipt is available only after successful payment.");
		}
		return toResponse(payment);
	}

	private PaymentRecord getPayment(String paymentId, UserPrincipal principal) {
		var payment = paymentRepository.findById(paymentId).orElseThrow(PaymentNotFoundException::new);
		authorizeRead(payment, principal);
		return payment;
	}

	private void authorizeRead(PaymentRecord payment, UserPrincipal principal) {
		if (principal == null) throw new AccessDeniedException("Authentication is required.");
		if (principal.getRole() == UserRole.ADMIN) return;
		if (principal.getRole() == UserRole.STUDENT
				&& payment.getStudentId().equals(requireStudent(principal))) return;
		if (principal.getRole() == UserRole.OWNER
				&& payment.getOwnerId().equals(new ObjectId(principal.getUser().getId()))) return;
		throw new PaymentNotFoundException();
	}

	private Booking findBooking(String bookingId) {
		if (!ObjectId.isValid(bookingId)) throw new BookingNotFoundException();
		return bookingRepository.findById(bookingId).orElseThrow(BookingNotFoundException::new);
	}

	private static ObjectId requireStudent(UserPrincipal principal) {
		if (principal == null || principal.getRole() != UserRole.STUDENT
				|| !ObjectId.isValid(principal.getUser().getId())) {
			throw new AccessDeniedException("Only authenticated students can create payments.");
		}
		return new ObjectId(principal.getUser().getId());
	}

	private RegistrationPaymentStatusResponse registrationPaymentStatus(PaymentRecord payment) {
		var ownerRegistration = payment.getOwnerId() != null;
		var registrationId = ownerRegistration ? payment.getOwnerId() : payment.getStudentId();
		if (registrationId == null) {
			throw new PaymentException("Registration payment is not linked to an account.");
		}
		var user = userRepository.findById(registrationId.toHexString())
				.orElseThrow(() -> new PaymentException("The registration account was not found."));
		return new RegistrationPaymentStatusResponse(
				payment.getPaymentStatus().name(),
				payment.getTransactionRef() == null ? payment.getId() : payment.getTransactionRef(),
				ownerRegistration ? UserRole.OWNER.name() : UserRole.STUDENT.name(),
				user.getEmail(),
				user.isEmailVerified());
	}

	private static boolean isRegistrationPayment(PaymentRecord payment) {
		return STUDENT_REGISTRATION_PAYMENT_PURPOSE.equals(payment.getPaymentPurpose())
				|| OWNER_REGISTRATION_PAYMENT_PURPOSE.equals(payment.getPaymentPurpose());
	}

	private static boolean isBookingHoldingFee(PaymentRecord payment) {
		return BOOKING_HOLDING_FEE_PURPOSE.equals(payment.getPaymentPurpose());
	}

	private static String stripeCheckoutFailure(StripeException exception) {
		var details = exception.getMessage();
		if (details == null || details.isBlank()) {
			return "Stripe checkout could not be created. Check the Stripe account configuration.";
		}
		var sanitizedDetails = details.replaceAll(
				"(?i)\\b(?:sk|rk)_(?:test|live)_[A-Za-z0-9]+\\b",
				"[redacted]");
		return "Stripe checkout could not be created: " + sanitizedDetails;
	}

	private PaymentResponse toResponse(PaymentRecord payment) {
		var status = payment.getPaymentStatus() == null ? "PENDING" : payment.getPaymentStatus().name();
		var frontendStatus = switch (status) {
			case "PAID" -> "Paid";
			case "PENDING" -> "Pending";
			case "FAILED" -> "Failed";
			case "CANCELLED" -> "Cancelled";
			case "REFUNDED" -> "Refunded";
			default -> status;
		};
		var transactionRef = payment.getTransactionRef();
		var paidAt = payment.getPaidAt();
		if (payment.getPaymentStatus() == PaymentStatus.PAID) {
			if (transactionRef == null || transactionRef.isBlank()) {
				var stripeReference = payment.getStripeSessionId() != null
						? payment.getStripeSessionId() : payment.getStripePaymentIntentId();
				if (stripeReference != null && !stripeReference.isBlank()) {
					transactionRef = "STRIPE-" + stripeReference;
				}
			}
			if (paidAt == null) {
				paidAt = payment.getUpdatedAt();
			}
		}
		return new PaymentResponse(
				payment.getId(),
				payment.getBookingId() == null ? null : payment.getBookingId().toHexString(),
				payment.getStudentName(),
				payment.getOwnerName(),
				payment.getPropertyName(),
				payment.getRoomNumber(),
				transactionRef,
				payment.getReceiptNumber(),
				payment.getPaymentPurpose(),
				payment.getPaymentMethod(),
				payment.getAmount(),
				payment.getCurrency(),
				frontendStatus,
				paidAt,
				payment.getCreatedAt(),
				payment.getSlipUrl(),
				payment.getCheckoutUrl());
	}
}
