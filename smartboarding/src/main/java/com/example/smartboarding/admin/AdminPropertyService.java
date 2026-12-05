package com.example.smartboarding.admin;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.example.smartboarding.admin.dto.AdminStatusRequest;
import com.example.smartboarding.audit.AuditService;
import com.example.smartboarding.owner.OwnerProfileRepository;
import com.example.smartboarding.owner.OwnerVerificationStatus;
import com.example.smartboarding.property.Property;
import com.example.smartboarding.property.PropertyModerationConflictException;
import com.example.smartboarding.property.PropertyModerationStatus;
import com.example.smartboarding.property.PropertyNotFoundException;
import com.example.smartboarding.property.PropertyRepository;
import com.example.smartboarding.property.PropertyService;
import com.example.smartboarding.property.PropertyStatus;
import com.example.smartboarding.property.dto.PropertyResponse;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserStatus;

@Service
public class AdminPropertyService {
	private static final int LIST_LIMIT = 500;

	private final PropertyRepository propertyRepository;
	private final PropertyService propertyService;
	private final OwnerProfileRepository ownerProfileRepository;
	private final UserRepository userRepository;
	private final MongoTemplate mongoTemplate;
	private final AuditService auditService;

	public AdminPropertyService(
			PropertyRepository propertyRepository,
			PropertyService propertyService,
			OwnerProfileRepository ownerProfileRepository,
			UserRepository userRepository,
			MongoTemplate mongoTemplate,
			AuditService auditService) {
		this.propertyRepository = propertyRepository;
		this.propertyService = propertyService;
		this.ownerProfileRepository = ownerProfileRepository;
		this.userRepository = userRepository;
		this.mongoTemplate = mongoTemplate;
		this.auditService = auditService;
	}

	public List<PropertyResponse> findProperties(
			String moderationStatus,
			String listingStatus,
			String search) {
		var requiredModerationStatus = moderationFilter(moderationStatus);
		var requiredListingStatus = listingFilter(listingStatus);
		var normalizedSearch = normalizeSearch(search);
		var properties = propertyRepository.findByStatusNotOrderByCreatedAtDesc(PropertyStatus.DELETED).stream()
				.filter(property -> requiredModerationStatus == null
						|| property.getEffectiveModerationStatus() == requiredModerationStatus)
				.filter(property -> requiredListingStatus == null || property.getStatus() == requiredListingStatus)
				.filter(property -> matchesSearch(property, normalizedSearch))
				.limit(LIST_LIMIT)
				.toList();
		return propertyService.getAdminResponses(properties);
	}

	public PropertyResponse getProperty(String propertyId, UserPrincipal administrator) {
		requireObjectId(propertyId);
		return propertyService.getProperty(propertyId, administrator);
	}

	public PropertyResponse approveProperty(String propertyId, UserPrincipal administrator) {
		return reviewProperty(propertyId, PropertyModerationStatus.APPROVED, null, administrator);
	}

	public PropertyResponse rejectProperty(
			String propertyId,
			String reason,
			UserPrincipal administrator) {
		if (!StringUtils.hasText(reason) || reason.length() > 500) {
			throw new IllegalArgumentException("A rejection reason between 1 and 500 characters is required.");
		}
		return reviewProperty(propertyId, PropertyModerationStatus.REJECTED, reason.trim(), administrator);
	}

	public PropertyResponse updateListingStatus(
			String propertyId,
			AdminStatusRequest request,
			UserPrincipal administrator) {
		var objectId = requireObjectId(propertyId);
		var nextStatus = listingStatus(request.status());
		var property = propertyRepository.findById(objectId.toHexString())
				.filter(existing -> existing.getStatus() != PropertyStatus.DELETED)
				.orElseThrow(PropertyNotFoundException::new);
		var owner = userRepository.findById(property.getOwnerId().toHexString())
				.orElseThrow(PropertyNotFoundException::new);
		if (nextStatus == PropertyStatus.ACTIVE) {
			if (property.getEffectiveModerationStatus() != PropertyModerationStatus.APPROVED) {
				throw new PropertyModerationConflictException(
						"Only an approved property can be activated.");
			}
			var ownerProfile = ownerProfileRepository.findByUserId(property.getOwnerId()).orElse(null);
			if (ownerProfile == null
					|| ownerProfile.getVerificationStatus() != OwnerVerificationStatus.APPROVED
					|| owner.getStatus() != UserStatus.ACTIVE
					|| !owner.isEmailVerified()) {
				throw new AccessDeniedException("Only a verified, active owner can publish this property.");
			}
		}
		if (property.getStatus() == nextStatus) {
			return propertyService.getProperty(objectId.toHexString(), administrator);
		}

		var now = Instant.now();
		var updated = mongoTemplate.findAndModify(
				Query.query(Criteria.where("_id").is(objectId)
						.and("status").is(property.getStatus().name())),
				new Update().set("status", nextStatus.name()).set("updatedAt", now),
				FindAndModifyOptions.options().returnNew(true),
				Property.class);
		if (updated == null) {
			throw new PropertyModerationConflictException("The property listing changed; reload and try again.");
		}

		auditService.recordAdminAction(
				administrator.getUser(),
				owner,
				nextStatus == PropertyStatus.SUSPENDED ? "PROPERTY_LISTING_SUSPENDED"
						: "PROPERTY_LISTING_ACTIVATED",
				"Property listing status changed for " + property.getPropertyName()
						+ " (ID: " + objectId.toHexString() + ").",
				request.reason(),
				property.getStatus().name(),
				nextStatus.name());
		return propertyService.getProperty(objectId.toHexString(), administrator);
	}

