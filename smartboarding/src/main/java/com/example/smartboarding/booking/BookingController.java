package com.example.smartboarding.booking;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.smartboarding.booking.dto.BookingResponse;
import com.example.smartboarding.booking.dto.CancelBookingRequest;
import com.example.smartboarding.booking.dto.CreateBookingRequest;
import com.example.smartboarding.booking.dto.RejectBookingRequest;
import com.example.smartboarding.common.ApiResponse;
import com.example.smartboarding.security.UserPrincipal;

import jakarta.validation.Valid;

@RestController
@RequestMapping
public class BookingController {
	private final BookingService bookingService;

	public BookingController(BookingService bookingService) {
		this.bookingService = bookingService;
	}

	@PostMapping("/bookings")
	public ResponseEntity<ApiResponse<BookingResponse>> create(
			@Valid @RequestBody CreateBookingRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
				"Booking request submitted", bookingService.create(request, principal)));
	}

	@GetMapping("/bookings")
	public ResponseEntity<ApiResponse<List<BookingResponse>>> list(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Bookings retrieved", bookingService.listForCurrentUser(principal)));
	}

	@GetMapping("/bookings/my")
	public ResponseEntity<ApiResponse<List<BookingResponse>>> my(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Your bookings retrieved", bookingService.listForCurrentUser(principal)));
	}

	@GetMapping("/bookings/{bookingId}")
	public ResponseEntity<ApiResponse<BookingResponse>> get(
			@PathVariable("bookingId") String bookingId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Booking retrieved", bookingService.get(bookingId, principal)));
	}

	@GetMapping("/owner/bookings")
	public ResponseEntity<ApiResponse<List<BookingResponse>>> owner(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Owner bookings retrieved", bookingService.ownerHistory(principal)));
	}

	@GetMapping("/owner/bookings/history")
	public ResponseEntity<ApiResponse<List<BookingResponse>>> ownerHistory(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Owner booking history retrieved", bookingService.ownerHistory(principal)));
	}

	@GetMapping("/owner/bookings/{bookingId}")
	public ResponseEntity<ApiResponse<BookingResponse>> ownerGet(
			@PathVariable("bookingId") String bookingId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Owner booking retrieved", bookingService.get(bookingId, principal)));
	}

	@PutMapping("/owner/bookings/{bookingId}/accept")
	public ResponseEntity<ApiResponse<BookingResponse>> accept(
			@PathVariable("bookingId") String bookingId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Booking accepted", bookingService.accept(bookingId, principal)));
	}

	@PutMapping("/owner/bookings/{bookingId}/reject")
	public ResponseEntity<ApiResponse<BookingResponse>> reject(
			@PathVariable("bookingId") String bookingId,
			@Valid @RequestBody RejectBookingRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Booking rejected", bookingService.reject(bookingId, request, principal)));
	}

	@PutMapping("/bookings/{bookingId}/accept")
	public ResponseEntity<ApiResponse<BookingResponse>> acceptAlias(
			@PathVariable("bookingId") String bookingId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return accept(bookingId, principal);
	}

	@PutMapping("/bookings/{bookingId}/reject")
	public ResponseEntity<ApiResponse<BookingResponse>> rejectAlias(
			@PathVariable("bookingId") String bookingId,
			@Valid @RequestBody RejectBookingRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return reject(bookingId, request, principal);
	}

	@PutMapping("/bookings/{bookingId}/cancel")
	public ResponseEntity<ApiResponse<BookingResponse>> cancel(
			@PathVariable("bookingId") String bookingId,
			@Valid @RequestBody(required = false) CancelBookingRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Booking cancelled", bookingService.cancel(bookingId, request, principal)));
	}

	@PutMapping("/bookings/{bookingId}/confirm")
	public ResponseEntity<ApiResponse<BookingResponse>> confirm(
			@PathVariable("bookingId") String bookingId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Booking confirmed", bookingService.confirm(bookingId, principal)));
	}

	@PutMapping("/bookings/{bookingId}/check-in")
	public ResponseEntity<ApiResponse<BookingResponse>> checkIn(
			@PathVariable("bookingId") String bookingId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Booking checked in", bookingService.checkIn(bookingId, principal)));
	}

	@PutMapping("/bookings/{bookingId}/complete")
	public ResponseEntity<ApiResponse<BookingResponse>> complete(
			@PathVariable("bookingId") String bookingId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Booking completed", bookingService.complete(bookingId, principal)));
	}
}
