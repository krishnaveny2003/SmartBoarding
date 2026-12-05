package com.example.smartboarding.owner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.security.access.AccessDeniedException;

import com.example.smartboarding.property.Property;
import com.example.smartboarding.property.PropertyRepository;
import com.example.smartboarding.property.PropertyService;
import com.example.smartboarding.property.PropertyStatus;
import com.example.smartboarding.property.GenderPreference;
import com.example.smartboarding.property.dto.PropertyCreateRequest;
import com.example.smartboarding.property.dto.PropertyResponse;
import com.example.smartboarding.room.RoomAvailabilityService;
import com.example.smartboarding.room.dto.RoomResponse;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRole;

@ExtendWith(MockitoExtension.class)
class OwnerDashboardServiceTests {
	private static final ObjectId OWNER_ID = new ObjectId("507f1f77bcf86cd799439011");
	private static final ObjectId PROPERTY_ONE_ID = new ObjectId("507f1f77bcf86cd799439012");
	private static final ObjectId PROPERTY_TWO_ID = new ObjectId("507f1f77bcf86cd799439013");

	@Mock
	private OwnerProfileRepository ownerProfileRepository;

	@Mock
	private PropertyRepository propertyRepository;

	@Mock
	private PropertyService propertyService;

	@Mock
	private RoomAvailabilityService roomAvailabilityService;

	@Mock
	private MongoTemplate mongoTemplate;

	@Test
	void aggregatesOwnerPropertyCountsAndReturnsRoomOccupancyAndRecentActivity() {
		var firstCreated = Instant.parse("2026-01-01T10:00:00Z");
		var secondCreated = Instant.parse("2026-01-02T10:00:00Z");
		var secondUpdated = Instant.parse("2026-02-01T10:00:00Z");
		var activeProperty = property(PROPERTY_ONE_ID, "Active Lodge", PropertyStatus.ACTIVE, firstCreated, firstCreated);
		var hiddenProperty = property(PROPERTY_TWO_ID, "Hidden Lodge", PropertyStatus.HIDDEN, secondCreated, secondUpdated);
		var ownerProfile = new OwnerProfile();
		ownerProfile.setUserId(OWNER_ID);
		ownerProfile.setVerificationStatus(OwnerVerificationStatus.APPROVED);
		ownerProfile.setRegistrationPropertyName("Green View Lodge");
		ownerProfile.setRegistrationPropertyType("BOARDING_HOUSE");
		ownerProfile.setRegistrationPropertyGender("Boys");
		ownerProfile.setRegistrationPropertyAddress("42 Main Road");
		ownerProfile.setRegistrationPropertyLatitude(6.9744);
		ownerProfile.setRegistrationPropertyLongitude(79.9161);
		when(ownerProfileRepository.findByUserId(OWNER_ID)).thenReturn(Optional.of(ownerProfile));
		when(propertyRepository.findByOwnerIdAndStatusNotOrderByCreatedAtDesc(OWNER_ID, PropertyStatus.DELETED))
				.thenReturn(List.of(hiddenProperty, activeProperty));
		when(mongoTemplate.collectionExists("properties")).thenReturn(true);
		when(mongoTemplate.aggregate(any(Aggregation.class), eq("properties"), eq(Document.class)))
				.thenReturn(new AggregationResults<>(List.of(
						new Document("_id", "ACTIVE").append("count", 1L),
						new Document("_id", "HIDDEN").append("count", 1L)), new Document()));
		var activeRoom = room("507f1f77bcf86cd799439014", PROPERTY_ONE_ID, 2, 1, 1);
		var inactiveRoom = room("507f1f77bcf86cd799439015", PROPERTY_TWO_ID, 3, 1, 2);
		when(roomAvailabilityService.getByPropertyIds(anyCollection(), eq(false))).thenReturn(Map.of(
				PROPERTY_ONE_ID, List.of(activeRoom),
				PROPERTY_TWO_ID, List.of(inactiveRoom)));
		var principal = new UserPrincipal(owner());
		when(propertyService.getProperty(hiddenProperty.getId(), principal)).thenReturn(response(hiddenProperty));
		when(propertyService.getProperty(activeProperty.getId(), principal)).thenReturn(response(activeProperty));

		var result = new OwnerDashboardService(
				ownerProfileRepository, propertyRepository, propertyService, roomAvailabilityService, mongoTemplate)
				.getDashboard(principal);

		assertEquals(2, result.totalProperties());
		assertEquals(1, result.activeProperties());
		assertEquals(1, result.inactiveProperties());
		assertNull(result.pendingPropertyVerification());
		assertFalse(result.propertyVerificationTracked());
		assertEquals(2, result.totalRooms());
		assertEquals(5, result.totalBeds());
		assertEquals(2, result.occupiedBeds());
		assertEquals(3, result.availableBeds());
		assertEquals("APPROVED", result.ownerVerificationStatus());
		assertEquals("Hidden Lodge", result.registrationProperty().name());
		assertEquals("Male/Boys", result.registrationProperty().genderCategory());
		assertEquals("Hidden Lodge address", result.registrationProperty().address());
		assertEquals("UPDATED", result.recentPropertyActivities().get(0).activityType());
		assertEquals("Hidden Lodge", result.recentPropertyActivities().get(0).propertyName());
	}

