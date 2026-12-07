package com.example.smartboarding.student;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.example.smartboarding.complaint.StudentComplaintRepository;
import com.example.smartboarding.comparison.StudentComparisonRepository;
import com.example.smartboarding.favorite.StudentFavoriteRepository;
import com.example.smartboarding.property.Property;
import com.example.smartboarding.property.PropertyRepository;
import com.example.smartboarding.property.PropertyStatus;
import com.example.smartboarding.property.dto.PropertyResponse;
import com.example.smartboarding.property.PropertyService;
import com.example.smartboarding.property.search.PropertySearchService;
import com.example.smartboarding.review.StudentReviewRepository;
import com.example.smartboarding.review.dto.ReviewResponse;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.student.dto.StudentDashboardResponse;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.dto.UserProfileResponse;
import com.example.smartboarding.user.dto.StudentProfileData;

@Service
public class StudentDashboardService {
	private final MongoTemplate mongoTemplate;
	private final UserRepository userRepository;
	private final StudentFavoriteRepository favoriteRepository;
	private final StudentComparisonRepository comparisonRepository;
	private final StudentReviewRepository reviewRepository;
	private final StudentComplaintRepository complaintRepository;
	private final PropertyRepository propertyRepository;
	private final PropertyService propertyService;
	private final PropertySearchService propertySearchService;

	public StudentDashboardService(
			MongoTemplate mongoTemplate,
			UserRepository userRepository,
			StudentFavoriteRepository favoriteRepository,
			StudentComparisonRepository comparisonRepository,
			StudentReviewRepository reviewRepository,
			StudentComplaintRepository complaintRepository,
			PropertyRepository propertyRepository,
			PropertyService propertyService,
			PropertySearchService propertySearchService) {
		this.mongoTemplate = mongoTemplate;
		this.userRepository = userRepository;
		this.favoriteRepository = favoriteRepository;
		this.comparisonRepository = comparisonRepository;
		this.reviewRepository = reviewRepository;
		this.complaintRepository = complaintRepository;
		this.propertyRepository = propertyRepository;
		this.propertyService = propertyService;
		this.propertySearchService = propertySearchService;
	}

	public StudentDashboardResponse getDashboard(UserPrincipal principal) {
		var studentId = requireStudent(principal);
		var userId = studentId.toHexString();
		var user = userRepository.findById(userId).orElse(null);
		var profile = new UserProfileResponse(
				user == null ? null : com.example.smartboarding.auth.dto.UserResponse.from(user),
				user == null ? null : StudentProfileData.from(user),
				null);

		var favorite = favoriteRepository.findById(studentId).orElse(null);
		var compared = comparisonRepository.findById(studentId).orElse(null);
		var favoriteCount = favorite == null || favorite.getPropertyIds() == null
				? 0L : favorite.getPropertyIds().size();
		var comparedCount = compared == null || compared.getPropertyIds() == null
				? 0L : compared.getPropertyIds().size();

		var recentReviews = reviewRepository.findByStudentIdOrderByCreatedAtDesc(studentId).stream()
				.limit(5)
				.map(review -> new ReviewResponse(
						review.getId(),
						review.getPropertyId() == null ? null : review.getPropertyId().toHexString(),
						review.getStudentName(),
						review.getStudentAvatar(),
						review.getRating(),
						review.getTitle(),
						review.getComment(),
						true,
						true,
						review.getCreatedAt(),
						review.getUpdatedAt()))
				.toList();

		var recentComplaints = complaintRepository.findByStudentIdOrderBySubmittedAtDesc(studentId).stream()
				.limit(5)
				.map(complaint -> new com.example.smartboarding.complaint.dto.ComplaintResponse(
						complaint.getId(),
						complaint.getComplaintNumber(),
						complaint.getCategoryDisplay(),
						complaint.getTargetName(),
						complaint.getOwnerName(),
						complaint.getSubmittedBy(),
						null,
						complaint.getTitle(),
						complaint.getDescription(),
						complaint.getStatus() == null ? "Submitted" : complaint.getStatus().toFrontend(),
						complaint.getResolutionNotes(),
						complaint.getSubmittedAt(),
						complaint.getResolvedAt(),
						complaint.getInvestigationNotes(),
						complaint.getAdminRemarks(),
						complaint.getStudentResolutionFeedback(),
						List.of(),
						List.of()))
				.toList();

		var bookingData = bookingData(studentId);
		var recommendations = recommendations(principal);
		return new StudentDashboardResponse(
				profile,
				favoriteCount,
				comparedCount,
				List.of(),
				recentReviews,
				recentComplaints,
				(Map<String, Long>) bookingData.get("summary"),
				(List<Map<String, Object>>) bookingData.get("recent"),
				recommendations);
	}