	private PropertyResponse reviewProperty(
			String propertyId,
			PropertyModerationStatus nextStatus,
			String reason,
			UserPrincipal administrator) {
		var objectId = requireObjectId(propertyId);
		var property = propertyRepository.findById(objectId.toHexString())
				.filter(existing -> existing.getStatus() != PropertyStatus.DELETED)
				.orElseThrow(PropertyNotFoundException::new);
		var owner = userRepository.findById(property.getOwnerId().toHexString())
				.orElseThrow(PropertyNotFoundException::new);
		var previousStatus = property.getEffectiveModerationStatus();
		if (previousStatus != PropertyModerationStatus.PENDING) {
			throw new PropertyModerationConflictException("Only a pending property can be reviewed.");
		}

		var pendingStatus = new Criteria().orOperator(
				Criteria.where("moderationStatus").is(PropertyModerationStatus.PENDING.name()),
				new Criteria().andOperator(
						Criteria.where("moderationStatus").exists(false),
						Criteria.where("status").ne(PropertyStatus.ACTIVE.name())));
		var updated = mongoTemplate.findAndModify(
				Query.query(new Criteria().andOperator(Criteria.where("_id").is(objectId), pendingStatus)),
				new Update()
						.set("moderationStatus", nextStatus.name())
						.set("moderationReason", reason)
						.set("moderationReviewedBy", new ObjectId(administrator.getUser().getId()))
						.set("moderationReviewedAt", Instant.now())
						.set("updatedAt", Instant.now()),
				FindAndModifyOptions.options().returnNew(true),
				Property.class);
		if (updated == null) {
			throw new PropertyModerationConflictException("The property has already been reviewed.");
		}

		auditService.recordAdminAction(
				administrator.getUser(),
				owner,
				nextStatus == PropertyModerationStatus.APPROVED
						? "PROPERTY_APPROVED" : "PROPERTY_REJECTED",
				"Property " + property.getPropertyName() + " (ID: " + objectId.toHexString() + ") was "
						+ nextStatus.name().toLowerCase(Locale.ROOT) + ".",
				reason,
				previousStatus.name(),
				nextStatus.name());
		return propertyService.getProperty(objectId.toHexString(), administrator);
	}

	private static ObjectId requireObjectId(String propertyId) {
		if (!ObjectId.isValid(propertyId)) {
			throw new PropertyNotFoundException();
		}
		return new ObjectId(propertyId);
	}

	private static PropertyModerationStatus moderationFilter(String value) {
		if (!StringUtils.hasText(value) || value.equalsIgnoreCase("all")) {
			return null;
		}
		return PropertyModerationStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
	}

	private static PropertyStatus listingFilter(String value) {
		if (!StringUtils.hasText(value) || value.equalsIgnoreCase("all")) {
			return null;
		}
		return listingStatus(value);
	}

	private static PropertyStatus listingStatus(String value) {
		var normalized = value.trim().toUpperCase(Locale.ROOT);
		return switch (normalized) {
			case "ACTIVE" -> PropertyStatus.ACTIVE;
			case "SUSPENDED" -> PropertyStatus.SUSPENDED;
			case "HIDDEN", "INACTIVE" -> PropertyStatus.HIDDEN;
			default -> throw new IllegalArgumentException(
					"Listing status must be Active, Suspended, or Hidden.");
		};
	}

	private static boolean matchesSearch(Property property, String search) {
		return search.isEmpty()
				|| contains(property.getPropertyName(), search)
				|| contains(property.getAddress(), search)
				|| contains(property.getCity(), search)
				|| contains(property.getNearestUniversity(), search);
	}

	private static boolean contains(String value, String search) {
		return value != null && value.toLowerCase(Locale.ROOT).contains(search);
	}

	private static String normalizeSearch(String search) {
		return search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
	}
}