	@Test
	void rejectsDashboardAccessForNonOwnersBeforeReadingData() {
		var student = new User();
		student.setId(OWNER_ID.toHexString());
		student.setRole(UserRole.STUDENT);

		assertThrows(AccessDeniedException.class,
				() -> new OwnerDashboardService(
						ownerProfileRepository, propertyRepository, propertyService, roomAvailabilityService, mongoTemplate)
						.getDashboard(new UserPrincipal(student)));

		verify(ownerProfileRepository, never()).findByUserId(any(ObjectId.class));
	}

	@Test
	void migratesLegacyRegistrationDetailsIntoTheOwnerPropertyRecord() {
		var ownerProfile = new OwnerProfile();
		ownerProfile.setUserId(OWNER_ID);
		ownerProfile.setVerificationStatus(OwnerVerificationStatus.APPROVED);
		ownerProfile.setRegistrationPropertyName("Registered Lodge");
		ownerProfile.setRegistrationPropertyType("BOARDING_HOUSE");
		ownerProfile.setRegistrationPropertyGender("Boys");
		ownerProfile.setRegistrationPropertyAddress("42 Main Road");
		ownerProfile.setRegistrationPropertyLatitude(6.9744);
		ownerProfile.setRegistrationPropertyLongitude(79.9161);
		var property = property(PROPERTY_ONE_ID, "Registered Lodge", PropertyStatus.HIDDEN,
				Instant.now(), Instant.now());
		var principal = new UserPrincipal(owner());
		when(ownerProfileRepository.findByUserId(OWNER_ID)).thenReturn(Optional.of(ownerProfile));
		when(propertyRepository.findByOwnerIdAndStatusNotOrderByCreatedAtDesc(OWNER_ID, PropertyStatus.DELETED))
				.thenReturn(List.of(), List.of(property));
		when(propertyService.createProperty(any(PropertyCreateRequest.class), eq(principal)))
				.thenReturn(response(property));
		when(mongoTemplate.collectionExists("properties")).thenReturn(true);
		when(mongoTemplate.aggregate(any(Aggregation.class), eq("properties"), eq(Document.class)))
				.thenReturn(new AggregationResults<>(List.of(), new Document()));
		when(roomAvailabilityService.getByPropertyIds(anyCollection(), eq(false))).thenReturn(Map.of());
		when(propertyService.getProperty(property.getId(), principal)).thenReturn(response(property));

		var result = new OwnerDashboardService(
				ownerProfileRepository, propertyRepository, propertyService, roomAvailabilityService, mongoTemplate)
				.getDashboard(principal);

		assertEquals("Registered Lodge", result.registrationProperty().name());
		verify(propertyService).createProperty(any(PropertyCreateRequest.class), eq(principal));
	}

	private static Property property(
			ObjectId id,
			String name,
			PropertyStatus status,
			Instant createdAt,
			Instant updatedAt) {
		var property = new Property();
		property.setId(id.toHexString());
		property.setOwnerId(OWNER_ID);
		property.setPropertyName(name);
		property.setPropertyType("BOARDING_HOUSE");
		property.setDescription(name + " description");
		property.setAddress(name + " address");
		property.setCity("Kelaniya");
		property.setNearestUniversity("University of Kelaniya");
		property.setGenderType(GenderPreference.MALE);
		property.setStatus(status);
		property.setCreatedAt(createdAt);
		property.setUpdatedAt(updatedAt);
		return property;
	}

	private static PropertyResponse response(Property property) {
		return new PropertyResponse(
				property.getId(), OWNER_ID.toHexString(), null, null, property.getPropertyName(),
				property.getPropertyType(), property.getDescription(), property.getAddress(), property.getCity(),
				property.getNearestUniversity(), property.getGenderType().toFrontend(), null, null, null, null, null,
				null, null, property.getStatus() == PropertyStatus.ACTIVE ? "Active" : "Hidden", "APPROVED",
				List.of(), List.of(), List.of(), property.getCreatedAt(), property.getUpdatedAt(), null, 0,
				null, null, property.getEffectiveModerationStatus().name(), property.getModerationReason(),
				property.getModerationReviewedBy() == null
						? null : property.getModerationReviewedBy().toHexString(),
				property.getModerationReviewedAt(), null);
	}

	private static RoomResponse room(
			String id, ObjectId propertyId, int totalBeds, int occupiedBeds, int availableBeds) {
		return new RoomResponse(
				id, propertyId.toHexString(), id, "Shared", totalBeds, occupiedBeds, availableBeds,
				new BigDecimal("10000"), false, null, List.of(), null, null, "ACTIVE", null, null,
				List.of(), List.of());
	}

	private static User owner() {
		var owner = new User();
		owner.setId(OWNER_ID.toHexString());
		owner.setRole(UserRole.OWNER);
		return owner;
	}
}
