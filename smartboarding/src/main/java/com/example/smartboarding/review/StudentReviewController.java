package com.example.smartboarding.review;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.smartboarding.common.ApiResponse;
import com.example.smartboarding.review.dto.CreateReviewRequest;
import com.example.smartboarding.review.dto.ReviewResponse;
import com.example.smartboarding.review.dto.UpdateReviewRequest;
import com.example.smartboarding.security.UserPrincipal;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/reviews")
public class StudentReviewController {
	private final StudentReviewService reviewService;

	public StudentReviewController(StudentReviewService reviewService) {
		this.reviewService = reviewService;
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<ReviewResponse>>> getPropertyReviews(
			@RequestParam("propertyId") String propertyId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Reviews retrieved", reviewService.getPropertyReviews(propertyId, principal)));
	}

	@GetMapping("/my")
	public ResponseEntity<ApiResponse<List<ReviewResponse>>> getMyReviews(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Your reviews retrieved", reviewService.getMyReviews(principal)));
	}

	@GetMapping("/owner")
	public ResponseEntity<ApiResponse<List<ReviewResponse>>> getOwnerReviews(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Reviews for your properties retrieved", reviewService.getOwnerReviews(principal)));
	}

	@PostMapping
	public ResponseEntity<ApiResponse<ReviewResponse>> submitReview(
			@Valid @RequestBody CreateReviewRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
				"Review submitted", reviewService.submitReview(request, principal)));
	}

	@PutMapping("/{reviewId}")
	public ResponseEntity<ApiResponse<ReviewResponse>> updateReview(
			@PathVariable("reviewId") String reviewId,
			@Valid @RequestBody UpdateReviewRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Review updated", reviewService.updateReview(reviewId, request, principal)));
	}

	@DeleteMapping("/{reviewId}")
	public ResponseEntity<Void> deleteReview(
			@PathVariable("reviewId") String reviewId,
			@AuthenticationPrincipal UserPrincipal principal) {
		reviewService.deleteReview(reviewId, principal);
		return ResponseEntity.noContent().build();
	}
}
