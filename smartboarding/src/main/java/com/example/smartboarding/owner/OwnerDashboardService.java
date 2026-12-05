package com.example.smartboarding.owner;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.example.smartboarding.owner.dto.OwnerDashboardResponse;
import com.example.smartboarding.owner.dto.PropertyActivityResponse;
import com.example.smartboarding.property.Property;
import com.example.smartboarding.property.PropertyRepository;
import com.example.smartboarding.property.PropertyStatus;
import com.example.smartboarding.property.PropertyService;
import com.example.smartboarding.property.dto.PropertyCreateRequest;
import com.example.smartboarding.property.dto.PropertyResponse;
import com.example.smartboarding.room.RoomAvailabilityService;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.UserRole;

@Service
public class OwnerDashboardService {
	private static final int RECENT_ACTIVITY_LIMIT = 5;

	private final OwnerProfileRepository ownerProfileRepository;
	private final PropertyRepository propertyRepository;
	private final PropertyService propertyService;
	private final RoomAvailabilityService roomAvailabilityService;
	private final MongoTemplate mongoTemplate;

	public OwnerDashboardService(
			OwnerProfileRepository ownerProfileRepository,
			PropertyRepository propertyRepository,
			PropertyService propertyService,
			RoomAvailabilityService roomAvailabilityService,
			MongoTemplate mongoTemplate) {
		this.ownerProfileRepository = ownerProfileRepository;
		this.propertyRepository = propertyRepository;
		this.propertyService = propertyService;
		this.roomAvailabilityService = roomAvailabilityService;
		this.mongoTemplate = mongoTemplate;
	}

	public OwnerDashboardResponse getDashboard(UserPrincipal principal) {
		var ownerId = requireOwnerId(principal);
		var ownerProfile = ownerProfileRepository.findByUserId(ownerId)
				.orElseThrow(com.example.smartboarding.user.UserNotFoundException::new);
		var properties = propertyRepository.findByOwnerIdAndStatusNotOrderByCreatedAtDesc(
				ownerId, PropertyStatus.DELETED);
		if (properties.isEmpty() && hasRegistrationProperty(ownerProfile)) {
			propertyService.createProperty(
					new PropertyCreateRequest(
							null, null, null, null, null, null, null, null, null, null, null, null, null,
							List.of(), List.of(), List.of()),
					principal);
			properties = propertyRepository.findByOwnerIdAndStatusNotOrderByCreatedAtDesc(
					ownerId, PropertyStatus.DELETED);
		}
		var propertyCounts = countPropertiesByStatus(ownerId);
		var totalProperties = propertyCounts.values().stream().mapToLong(Long::longValue).sum();
		var activeProperties = propertyCounts.getOrDefault(PropertyStatus.ACTIVE.name(), 0L);
		var roomsByProperty = roomAvailabilityService.getByPropertyIds(
				properties.stream()
						.map(Property::getId)
						.filter(ObjectId::isValid)
						.map(ObjectId::new)
						.toList(),
				false);
		var rooms = roomsByProperty.values().stream().flatMap(List::stream).toList();
		var totalBeds = rooms.stream().mapToLong(room -> room.totalBeds()).sum();
		var occupiedBeds = rooms.stream().mapToLong(room -> room.occupiedBeds()).sum();
		var availableBeds = rooms.stream().mapToLong(room -> room.availableBeds()).sum();
		var recentActivities = recentActivities(properties);
		var propertyResponses = properties.stream()
				.map(property -> propertyService.getProperty(property.getId(), principal))
				.toList();

		return new OwnerDashboardResponse(
				totalProperties,
				activeProperties,
				totalProperties - activeProperties,
				null,
				false,
				rooms.size(),
				totalBeds,
				occupiedBeds,
				availableBeds,
				ownerProfile.getVerificationStatus() == null
						? "UNKNOWN" : ownerProfile.getVerificationStatus().name(),
				recentActivities,
				propertyResponses.stream().findFirst().orElse(null),
				propertyResponses);
	}

	private static boolean hasRegistrationProperty(OwnerProfile ownerProfile) {
		return ownerProfile.getRegistrationPropertyName() != null
				&& !ownerProfile.getRegistrationPropertyName().isBlank()
				&& ownerProfile.getRegistrationPropertyAddress() != null
				&& !ownerProfile.getRegistrationPropertyAddress().isBlank()
				&& ownerProfile.getRegistrationPropertyGender() != null
				&& !ownerProfile.getRegistrationPropertyGender().isBlank();
	}

	private Map<String, Long> countPropertiesByStatus(ObjectId ownerId) {
		if (!mongoTemplate.collectionExists("properties")) {
			return Map.of();
		}
		var aggregation = Aggregation.newAggregation(
				Aggregation.match(Criteria.where("ownerId").is(ownerId)
						.and("status").ne(PropertyStatus.DELETED.name())),
				Aggregation.group("status").count().as("count"));
		var counts = new HashMap<String, Long>();
		for (var result : mongoTemplate.aggregate(aggregation, "properties", Document.class).getMappedResults()) {
			if (result.get("_id") instanceof String status && result.get("count") instanceof Number count) {
				counts.put(status, count.longValue());
			}
		}
		return counts;
	}

	private static List<PropertyActivityResponse> recentActivities(List<Property> properties) {
		var recent = new ArrayList<>(properties);
		recent.sort(Comparator.comparing(
				OwnerDashboardService::activityTimestamp,
				Comparator.nullsLast(Comparator.reverseOrder())));
		return recent.stream()
				.limit(RECENT_ACTIVITY_LIMIT)
				.map(property -> new PropertyActivityResponse(
						property.getId(),
						property.getPropertyName(),
						isNewProperty(property) ? "CREATED" : "UPDATED",
						property.getStatus() == null ? null : property.getStatus().name(),
						activityTimestamp(property)))
				.toList();
	}

	private static java.time.Instant activityTimestamp(Property property) {
		return property.getUpdatedAt() == null ? property.getCreatedAt() : property.getUpdatedAt();
	}

	private static boolean isNewProperty(Property property) {
		return property.getCreatedAt() != null
				&& (property.getUpdatedAt() == null || !property.getUpdatedAt().isAfter(property.getCreatedAt()));
	}

	private static ObjectId requireOwnerId(UserPrincipal principal) {
		if (principal == null || principal.getRole() != UserRole.OWNER
				|| !ObjectId.isValid(principal.getUser().getId())) {
			throw new AccessDeniedException("Only authenticated owners can access the owner dashboard.");
		}
		return new ObjectId(principal.getUser().getId());
	}
}
