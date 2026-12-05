package com.example.smartboarding.review;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.example.smartboarding.property.PropertyService;
import com.example.smartboarding.property.PropertyRepository;
import com.example.smartboarding.property.PropertyStatus;
import com.example.smartboarding.property.Property;
import com.example.smartboarding.property.dto.PropertyResponse;
import com.example.smartboarding.review.dto.CreateReviewRequest;
import com.example.smartboarding.review.dto.ReviewResponse;
import com.example.smartboarding.review.dto.UpdateReviewRequest;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.UserRole;

@Service
public class StudentReviewService {
	private final StudentReviewRepository reviewRepository;
	private final MongoTemplate mongoTemplate;
	private final PropertyService propertyService;
	private final PropertyRepository propertyRepository;

	public StudentReviewService(
			StudentReviewRepository reviewRepository,
			MongoTemplate mongoTemplate,
			PropertyService propertyService,
			PropertyRepository propertyRepository) {
		this.reviewRepository = reviewRepository;
		this.mongoTemplate = mongoTemplate;
		this.propertyService = propertyService;
		this.propertyRepository = propertyRepository;
	}

	public List<ReviewResponse> getPropertyReviews(String propertyId, UserPrincipal principal) {
		var parsedPropertyId = parseId(propertyId, "property");
		propertyService.getProperty(propertyId, null);
		var studentId = studentIdOrNull(principal);
		return reviewRepository.findByPropertyIdOrderByCreatedAtDesc(parsedPropertyId).stream()
				.map(review -> toResponse(review, studentId))
				.toList();
	}

	public List<ReviewResponse> getMyReviews(UserPrincipal principal) {
		var studentId = requireStudent(principal);
		return reviewRepository.findByStudentIdOrderByCreatedAtDesc(studentId).stream()
				.map(review -> toResponse(review, studentId))
				.toList();
	}

	public List<ReviewResponse> getOwnerReviews(UserPrincipal principal) {
		var ownerId = requireOwner(principal);
		var propertyIds = propertyRepository
				.findByOwnerIdAndStatusNotOrderByCreatedAtDesc(ownerId, PropertyStatus.DELETED).stream()
				.map(Property::getId)
				.filter(ObjectId::isValid)
				.map(ObjectId::new)
				.toList();
		if (propertyIds.isEmpty()) {
			return List.of();
		}
		return reviewRepository.findByPropertyIdInOrderByCreatedAtDesc(propertyIds).stream()
				.map(review -> toResponse(review, null))
				.toList();
	}

	public ReviewResponse submitReview(CreateReviewRequest request, UserPrincipal principal) {
		var studentId = requireStudent(principal);
		var bookingId = parseId(request.bookingId(), "booking");
		var propertyId = parseId(request.propertyId(), "property");
		propertyService.getProperty(propertyId.toHexString(), null);
		verifyBookingEligibility(bookingId, studentId, propertyId);
		if (reviewRepository.existsByBookingId(bookingId)) {
			throw new ReviewConflictException("This completed booking already has a review.");
		}

		var now = Instant.now();
		var review = new StudentReview();
		review.setBookingId(bookingId);
		review.setStudentId(studentId);
		review.setPropertyId(propertyId);
		review.setStudentName(principal.getUser().getFullName());
		review.setStudentAvatar(principal.getUser().getProfileImageUrl());
		review.setRating(request.rating());
		review.setTitle(cleanOptional(request.title()));
		review.setComment(request.comment().trim());
		review.setCreatedAt(now);
		review.setUpdatedAt(now);
		var savedReview = reviewRepository.save(review);
		refreshPropertyRating(propertyId);
		return toResponse(savedReview, studentId);
	}

	public ReviewResponse updateReview(
			String reviewId,
			UpdateReviewRequest request,
			UserPrincipal principal) {
		var studentId = requireStudent(principal);
		var review = findOwnedReview(reviewId, studentId);
		propertyService.getProperty(review.getPropertyId().toHexString(), null);
		verifyBookingEligibility(review.getBookingId(), studentId, review.getPropertyId());
		review.setRating(request.rating());
		review.setTitle(cleanOptional(request.title()));
		review.setComment(request.comment().trim());
		review.setUpdatedAt(Instant.now());
		var savedReview = reviewRepository.save(review);
		refreshPropertyRating(review.getPropertyId());
		return toResponse(savedReview, studentId);
	}