	private Map<String, Object> bookingData(ObjectId studentId) {
		var summary = new HashMap<String, Long>();
		summary.put("totalBookings", 0L);
		summary.put("activeBookings", 0L);
		summary.put("pendingBookings", 0L);
		summary.put("completedBookings", 0L);
		var recent = new ArrayList<Map<String, Object>>();
		if (!mongoTemplate.collectionExists("bookings")) {
			return Map.of("summary", summary, "recent", recent);
		}

		var base = Criteria.where("studentId").is(studentId);
		summary.put("totalBookings", mongoTemplate.count(Query.query(base), "bookings"));
		summary.put("activeBookings", mongoTemplate.count(Query.query(
				Criteria.where("studentId").is(studentId)
						.and("bookingStatus").in("PENDING", "CONFIRMED", "CHECKED_IN")), "bookings"));
		summary.put("pendingBookings", mongoTemplate.count(Query.query(
				Criteria.where("studentId").is(studentId).and("bookingStatus").is("PENDING")), "bookings"));
		summary.put("completedBookings", mongoTemplate.count(Query.query(
				Criteria.where("studentId").is(studentId).and("bookingStatus").is("COMPLETED")), "bookings"));

		var bookings = mongoTemplate.find(
				Query.query(Criteria.where("studentId").is(studentId)).limit(20),
				Document.class,
				"bookings");
		bookings.sort((left, right) -> {
			var leftTime = instantValue(left.get("updatedAt"), left.get("createdAt"));
			var rightTime = instantValue(right.get("updatedAt"), right.get("createdAt"));
			if (leftTime == null && rightTime == null) return 0;
			if (leftTime == null) return 1;
			if (rightTime == null) return -1;
			return rightTime.compareTo(leftTime);
		});
		for (var booking : bookings.stream().limit(5).toList()) {
			var propertyId = booking.getObjectId("propertyId");
			String propertyName = null;
			if (propertyId != null) {
				propertyName = propertyRepository.findById(propertyId.toHexString())
						.map(Property::getPropertyName).orElse(null);
			}
			var item = new HashMap<String, Object>();
			item.put("id", booking.getObjectId("_id") == null
					? null : booking.getObjectId("_id").toHexString());
			item.put("propertyId", propertyId == null ? null : propertyId.toHexString());
			item.put("propertyName", propertyName);
			item.put("status", booking.getString("bookingStatus"));
			item.put("roomNumber", booking.getString("roomNumber"));
			item.put("moveInDate", booking.get("moveInDate"));
			item.put("monthlyRent", booking.get("monthlyRent"));
			recent.add(item);
		}
		return Map.of("summary", summary, "recent", recent);
	}

	private List<PropertyResponse> recommendations(UserPrincipal principal) {
		var filters = new HashMap<String, String>();
		filters.put("page", "0");
		filters.put("size", "50");
		filters.put("sortBy", "rating-desc");
		return propertySearchService.search(filters, principal).content();
	}

	private static ObjectId requireStudent(UserPrincipal principal) {
		if (principal == null || principal.getRole() != UserRole.STUDENT
				|| !ObjectId.isValid(principal.getUser().getId())) {
			throw new AccessDeniedException("Only authenticated students can access the student dashboard.");
		}
		return new ObjectId(principal.getUser().getId());
	}

	private static Instant instantValue(Object... values) {
		for (var value : values) {
			if (value instanceof Instant instant) {
				return instant;
			}
			if (value instanceof java.util.Date date) {
				return date.toInstant();
			}
		}
		return null;
	}
}
