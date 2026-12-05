package com.example.smartboarding.payment;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.smartboarding.common.ApiResponse;
import com.example.smartboarding.payment.dto.CheckoutResponse;
import com.example.smartboarding.payment.dto.CreateCheckoutRequest;
import com.example.smartboarding.payment.dto.PaymentResponse;
import com.example.smartboarding.payment.dto.ProcessPaymentRequest;
import com.example.smartboarding.payment.dto.RegistrationCheckoutRequest;
import com.example.smartboarding.payment.dto.RegistrationPaymentStatusResponse;
import com.example.smartboarding.security.UserPrincipal;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/payments")
public class PaymentController {
	private final PaymentService paymentService;

	public PaymentController(PaymentService paymentService) {
		this.paymentService = paymentService;
	}

	@PostMapping("/registration-checkout")
	public ResponseEntity<ApiResponse<CheckoutResponse>> createRegistrationCheckout(
			@Valid @RequestBody RegistrationCheckoutRequest request) {
		return ResponseEntity.ok(ApiResponse.success(
				"Registration checkout session created",
				paymentService.createRegistrationCheckout(request.email(), request.password())));
	}

	@GetMapping("/registration-status/{sessionId}")
	public ResponseEntity<ApiResponse<RegistrationPaymentStatusResponse>> registrationStatus(
			@PathVariable("sessionId") String sessionId) {
		return ResponseEntity.ok(ApiResponse.success(
				"Registration payment status verified",
				paymentService.verifyRegistrationPayment(sessionId)));
	}

	@PostMapping("/create-checkout-session")
	public ResponseEntity<ApiResponse<CheckoutResponse>> createCheckout(
			@Valid @RequestBody CreateCheckoutRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Stripe checkout session created", paymentService.createCheckout(request.bookingId(), principal)));
	}

	@PostMapping("/booking-holding-checkout")
	public ResponseEntity<ApiResponse<CheckoutResponse>> createBookingHoldingFeeCheckout(
			@Valid @RequestBody CreateCheckoutRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Stripe booking holding-fee checkout session created",
				paymentService.createBookingHoldingFeeCheckout(request.bookingId(), principal)));
	}

	@GetMapping("/booking-final-status/{bookingId}")
	public ResponseEntity<ApiResponse<CheckoutResponse>> verifyBookingFinalPayment(
			@PathVariable("bookingId") String bookingId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Booking final-payment status verified",
				paymentService.verifyBookingFinalPayment(bookingId, principal)));
	}

	@GetMapping("/booking-holding-status/{sessionId}")
	public ResponseEntity<ApiResponse<PaymentResponse>> verifyBookingHoldingFeePayment(
			@PathVariable("sessionId") String sessionId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Booking holding-fee payment status verified",
				paymentService.verifyBookingHoldingFeePayment(sessionId, principal)));
	}

	@PostMapping("/process")
	public ResponseEntity<ApiResponse<CheckoutResponse>> processCompatibility(
			@Valid @RequestBody ProcessPaymentRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Stripe checkout session created", paymentService.createCheckout(request.bookingId(), principal)));
	}

	@PostMapping(value = "/webhook", consumes = MediaType.ALL_VALUE)
	public ResponseEntity<String> webhook(
			@RequestBody String payload,
			@RequestHeader("Stripe-Signature") String signature) {
		paymentService.webhook(payload, signature);
		return ResponseEntity.ok("Webhook processed");
	}

	@GetMapping("/my")
	public ResponseEntity<ApiResponse<List<PaymentResponse>>> my(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success("Payments retrieved", paymentService.list(principal)));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<PaymentResponse>>> list(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success("Payments retrieved", paymentService.list(principal)));
	}

	@GetMapping("/{paymentId}")
	public ResponseEntity<ApiResponse<PaymentResponse>> get(
			@PathVariable("paymentId") String paymentId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success("Payment retrieved", paymentService.get(paymentId, principal)));
	}

	@GetMapping("/{paymentId}/receipt")
	public ResponseEntity<ApiResponse<PaymentResponse>> receipt(
			@PathVariable("paymentId") String paymentId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success("Receipt retrieved", paymentService.receipt(paymentId, principal)));
	}
}