	public void deleteReview(String reviewId, UserPrincipal principal) {
		var studentId = requireStudent(principal);
		var review = findOwnedReview(reviewId, studentId);
		propertyService.getProperty(review.getPropertyId().toHexString(), null);
		verifyBookingEligibility(review.getBookingId(), studentId, review.getPropertyId());
		reviewRepository.delete(review);
		refreshPropertyRating(review.getPropertyId());
	}

	private void verifyBookingEligibility(ObjectId bookingId, ObjectId studentId, ObjectId propertyId) {
		if (!mongoTemplate.collectionExists("bookings")) {
			throw new ReviewEligibilityException("A completed booking is required to review this property.");
		}
		var bookingQuery = Query.query(Criteria.where("_id").is(bookingId)
				.and("studentId").is(studentId)
				.and("propertyId").is(propertyId)
				.and("bookingStatus").is("COMPLETED")
				.and("stayCompletedAt").ne(null));
		if (!mongoTemplate.exists(bookingQuery, "bookings")) {
			throw new ReviewEligibilityException("A completed booking is required to review this property.");
		}
	}

	private void refreshPropertyRating(ObjectId propertyId) {
		var reviewsCollection = mongoTemplate.getCollection("reviews");
		var match = new Document("$match", new Document("propertyId", propertyId));
		var group = new Document("$group", new Document("_id", null)
				.append("averageRating", new Document("$avg", "$rating"))
				.append("reviewCount", new Document("$sum", 1)));
		var summary = reviewsCollection.aggregate(List.of(match, group)).first();

		Double averageRating = null;
		var reviewCount = 0;
		if (summary != null) {
			var average = (Number) summary.get("averageRating");
			averageRating = Math.round(average.doubleValue() * 100.0) / 100.0;
			reviewCount = ((Number) summary.get("reviewCount")).intValue();
		}
		mongoTemplate.updateFirst(
				Query.query(Criteria.where("_id").is(propertyId)),
				new Update().set("rating", averageRating).set("reviewCount", reviewCount),
				"properties");
	}

	private StudentReview findOwnedReview(String reviewId, ObjectId studentId) {
		if (!ObjectId.isValid(reviewId)) {
			throw new ReviewNotFoundException();
		}
		var review = reviewRepository.findById(reviewId).orElseThrow(ReviewNotFoundException::new);
		if (!studentId.equals(review.getStudentId())) {
			throw new ReviewNotFoundException();
		}
		return review;
	}

	private static ObjectId parseId(String value, String label) {
		if (!ObjectId.isValid(value)) {
			throw new IllegalArgumentException("Enter a valid " + label + " ID.");
		}
		return new ObjectId(value);
	}

	private static ObjectId requireStudent(UserPrincipal principal) {
		if (principal == null || principal.getRole() != UserRole.STUDENT) {
			throw new AccessDeniedException("Only students can submit or manage reviews.");
		}
		var studentId = principal.getUser().getId();
		if (!ObjectId.isValid(studentId)) {
			throw new AccessDeniedException("The authenticated student account is invalid.");
		}
		return new ObjectId(studentId);
	}

	private static ObjectId requireOwner(UserPrincipal principal) {
		if (principal == null || principal.getRole() != UserRole.OWNER) {
			throw new AccessDeniedException("Only owners can view reviews for their properties.");
		}
		var ownerId = principal.getUser().getId();
		if (!ObjectId.isValid(ownerId)) {
			throw new AccessDeniedException("The authenticated owner account is invalid.");
		}
		return new ObjectId(ownerId);
	}

	private static ObjectId studentIdOrNull(UserPrincipal principal) {
		if (principal == null || principal.getRole() != UserRole.STUDENT) {
			return null;
		}
		var studentId = principal.getUser().getId();
		return ObjectId.isValid(studentId) ? new ObjectId(studentId) : null;
	}

	private static ReviewResponse toResponse(StudentReview review, ObjectId studentId) {
		return new ReviewResponse(
				review.getId(),
				review.getPropertyId().toHexString(),
				review.getStudentName(),
				review.getStudentAvatar(),
				review.getRating(),
				review.getTitle(),
				review.getComment(),
				true,
				studentId != null && studentId.equals(review.getStudentId()),
				review.getCreatedAt(),
				review.getUpdatedAt());
	}

	private static String cleanOptional(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
