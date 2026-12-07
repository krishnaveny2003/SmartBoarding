package com.example.smartboarding.admin;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.bson.Document;
import org.bson.types.Decimal128;
import org.bson.types.ObjectId;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;

import com.example.smartboarding.admin.dto.AdminDashboardResponse;
import com.example.smartboarding.admin.dto.AdminKpis;
import com.example.smartboarding.admin.dto.AdminOwnerResponse;
import com.example.smartboarding.admin.dto.AdminRecentRegistration;
import com.example.smartboarding.admin.dto.AdminStudentResponse;
import com.example.smartboarding.admin.dto.AdminStatusRequest;
import com.example.smartboarding.admin.dto.AdminUserDetailsResponse;
import com.example.smartboarding.admin.dto.BookingTrend;
import com.example.smartboarding.admin.dto.VerificationSlice;
import com.example.smartboarding.audit.AuditService;
import com.example.smartboarding.owner.OwnerProfile;
import com.example.smartboarding.owner.OwnerProfileRepository;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserNotFoundException;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;
import com.example.smartboarding.notification.NotificationService;
import com.example.smartboarding.notification.NotificationType;
import org.springframework.scheduling.annotation.Scheduled;

@Service
public class AdminService {
	private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH);
	private static final int LIST_LIMIT = 500;

	private final UserRepository userRepository;
	private final OwnerProfileRepository ownerProfileRepository;
	private final MongoTemplate mongoTemplate;
	private final AuditService auditService;
	private final NotificationService notificationService;

	public AdminService(
			UserRepository userRepository,
			OwnerProfileRepository ownerProfileRepository,
			MongoTemplate mongoTemplate,
			AuditService auditService) {
		this(userRepository, ownerProfileRepository, mongoTemplate, auditService, null);
	}

	@Autowired
	public AdminService(
			UserRepository userRepository,
			OwnerProfileRepository ownerProfileRepository,
			MongoTemplate mongoTemplate,
			AuditService auditService,
			NotificationService notificationService) {
		this.userRepository = userRepository;
		this.ownerProfileRepository = ownerProfileRepository;
		this.mongoTemplate = mongoTemplate;
		this.auditService = auditService;
		this.notificationService = notificationService;
	}

	public List<AdminStudentResponse> findStudents(String search, String status) {
		var normalizedSearch = normalizeSearch(search);
		var requiredStatus = parseStatusFilter(status);
		return userRepository.findByRole(UserRole.STUDENT).stream()
				.filter(user -> requiredStatus == null || user.getStatus() == requiredStatus)
				.map(AdminService::studentResponse)
				.filter(student -> contains(student.name(), normalizedSearch)
						|| contains(student.email(), normalizedSearch)
						|| contains(student.studentId(), normalizedSearch)
						|| contains(student.university(), normalizedSearch))
				.limit(LIST_LIMIT)
				.toList();
	}

	public List<AdminOwnerResponse> findOwners(String search, String status) {
		var normalizedSearch = normalizeSearch(search);
		var requiredStatus = parseStatusFilter(status);
		return userRepository.findByRole(UserRole.OWNER).stream()
				.filter(user -> requiredStatus == null || user.getStatus() == requiredStatus)
				.filter(user -> matchesOwnerSearch(user, normalizedSearch))
				.map(user -> ownerResponse(user, profileForOwner(user)))
				.limit(LIST_LIMIT)
				.toList();
	}

	public AdminUserDetailsResponse getUserDetails(String userId) {
		var user = userRepository.findById(userId).orElseThrow(UserNotFoundException::new);
		var owner = user.getRole() == UserRole.OWNER ? profileForOwner(user) : null;
		return new AdminUserDetailsResponse(
				user.getId(),
				user.getFullName(),
				user.getEmail(),
				user.getPhone(),
				user.getRole(),
				user.getStatus(),
				user.isEmailVerified(),
				user.getProfileImageUrl(),
				user.getCreatedAt(),
				user.getRole() == UserRole.STUDENT ? user.getStudentId() : null,
				user.getRole() == UserRole.STUDENT ? user.getUniversityName() : null,
				user.getRole() == UserRole.STUDENT ? user.getDegreeProgram() : null,
				owner == null ? null : mask(owner.getNicNumber()));
	}

	public List<AdminUserDetailsResponse> searchUsers(String role, String status, String search) {
		var requiredRole = StringUtils.hasText(role) && !role.equalsIgnoreCase("All")
				? UserRole.valueOf(role.trim().toUpperCase(Locale.ROOT)) : null;
		var requiredStatus = parseStatusFilter(status);
		var normalizedSearch = normalizeSearch(search);
		return userRepository.findAll().stream()
				.filter(user -> requiredRole == null || user.getRole() == requiredRole)
				.filter(user -> requiredStatus == null || user.getStatus() == requiredStatus)
				.filter(user -> contains(user.getFullName(), normalizedSearch)
						|| contains(user.getEmail(), normalizedSearch)
						|| contains(user.getPhone(), normalizedSearch))
				.limit(LIST_LIMIT)
				.map(user -> getUserDetails(user.getId()))
				.toList();
	}

	public List<AdminRecentRegistration> recentRegistrations(int limit) {
		if (limit < 1 || limit > 100) {
			throw new IllegalArgumentException("The recent registration limit must be between 1 and 100.");
		}
		return userRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, limit)).stream()
				.map(user -> new AdminRecentRegistration(
						user.getId(),
						user.getFullName(),
						user.getRole(),
						user.getStatus(),
						user.isEmailVerified(),
						user.getCreatedAt()))
				.toList();
	}

	public User changeStatus(
			String userId,
			AdminStatusRequest request,
			UserPrincipal administrator,
			UserRole expectedRole) {
		var target = userRepository.findById(userId).orElseThrow(UserNotFoundException::new);
		if (expectedRole != null && target.getRole() != expectedRole) {
			throw new UserNotFoundException();
		}
		if (target.getId().equals(administrator.getUser().getId())) {
			throw new AccessDeniedException("Administrators cannot change their own account status.");
		}
		var nextStatus = parseTargetStatus(request.status());
		if (target.getStatus() == nextStatus) {
			return target;
		}
		if (nextStatus == UserStatus.SUSPENDED && !StringUtils.hasText(request.reason())) {
			throw new IllegalArgumentException("A reason is required to suspend an account.");
		}
		if (nextStatus == UserStatus.SUSPENDED && request.suspensionDays() != null
				&& (request.suspensionDays() < 1 || request.suspensionDays() > 3650)) {
			throw new IllegalArgumentException("Suspension duration must be between 1 and 3650 days.");
		}
		if (nextStatus == UserStatus.ACTIVE && !target.isEmailVerified()) {
			throw new IllegalArgumentException("An account must have a verified email before activation.");
		}
		var previousStatus = target.getStatus();
		var now = Instant.now();
		target.setStatus(nextStatus);
		target.setUpdatedAt(now);
		if (nextStatus == UserStatus.SUSPENDED) {
			target.setSuspensionReason(request.reason().trim());
			target.setSuspendedAt(now);
			target.setSuspensionUntil(request.suspensionDays() == null
					? null
					: now.plus(request.suspensionDays(), ChronoUnit.DAYS));
		} else {
			target.setSuspensionReason(null);
			target.setSuspendedAt(null);
			target.setSuspensionUntil(null);
		}
		var savedUser = userRepository.save(target);
		if (target.getRole() == UserRole.OWNER && nextStatus == UserStatus.SUSPENDED) {
			mongoTemplate.updateMulti(
					Query.query(Criteria.where("ownerId").is(new ObjectId(savedUser.getId()))),
					new org.springframework.data.mongodb.core.query.Update()
							.set("status", com.example.smartboarding.property.PropertyStatus.SUSPENDED.name())
							.set("updatedAt", now),
					"properties");
		}
		var action = nextStatus == UserStatus.SUSPENDED ? "USER_SUSPENDED"
				: previousStatus == UserStatus.SUSPENDED ? "USER_REACTIVATED" : "USER_ACTIVATED";
		auditService.recordAdminAction(
				administrator.getUser(),
				savedUser,
				action,
				"Account status changed by administrator.",
				request.reason(),
				previousStatus.name(),
				nextStatus.name());
		if (target.getRole() == UserRole.OWNER && notificationService != null) {
			notificationService.createComplaint(
					new ObjectId(savedUser.getId()),
					nextStatus == UserStatus.SUSPENDED
							? NotificationType.OWNER_SUSPENDED
							: NotificationType.OWNER_SUSPENSION_CHANGED,
					nextStatus == UserStatus.SUSPENDED ? "Account suspended" : "Account status changed",
					nextStatus == UserStatus.SUSPENDED
							? "Your owner account was suspended. Reason: " + request.reason()
							: "Your owner account status changed to " + nextStatus.name() + ".",
					null,
					"/owner/profile");
			userRepository.findByRole(UserRole.ADMIN).forEach(admin ->
					notificationService.createComplaint(
							new ObjectId(admin.getId()),
							NotificationType.OWNER_SUSPENSION_CHANGED,
							"Owner suspension status changed",
							savedUser.getFullName() + " account status changed to " + nextStatus.name() + ".",
							null,
							"/admin/owners"));
		}
		return savedUser;
	}

	@Scheduled(fixedDelay = 60000)
	public void expireTemporarySuspensions() {
		var now = Instant.now();
		userRepository.findAll().stream()
				.filter(user -> user.getStatus() == UserStatus.SUSPENDED)
				.filter(user -> user.getSuspensionUntil() != null)
				.filter(user -> user.getSuspensionUntil().isBefore(now))
				.forEach(user -> {
					user.setStatus(UserStatus.ACTIVE);
					user.setSuspensionUntil(null);
					user.setSuspensionReason(null);
					user.setUpdatedAt(now);
					var saved = userRepository.save(user);
					auditService.recordAuthenticationEvent(saved,
							"OWNER_SUSPENSION_EXPIRED",
							"Temporary owner suspension expired automatically.");
					if (notificationService != null) {
						notificationService.createComplaint(
								new ObjectId(saved.getId()),
								NotificationType.OWNER_SUSPENSION_CHANGED,
								"Suspension ended",
								"Your temporary owner account suspension has expired.",
								null,
								"/owner/profile");
					}
				});
	}

	public AdminDashboardResponse getDashboardMetrics() {
		var kpis = new AdminKpis(
				userRepository.count(),
				userRepository.countByRole(UserRole.STUDENT),
				userRepository.countByRole(UserRole.OWNER),
				count("properties", new Document()),
				count("properties", new Document("verificationStatus", "APPROVED")),
				count("verification_requests", new Document("status", "PENDING")),
				count("bookings", new Document()),
				successfulPaymentsTotal(),
				userRepository.countByStatus(UserStatus.ACTIVE),
				userRepository.countByStatus(UserStatus.SUSPENDED),
				userRepository.countByStatus(UserStatus.PENDING_VERIFICATION));
		return new AdminDashboardResponse(
				kpis,
				recentRegistrations(10),
				bookingTrends(),
				verificationDistribution(),
				pendingVerificationQueue(),
				recentComplaints());
	}

	private List<BookingTrend> bookingTrends() {
		if (!mongoTemplate.collectionExists("bookings")) {
			return List.of();
		}
		var currentMonth = YearMonth.now(ZoneOffset.UTC);
		var firstMonth = currentMonth.minusMonths(5);
		var startDate = java.util.Date.from(firstMonth.atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC));
		var pipeline = List.of(
				new Document("$match", new Document("bookingDate", new Document("$gte", startDate))),
				new Document("$group", new Document("_id", new Document("$dateToString",
						new Document("format", "%Y-%m").append("date", "$bookingDate")))
						.append("bookings", new Document("$sum", 1))
						.append("confirmed", new Document("$sum", new Document("$cond",
								List.of(new Document("$eq", List.of("$status", "APPROVED")), 1, 0))))),
				new Document("$sort", new Document("_id", 1)));
		var byMonth = new HashMap<YearMonth, long[]>();
		for (var result : mongoTemplate.getCollection("bookings").aggregate(pipeline)) {
			var month = YearMonth.parse(result.getString("_id"));
			byMonth.put(month, new long[] {
					numberValue(result.get("bookings")),
					numberValue(result.get("confirmed"))
			});
		}
		var revenues = monthlyPaymentTotals(startDate);
		var trends = new ArrayList<BookingTrend>();
		for (var month = firstMonth; !month.isAfter(currentMonth); month = month.plusMonths(1)) {
			var totals = byMonth.getOrDefault(month, new long[] { 0, 0 });
			trends.add(new BookingTrend(
					month.format(MONTH_LABEL),
					totals[0],
					totals[1],
					revenues.getOrDefault(month, BigDecimal.ZERO)));
		}
		return trends;
	}

	private Map<YearMonth, BigDecimal> monthlyPaymentTotals(java.util.Date startDate) {
		var result = new HashMap<YearMonth, BigDecimal>();
		if (!mongoTemplate.collectionExists("payments")) {
			return result;
		}
		var pipeline = List.of(
				new Document("$match", new Document("paymentStatus", "SUCCESS")
						.append("paidAt", new Document("$gte", startDate))),
				new Document("$group", new Document("_id", new Document("$dateToString",
						new Document("format", "%Y-%m").append("date", "$paidAt")))
						.append("total", new Document("$sum", "$amount"))));
		for (var payment : mongoTemplate.getCollection("payments").aggregate(pipeline)) {
			result.put(YearMonth.parse(payment.getString("_id")), decimalValue(payment.get("total")));
		}
		return result;
	}

	private List<VerificationSlice> verificationDistribution() {
		if (!mongoTemplate.collectionExists("verification_requests")) {
			return List.of();
		}
		var pipeline = List.of(
				new Document("$group", new Document("_id", "$status").append("count", new Document("$sum", 1))));
		var colors = Map.of("PENDING", "#D9A441", "APPROVED", "#173F35", "REJECTED", "#D35D5D");
		var slices = new ArrayList<VerificationSlice>();
		for (var result : mongoTemplate.getCollection("verification_requests").aggregate(pipeline)) {
			var status = Objects.toString(result.get("_id"), "");
			if (colors.containsKey(status)) {
				slices.add(new VerificationSlice(
						status.substring(0, 1) + status.substring(1).toLowerCase(Locale.ROOT),
						numberValue(result.get("count")),
						colors.get(status)));
			}
		}
		return slices;
	}

	private List<Map<String, Object>> pendingVerificationQueue() {
		if (!mongoTemplate.collectionExists("verification_requests")) {
			return List.of();
		}
		var query = Query.query(Criteria.where("status").is("PENDING"))
				.with(Sort.by(Sort.Direction.DESC, "submittedAt")).limit(5);
		return mongoTemplate.find(query, Document.class, "verification_requests").stream()
				.map(this::pendingVerificationSummary)
				.toList();
	}

	private Map<String, Object> pendingVerificationSummary(Document request) {
		var summary = new HashMap<String, Object>();
		summary.put("id", Objects.toString(request.getObjectId("_id"), ""));
		summary.put("propertyAddress", request.getString("submittedAddress"));
		summary.put("electricityAccount", mask(request.getString("electricityBillNumber")));
		summary.put("status", "Pending");
		summary.put("submittedAt", instantValue(request.get("submittedAt")));
		var ownerId = objectIdValue(request.get("ownerId"));
		if (ownerId != null) {
			var owner = ownerProfileRepository.findById(ownerId.toHexString())
					.or(() -> ownerProfileRepository.findByUserId(ownerId));
			owner.ifPresent(profile -> {
				var user = userRepository.findById(profile.getUserId().toHexString());
				user.ifPresent(ownerUser -> {
					summary.put("ownerName", ownerUser.getFullName());
				});
				summary.put("ownerId", profile.getUserId().toHexString());
				summary.put("nic", mask(profile.getNicNumber()));
			});
		}
		return summary;
	}

	private List<Map<String, Object>> recentComplaints() {
		if (!mongoTemplate.collectionExists("complaints")) {
			return List.of();
		}
		var query = Query.query(Criteria.where("status").in(
				"OPEN", "UNDER_REVIEW", "SUBMITTED", "Under Investigation"))
				.with(Sort.by(Sort.Direction.DESC, "createdAt")).limit(4);
		return mongoTemplate.find(query, Document.class, "complaints").stream()
				.map(this::complaintSummary)
				.toList();
	}

	private Map<String, Object> complaintSummary(Document complaint) {
		var summary = new HashMap<String, Object>();
		summary.put("id", Objects.toString(complaint.getObjectId("_id"), ""));
		summary.put("title", Objects.toString(complaint.getString("category"), "Complaint"));
		summary.put("status", Objects.toString(complaint.getString("status"), "OPEN"));
		summary.put("submittedAt", instantValue(complaint.get("createdAt")));
		var reportedBy = objectIdValue(complaint.get("reportedBy"));
		if (reportedBy != null) {
			userRepository.findById(reportedBy.toHexString())
					.ifPresent(user -> summary.put("submittedBy", user.getFullName()));
		}
		var targetUserId = objectIdValue(complaint.get("reportedUserId"));
		if (targetUserId != null) {
			userRepository.findById(targetUserId.toHexString())
					.ifPresent(user -> summary.put("targetName", user.getFullName()));
		}
		return summary;
	}

	private BigDecimal successfulPaymentsTotal() {
		if (!mongoTemplate.collectionExists("payments")) {
			return BigDecimal.ZERO;
		}
		var pipeline = List.of(
				new Document("$match", new Document("paymentStatus", "SUCCESS")),
				new Document("$group", new Document("_id", null).append("total", new Document("$sum", "$amount"))));
		var total = mongoTemplate.getCollection("payments").aggregate(pipeline).first();
		return total == null ? BigDecimal.ZERO : decimalValue(total.get("total"));
	}

	private long count(String collection, Document filter) {
		return mongoTemplate.collectionExists(collection)
				? mongoTemplate.getCollection(collection).countDocuments(filter)
				: 0;
	}

	private OwnerProfile profileForOwner(User user) {
		return ownerProfileRepository.findByUserId(new ObjectId(user.getId())).orElse(null);
	}

	private boolean matchesOwnerSearch(User user, String search) {
		if (search.isEmpty()
				|| contains(user.getFullName(), search)
				|| contains(user.getEmail(), search)
				|| contains(user.getPhone(), search)) {
			return true;
		}
		var profile = profileForOwner(user);
		return profile != null
				&& (contains(profile.getNicNumber(), search) || contains(profile.getAddress(), search));
	}

	private static AdminStudentResponse studentResponse(User user) {
		return new AdminStudentResponse(
				user.getId(),
				user.getFullName(),
				user.getEmail(),
				user.getProfileImageUrl(),
				user.getUniversityName(),
				user.getDegreeProgram(),
				user.getStudentId(),
				user.getPhone(),
				null,
				user.getCreatedAt(),
				displayStatus(user.getStatus()));
	}

	private static AdminOwnerResponse ownerResponse(User user, OwnerProfile profile) {
		return new AdminOwnerResponse(
				user.getId(),
				user.getFullName(),
				user.getEmail(),
				user.getProfileImageUrl(),
				user.getPhone(),
				null,
				profile == null ? null : mask(profile.getNicNumber()),
				null,
				profile == null || profile.getVerificationStatus() == null
						? null : displayStatus(profile.getVerificationStatus().name()),
				user.getCreatedAt(),
				displayStatus(user.getStatus()),
				user.getSuspensionReason(),
				user.getSuspendedAt(),
				user.getSuspensionUntil(),
				profile == null ? null : profile.getComplaintWarningAt(),
				profile == null ? null : profile.getComplaintWarningReason(),
				profile == null ? null : profile.getComplaintWarningExplanation());
	}

	private static UserStatus parseStatusFilter(String status) {
		if (!StringUtils.hasText(status) || status.equalsIgnoreCase("All")) {
			return null;
		}
		return UserStatus.valueOf(status.trim().toUpperCase(Locale.ROOT).replace(' ', '_'));
	}

	private static UserStatus parseTargetStatus(String status) {
		var parsed = UserStatus.valueOf(status.trim().toUpperCase(Locale.ROOT).replace(' ', '_'));
		if (parsed != UserStatus.ACTIVE && parsed != UserStatus.SUSPENDED) {
			throw new IllegalArgumentException("Account status must be Active or Suspended.");
		}
		return parsed;
	}

	private static String displayStatus(UserStatus status) {
		return displayStatus(status.name());
	}

	private static String displayStatus(String status) {
		var normalized = status.toLowerCase(Locale.ROOT).replace('_', ' ');
		return Character.toUpperCase(normalized.charAt(0)) + normalized.substring(1);
	}

	private static boolean contains(String value, String search) {
		return search.isEmpty() || value != null && value.toLowerCase(Locale.ROOT).contains(search);
	}

	private static String normalizeSearch(String search) {
		return search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
	}

	private static String mask(String value) {
		if (!StringUtils.hasText(value)) {
			return null;
		}
		var visibleCharacters = Math.min(4, value.length());
		return "*".repeat(value.length() - visibleCharacters) + value.substring(value.length() - visibleCharacters);
	}

	private static ObjectId objectIdValue(Object value) {
		if (value instanceof ObjectId objectId) {
			return objectId;
		}
		if (value instanceof String string && ObjectId.isValid(string)) {
			return new ObjectId(string);
		}
		return null;
	}

	private static Instant instantValue(Object value) {
		if (value instanceof java.util.Date date) {
			return date.toInstant();
		}
		return value instanceof Instant instant ? instant : null;
	}

	private static BigDecimal decimalValue(Object value) {
		if (value instanceof Decimal128 decimal) {
			return decimal.bigDecimalValue();
		}
		return value instanceof BigDecimal decimal ? decimal
				: value instanceof Number number ? BigDecimal.valueOf(number.doubleValue()) : BigDecimal.ZERO;
	}

	private static long numberValue(Object value) {
		if (value instanceof Number number) {
			return number.longValue();
		}
		return 0;
	}
}
