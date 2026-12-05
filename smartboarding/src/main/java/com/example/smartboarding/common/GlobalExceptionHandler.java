package com.example.smartboarding.common;

import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.example.smartboarding.auth.EmailAlreadyRegisteredException;
import com.example.smartboarding.auth.EmailDeliveryException;
import com.example.smartboarding.auth.InvalidOtpException;
import com.example.smartboarding.auth.InvalidRefreshTokenException;
import com.example.smartboarding.auth.OtpRateLimitException;
import com.example.smartboarding.auth.OwnerAlreadyRegisteredException;
import com.example.smartboarding.facility.FacilityValidationException;
import com.example.smartboarding.property.PropertyFeatureNotAvailableException;
import com.example.smartboarding.property.PropertyImageValidationException;
import com.example.smartboarding.property.PropertyAlreadyExistsException;
import com.example.smartboarding.property.PropertyNotFoundException;
import com.example.smartboarding.property.PropertyModerationConflictException;
import com.example.smartboarding.room.RoomConflictException;
import com.example.smartboarding.room.RoomNotFoundException;
import com.example.smartboarding.review.ReviewConflictException;
import com.example.smartboarding.review.ReviewEligibilityException;
import com.example.smartboarding.review.ReviewNotFoundException;
import com.example.smartboarding.complaint.ComplaintNotFoundException;
import com.example.smartboarding.booking.BookingException;
import com.example.smartboarding.booking.BookingNotFoundException;
import com.example.smartboarding.notification.NotificationNotFoundException;
import com.example.smartboarding.payment.PaymentException;
import com.example.smartboarding.payment.PaymentNotFoundException;
import com.example.smartboarding.ai.AiException;
import com.example.smartboarding.ai.ConversationNotFoundException;
import com.example.smartboarding.storage.SupabaseStorageException;
import com.example.smartboarding.user.UserNotFoundException;
import com.example.smartboarding.verification.VerificationConflictException;
import com.example.smartboarding.verification.VerificationNotFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {
	private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(EmailAlreadyRegisteredException.class)
	public ResponseEntity<ApiResponse<Void>> handleDuplicateEmail(EmailAlreadyRegisteredException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
				.body(ApiResponse.error("An account with this email already exists"));
	}

	@ExceptionHandler(OwnerAlreadyRegisteredException.class)
	public ResponseEntity<ApiResponse<Void>> handleDuplicateOwnerIdentity(OwnerAlreadyRegisteredException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
				.body(ApiResponse.error("An owner account with this identity number already exists"));
	}

	@ExceptionHandler({InvalidOtpException.class, InvalidRefreshTokenException.class})
	public ResponseEntity<ApiResponse<Void>> handleInvalidCredential(RuntimeException exception) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
				.body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(OtpRateLimitException.class)
	public ResponseEntity<ApiResponse<Void>> handleOtpRateLimit(OtpRateLimitException exception) {
		return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
				.body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(EmailDeliveryException.class)
	public ResponseEntity<ApiResponse<Void>> handleEmailDelivery(EmailDeliveryException exception) {
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
				.body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(DuplicateKeyException.class)
	public ResponseEntity<ApiResponse<Void>> handleDuplicateKey(DuplicateKeyException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT)
				.body(ApiResponse.error("A record with the provided unique value already exists"));
	}

	@ExceptionHandler(UserNotFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handleNotFound(UserNotFoundException exception) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(PropertyNotFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handlePropertyNotFound(PropertyNotFoundException exception) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(PropertyAlreadyExistsException.class)
	public ResponseEntity<ApiResponse<Void>> handlePropertyAlreadyExists(
			PropertyAlreadyExistsException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(PropertyModerationConflictException.class)
	public ResponseEntity<ApiResponse<Void>> handlePropertyModerationConflict(
			PropertyModerationConflictException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(RoomNotFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handleRoomNotFound(RoomNotFoundException exception) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(RoomConflictException.class)
	public ResponseEntity<ApiResponse<Void>> handleRoomConflict(RoomConflictException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(ReviewNotFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handleReviewNotFound(ReviewNotFoundException exception) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error("Review not found"));
	}

	@ExceptionHandler(ReviewConflictException.class)
	public ResponseEntity<ApiResponse<Void>> handleReviewConflict(ReviewConflictException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(ReviewEligibilityException.class)
	public ResponseEntity<ApiResponse<Void>> handleReviewEligibility(ReviewEligibilityException exception) {
		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(ComplaintNotFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handleComplaintNotFound(ComplaintNotFoundException exception) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error("Complaint not found"));
	}

	@ExceptionHandler(BookingNotFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handleBookingNotFound(BookingNotFoundException exception) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error("Booking not found"));
	}

	@ExceptionHandler(BookingException.class)
	public ResponseEntity<ApiResponse<Void>> handleBooking(BookingException exception) {
		return ResponseEntity.badRequest().body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(NotificationNotFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handleNotificationNotFound(NotificationNotFoundException exception) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error("Notification not found"));
	}

	@ExceptionHandler(PaymentNotFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handlePaymentNotFound(PaymentNotFoundException exception) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error("Payment not found"));
	}

	@ExceptionHandler(PaymentException.class)
	public ResponseEntity<ApiResponse<Void>> handlePayment(PaymentException exception) {
		return ResponseEntity.badRequest().body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(ConversationNotFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handleConversationNotFound(ConversationNotFoundException exception) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error("Conversation not found"));
	}

	@ExceptionHandler(AiException.class)
	public ResponseEntity<ApiResponse<Void>> handleAi(AiException exception) {
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(PropertyFeatureNotAvailableException.class)
	public ResponseEntity<ApiResponse<Void>> handlePropertyFeatureNotAvailable(
			PropertyFeatureNotAvailableException exception) {
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(FacilityValidationException.class)
	public ResponseEntity<ApiResponse<Void>> handleFacilityValidation(FacilityValidationException exception) {
		return ResponseEntity.badRequest().body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(PropertyImageValidationException.class)
	public ResponseEntity<ApiResponse<Void>> handlePropertyImageValidation(
			PropertyImageValidationException exception) {
		return ResponseEntity.badRequest().body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(VerificationNotFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handleVerificationNotFound(VerificationNotFoundException exception) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(VerificationConflictException.class)
	public ResponseEntity<ApiResponse<Void>> handleVerificationConflict(VerificationConflictException exception) {
		return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(SupabaseStorageException.class)
	public ResponseEntity<ApiResponse<Void>> handleStorageFailure(SupabaseStorageException exception) {
		return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
				.body(ApiResponse.error("Image storage is temporarily unavailable"));
	}

	@ExceptionHandler(MaxUploadSizeExceededException.class)
	public ResponseEntity<ApiResponse<Void>> handleUploadTooLarge(MaxUploadSizeExceededException exception) {
		return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
				.body(ApiResponse.error("Uploaded files exceed the configured size limits"));
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ApiResponse<Void>> handleAuthenticationFailure(AuthenticationException exception) {
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
				.body(ApiResponse.error("Invalid email or password"));
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException exception) {
		return ResponseEntity.status(HttpStatus.FORBIDDEN)
				.body(ApiResponse.error("Access denied"));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiResponse<Map<String, String>>> handleValidation(
			MethodArgumentNotValidException exception) {
		var errors = exception.getBindingResult().getFieldErrors().stream()
				.collect(Collectors.toMap(
						error -> error.getField(),
						error -> error.getDefaultMessage() == null ? "Invalid value" : error.getDefaultMessage(),
						(first, duplicate) -> first));
		return ResponseEntity.badRequest()
				.body(new ApiResponse<>(false, "Request validation failed", errors, java.time.Instant.now()));
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiResponse<Void>> handleUnreadableRequest(HttpMessageNotReadableException exception) {
		return ResponseEntity.badRequest().body(ApiResponse.error("Request body is invalid"));
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<ApiResponse<Void>> handleBadRequest(IllegalArgumentException exception) {
		return ResponseEntity.badRequest().body(ApiResponse.error(exception.getMessage()));
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handleMissingResource(NoResourceFoundException exception) {
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.error("Resource not found"));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception exception) {
		logger.error("Unhandled request failure", exception);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(ApiResponse.error("An unexpected error occurred"));
	}
}
