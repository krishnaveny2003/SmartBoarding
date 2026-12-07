package com.example.smartboarding.property;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.example.smartboarding.facility.FacilityService;
import com.example.smartboarding.facility.PropertyFacilityService;
import com.example.smartboarding.owner.OwnerProfile;
import com.example.smartboarding.owner.OwnerProfileRepository;
import com.example.smartboarding.owner.OwnerVerificationStatus;
import com.example.smartboarding.property.dto.PropertyCreateRequest;
import com.example.smartboarding.property.dto.PropertyResponse;
import com.example.smartboarding.property.dto.PropertyUpdateRequest;
import com.example.smartboarding.room.RoomAvailabilityService;
import com.example.smartboarding.room.dto.RoomResponse;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;

@ExtendWith(MockitoExtension.class)
class PropertyServiceTests {
	private static final String OWNER_ID = "507f1f77bcf86cd799439011";
	private static final String OTHER_OWNER_ID = "507f1f77bcf86cd799439012";
	private static final String PROPERTY_ID = "507f1f77bcf86cd799439013";

	@Mock
	private PropertyRepository propertyRepository;

	@Mock
	private PropertyImageRepository propertyImageRepository;

	@Mock
	private OwnerProfileRepository ownerProfileRepository;

	@Mock
	private UserRepository userRepository;

	@Mock
	private com.example.smartboarding.storage.SupabaseStorageService storageService;

	@Mock
	private RoomAvailabilityService roomAvailabilityService;

	@Mock
	private FacilityService facilityService;

	@Mock
	private PropertyFacilityService propertyFacilityService;

	@InjectMocks
	private PropertyService propertyService;

	@BeforeEach
	void setUpRoomAvailability() {
		lenient().when(roomAvailabilityService.getByPropertyIds(anyCollection(), anyBoolean())).thenReturn(Map.of());
		lenient().when(roomAvailabilityService.getForProperty(any(ObjectId.class), anyBoolean())).thenReturn(List.of());
		lenient().when(facilityService.validateSelection(anyList()))
				.thenAnswer(invocation -> invocation.getArgument(0));
		lenient().when(ownerProfileRepository.claimProperty(any(ObjectId.class), any(ObjectId.class))).thenReturn(1L);
	}

	@Test
	void createsHiddenPropertyForAuthenticatedOwnerAndDoesNotUseFrontendOwnerId() {
		var profile = ownerProfile(OWNER_ID, OwnerVerificationStatus.APPROVED);
		var owner = owner(OWNER_ID);
		when(ownerProfileRepository.findByUserId(new ObjectId(OWNER_ID))).thenReturn(Optional.of(profile));
		when(userRepository.findById(OWNER_ID)).thenReturn(Optional.of(owner));
		when(propertyRepository.save(any(Property.class))).thenAnswer(invocation -> {
			var property = invocation.getArgument(0, Property.class);
			property.setId(PROPERTY_ID);
			return property;
		});

		var result = propertyService.createProperty(
				request(List.of(), List.of(), List.of()),
				new UserPrincipal(owner));

		var savedProperty = ArgumentCaptor.forClass(Property.class);
		verify(propertyRepository).save(savedProperty.capture());
		assertEquals(new ObjectId(OWNER_ID), savedProperty.getValue().getOwnerId());
		assertEquals(PropertyStatus.HIDDEN, savedProperty.getValue().getStatus());
		assertEquals("Male/Boys", result.genderCategory());
		assertEquals("Hidden", result.status());
		assertEquals(PROPERTY_ID, result.id());
		assertEquals("BOARDING_HOUSE", result.propertyType());
		assertEquals("Dalugama", result.area());
		assertEquals("Student accommodation with study areas.", savedProperty.getValue().getDescription());
		assertEquals("Kelaniya", savedProperty.getValue().getCity());
		assertEquals("University of Kelaniya", savedProperty.getValue().getNearestUniversity());
		assertEquals(new BigDecimal("25000"), savedProperty.getValue().getMonthlyRent());
		assertEquals(new BigDecimal("10000"), savedProperty.getValue().getDepositAmount());
		assertEquals("No. 45, Temple Road, Dalugama, Kelaniya", savedProperty.getValue().getAddress());
		assertEquals("No. 45", savedProperty.getValue().getBuildingNumber());
		assertEquals("Temple Road", savedProperty.getValue().getStreetName());
		assertEquals("Kelaniya", savedProperty.getValue().getCity());
		assertEquals(savedProperty.getValue().getAddress(), result.address());
		assertEquals("No. 45", result.buildingNumber());
		assertEquals("Temple Road", result.streetName());
		assertEquals(6.9744, savedProperty.getValue().getLatitude());
		assertEquals(79.9161, savedProperty.getValue().getLongitude());
		assertEquals(0.0, savedProperty.getValue().getDistanceKm());
		assertEquals("Dalugama, approximately 0 m straight-line to University of Kelaniya",
				savedProperty.getValue().getDistanceDisplay());
		assertEquals("Dalugama", savedProperty.getValue().getPresetReferenceName());
		assertEquals(UniversityDistanceCalculator.CALCULATION_TYPE,
				savedProperty.getValue().getDistanceCalculationType());
	}

	@Test
	void createsFacilitiesOnlyDraftUsingOwnerRegistrationDetails() {
		var profile = ownerProfile(OWNER_ID, OwnerVerificationStatus.APPROVED);
		profile.setRegistrationPropertyName("Green View Lodge");
		profile.setRegistrationPropertyType("BOARDING_HOUSE");
		profile.setRegistrationPropertyGender("Boys");
		profile.setRegistrationPropertyAddress("45 Temple Road");
		profile.setRegistrationPropertyBuildingNumber("45");
		profile.setRegistrationPropertyStreetName("Temple Road");
		profile.setRegistrationPropertyArea("Dalugama");
		profile.setRegistrationPropertyLatitude(6.9744);
		profile.setRegistrationPropertyLongitude(79.9161);
		var owner = owner(OWNER_ID);
		when(ownerProfileRepository.findByUserId(new ObjectId(OWNER_ID))).thenReturn(Optional.of(profile));
		when(userRepository.findById(OWNER_ID)).thenReturn(Optional.of(owner));
		when(propertyRepository.save(any(Property.class))).thenAnswer(invocation -> {
			var property = invocation.getArgument(0, Property.class);
			property.setId(PROPERTY_ID);
			return property;
		});

		var facilitiesOnlyRequest = new PropertyCreateRequest(
				null, null, null, null, null, null, null, null, null, null, null, null, null,
				List.of("High-Speed Wi-Fi"), List.of(), List.of(), "Dalugama");
		var result = propertyService.createProperty(facilitiesOnlyRequest, new UserPrincipal(owner));

		var savedProperty = ArgumentCaptor.forClass(Property.class);
		verify(propertyRepository).save(savedProperty.capture());
		assertEquals("Green View Lodge", result.name());
		assertEquals("45, Temple Road, Dalugama, Kelaniya", result.address());
		assertEquals(6.9744, result.latitude());
		assertEquals(79.9161, result.longitude());
		assertEquals(List.of("High-Speed Wi-Fi"), savedProperty.getValue().getAmenities());
		assertEquals(PropertyStatus.HIDDEN, savedProperty.getValue().getStatus());
		assertNull(savedProperty.getValue().getMonthlyRent());
		assertNull(savedProperty.getValue().getNearestUniversity());
	}

	@Test
	void propertyCreationCannotOverrideDetailsAlreadySavedAtOwnerRegistration() {
		var profile = ownerProfile(OWNER_ID, OwnerVerificationStatus.APPROVED);
		profile.setRegistrationPropertyName("Registered Lodge");
		profile.setRegistrationPropertyType("HOSTEL");
		profile.setRegistrationPropertyGender("Girls");
		profile.setRegistrationPropertyAddress("Registered Address");
		profile.setRegistrationPropertyBuildingNumber("No. 12");
		profile.setRegistrationPropertyStreetName("Lake Road");
		profile.setRegistrationPropertyArea("Dalugama");
		profile.setRegistrationPropertyLatitude(7.0);
		profile.setRegistrationPropertyLongitude(80.0);
		var owner = owner(OWNER_ID);
		when(ownerProfileRepository.findByUserId(new ObjectId(OWNER_ID))).thenReturn(Optional.of(profile));
		when(propertyRepository.save(any(Property.class))).thenAnswer(invocation -> {
			var property = invocation.getArgument(0, Property.class);
			property.setId(PROPERTY_ID);
			return property;
		});

		var result = propertyService.createProperty(
				request(List.of(), List.of(), List.of()), new UserPrincipal(owner));

		assertEquals("Registered Lodge", result.name());
		assertEquals("HOSTEL", result.propertyType());
		assertEquals("Female/Girls", result.genderCategory());
		assertEquals("No. 12, Lake Road, Dalugama, Kelaniya", result.address());
		assertEquals("No. 12", result.buildingNumber());
		assertEquals("Lake Road", result.streetName());
		assertEquals("Dalugama", result.area());
		assertEquals(7.0, result.latitude());
		assertEquals(80.0, result.longitude());
	}

	@Test
	void rejectsAnInvalidAreaBeforePersistingTheProperty() {
		var profile = ownerProfile(OWNER_ID, OwnerVerificationStatus.APPROVED);
		var owner = owner(OWNER_ID);
		when(ownerProfileRepository.findByUserId(new ObjectId(OWNER_ID))).thenReturn(Optional.of(profile));

		assertThrows(IllegalArgumentException.class,
				() -> propertyService.createProperty(
						new PropertyCreateRequest(
								"Green View Lodge", "BOARDING_HOUSE", "Description", "45 Temple Road",
								null, null, "Male/Boys", null, null, null, null, null, null,
								List.of(), List.of(), List.of(), "Colombo"),
						new UserPrincipal(owner)));
		verify(propertyRepository, never()).save(any(Property.class));
	}

	@Test
	void unverifiedOwnerCannotActivateProperty() {
		var property = property(PROPERTY_ID, OWNER_ID, PropertyStatus.HIDDEN);
		when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(property));
		when(ownerProfileRepository.findByUserId(new ObjectId(OWNER_ID)))
				.thenReturn(Optional.of(ownerProfile(OWNER_ID, OwnerVerificationStatus.PENDING)));

		assertThrows(AccessDeniedException.class,
				() -> propertyService.updateProperty(
						PROPERTY_ID, statusUpdate("Active"), new UserPrincipal(owner(OWNER_ID))));

		verify(propertyRepository, never()).save(any(Property.class));
	}

	@Test
	void incompleteFacilitiesOnlyDraftCannotBeActivated() {
		var draft = new Property();
		draft.setId(PROPERTY_ID);
		draft.setOwnerId(new ObjectId(OWNER_ID));
		draft.setPropertyName("Green View Lodge");
		draft.setAddress("45 Temple Road");
		draft.setGenderType(GenderPreference.MALE);
		draft.setStatus(PropertyStatus.HIDDEN);
		when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(draft));
		when(ownerProfileRepository.findByUserId(new ObjectId(OWNER_ID)))
				.thenReturn(Optional.of(ownerProfile(OWNER_ID, OwnerVerificationStatus.APPROVED)));

		assertThrows(IllegalArgumentException.class,
				() -> propertyService.activateProperty(PROPERTY_ID, new UserPrincipal(owner(OWNER_ID))));

		verify(propertyRepository, never()).save(any(Property.class));
	}

	@Test
	void canActivateRegisteredPropertyWithoutRemovedCityUniversityOrPropertyLevelPrices() {
		var draft = property(PROPERTY_ID, OWNER_ID, PropertyStatus.HIDDEN);
		draft.setCity(null);
		draft.setNearestUniversity(null);
		draft.setMonthlyRent(null);
		draft.setDepositAmount(null);
		draft.setLatitude(6.9744);
		draft.setLongitude(79.9161);
		when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(draft));
		when(ownerProfileRepository.findByUserId(new ObjectId(OWNER_ID)))
				.thenReturn(Optional.of(ownerProfile(OWNER_ID, OwnerVerificationStatus.APPROVED)));
		when(propertyRepository.save(draft)).thenReturn(draft);
		when(propertyImageRepository.findByPropertyIdOrderByDisplayOrderAsc(new ObjectId(PROPERTY_ID)))
				.thenReturn(List.of());

		var result = propertyService.activateProperty(PROPERTY_ID, new UserPrincipal(owner(OWNER_ID)));

		assertEquals(PropertyStatus.ACTIVE, draft.getStatus());
		assertEquals("Active", result.status());
	}

	@Test
	void ownerCanUpdateFacilitiesWithoutChangingRegisteredPropertyDetails() {
		var draft = new Property();
		draft.setId(PROPERTY_ID);
		draft.setOwnerId(new ObjectId(OWNER_ID));
		draft.setPropertyName("Green View Lodge");
		draft.setAddress("45 Temple Road");
		draft.setGenderType(GenderPreference.MALE);
		draft.setStatus(PropertyStatus.HIDDEN);
		when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(draft));
		when(facilityService.validateSelection(List.of("High-Speed Wi-Fi")))
				.thenReturn(List.of("High-Speed Wi-Fi"));
		when(propertyRepository.save(any(Property.class))).thenAnswer(invocation -> invocation.getArgument(0));

		var result = propertyService.updateProperty(
				PROPERTY_ID,
				amenitiesUpdate(List.of("High-Speed Wi-Fi")),
				new UserPrincipal(owner(OWNER_ID)));

		assertEquals(List.of("High-Speed Wi-Fi"), result.amenities());
		verify(propertyRepository).save(draft);
	}

	@Test
	void ownerCannotChangeRegisteredPropertyNameThroughUpdateApi() {
		var property = property(PROPERTY_ID, OWNER_ID, PropertyStatus.HIDDEN);
		when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(property));

		assertThrows(AccessDeniedException.class,
				() -> propertyService.updateProperty(
						PROPERTY_ID, nameUpdate("Changed Lodge"), new UserPrincipal(owner(OWNER_ID))));

		verify(propertyRepository, never()).save(any(Property.class));
	}

	@Test
	void ownerCannotUpdateAnotherOwnersProperty() {
		when(propertyRepository.findById(PROPERTY_ID))
				.thenReturn(Optional.of(property(PROPERTY_ID, OWNER_ID, PropertyStatus.HIDDEN)));

		assertThrows(PropertyNotFoundException.class,
				() -> propertyService.updateProperty(
						PROPERTY_ID, statusUpdate("Hidden"), new UserPrincipal(owner(OTHER_OWNER_ID))));

		verify(propertyRepository, never()).save(any(Property.class));
	}

	@Test
	void publicListingHidesPropertiesWhenOwnerIsNotApproved() {
		when(ownerProfileRepository.findByVerificationStatus(OwnerVerificationStatus.APPROVED))
				.thenReturn(List.of());

		assertTrue(propertyService.getProperties(Map.of(), null).isEmpty());
	}

	@Test
	void publicListingReturnsPropertiesWithoutBoundaryVerification() {
		var property = property(PROPERTY_ID, OWNER_ID, PropertyStatus.ACTIVE);
		var owner = owner(OWNER_ID);
		owner.setStatus(UserStatus.ACTIVE);
		owner.setEmailVerified(true);
		var ownerObjectId = new ObjectId(OWNER_ID);
		var profile = ownerProfile(OWNER_ID, OwnerVerificationStatus.APPROVED);
		var primaryImage = image("507f1f77bcf86cd799439014", property.getId(), ownerObjectId, "primary.jpg", true, 0);
		var secondImage = image("507f1f77bcf86cd799439015", property.getId(), ownerObjectId, "second.jpg", false, 1);
		when(ownerProfileRepository.findByVerificationStatus(OwnerVerificationStatus.APPROVED))
				.thenReturn(List.of(profile));
		when(propertyRepository.findByStatusAndOwnerIdInOrderByCreatedAtDesc(
				PropertyStatus.ACTIVE, List.of(ownerObjectId)))
				.thenReturn(List.of(property));
		when(ownerProfileRepository.findByUserIdIn(Set.of(ownerObjectId)))
				.thenReturn(List.of(profile));
		when(userRepository.findAllById(List.of(OWNER_ID))).thenReturn(List.of(owner));
		when(propertyImageRepository.findByPropertyIdIn(Set.of(new ObjectId(PROPERTY_ID))))
				.thenReturn(List.of(secondImage, primaryImage));
		when(storageService.publicUrl("properties/primary.jpg")).thenReturn("https://storage/primary.jpg");
		when(storageService.publicUrl("properties/second.jpg")).thenReturn("https://storage/second.jpg");

		var results = propertyService.getProperties(Map.of(), null);

		assertEquals(List.of(PROPERTY_ID), results.stream().map(PropertyResponse::id).toList());
		assertEquals(List.of("https://storage/primary.jpg", "https://storage/second.jpg"),
				results.get(0).images());
	}

	@Test
	void publicListingExcludesPendingAndRejectedPropertiesButKeepsLegacyActiveProperties() {
		var legacy = property(PROPERTY_ID, OWNER_ID, PropertyStatus.ACTIVE);
		var pending = property("507f1f77bcf86cd799439014", OWNER_ID, PropertyStatus.ACTIVE);
		pending.setModerationStatus(PropertyModerationStatus.PENDING);
		var rejected = property("507f1f77bcf86cd799439015", OWNER_ID, PropertyStatus.ACTIVE);
		rejected.setModerationStatus(PropertyModerationStatus.REJECTED);
		var owner = owner(OWNER_ID);
		owner.setStatus(UserStatus.ACTIVE);
		owner.setEmailVerified(true);
		var profile = ownerProfile(OWNER_ID, OwnerVerificationStatus.APPROVED);
		when(ownerProfileRepository.findByVerificationStatus(OwnerVerificationStatus.APPROVED))
				.thenReturn(List.of(profile));
		when(propertyRepository.findByStatusAndOwnerIdInOrderByCreatedAtDesc(
				PropertyStatus.ACTIVE, List.of(new ObjectId(OWNER_ID))))
				.thenReturn(List.of(legacy, pending, rejected));
		when(ownerProfileRepository.findByUserIdIn(Set.of(new ObjectId(OWNER_ID))))
				.thenReturn(List.of(profile));
		when(userRepository.findAllById(List.of(OWNER_ID))).thenReturn(List.of(owner));

		var results = propertyService.getProperties(Map.of(), null);

		assertEquals(List.of(PROPERTY_ID), results.stream().map(PropertyResponse::id).toList());
	}

	@Test
	void ownerCannotActivatePropertyBeforeAdminModerationApproval() {
		var property = property(PROPERTY_ID, OWNER_ID, PropertyStatus.HIDDEN);
		property.setModerationStatus(PropertyModerationStatus.PENDING);
		when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(property));

		assertThrows(PropertyModerationConflictException.class,
				() -> propertyService.activateProperty(PROPERTY_ID, new UserPrincipal(owner(OWNER_ID))));
		verify(propertyRepository, never()).save(any(Property.class));
	}

	@Test
	void publicResponseSummarizesOnlyPricedActiveRoomsWithAvailableBeds() {
		var response = publicResponseForRooms(List.of(
				roomResponse("room-5k", "ACTIVE", 1, new BigDecimal("5000")),
				roomResponse("room-10k", "ACTIVE", 2, new BigDecimal("10000")),
				roomResponse("full-room", "ACTIVE", 0, new BigDecimal("2000")),
				roomResponse("inactive-room", "INACTIVE", 1, new BigDecimal("1000")),
				roomResponse("unpriced-room", "ACTIVE", 1, null),
				roomResponse("zero-price-room", "ACTIVE", 1, BigDecimal.ZERO)));

		assertEquals(new BigDecimal("5000"), response.minAvailablePricePerBed());
		assertEquals(new BigDecimal("10000"), response.maxAvailablePricePerBed());
	}

	@Test
	void equalPricesProduceTheSameMinimumAndMaximumAndNoRoomsProduceNullPrices() {
		var equalPriceResponse = publicResponseForRooms(List.of(
				roomResponse("room-one", "ACTIVE", 1, new BigDecimal("5000")),
				roomResponse("room-two", "ACTIVE", 2, new BigDecimal("5000"))));

		assertEquals(new BigDecimal("5000"), equalPriceResponse.minAvailablePricePerBed());
		assertEquals(new BigDecimal("5000"), equalPriceResponse.maxAvailablePricePerBed());

		var noRoomsResponse = publicResponseForRooms(List.of());
		assertNull(noRoomsResponse.minAvailablePricePerBed());
		assertNull(noRoomsResponse.maxAvailablePricePerBed());
	}

	@Test
	void recalculatesPriceRangeFromCurrentRoomsOnEachPropertyResponse() {
		var propertyId = new ObjectId(PROPERTY_ID);
		var beforeRoomAdded = publicResponseForRooms(List.of(
				roomResponse("room-one", "ACTIVE", 1, new BigDecimal("5000"))));

		var afterRoomAdded = publicResponseForRooms(List.of(
				roomResponse("room-one", "ACTIVE", 1, new BigDecimal("5000")),
				roomResponse("room-two", "ACTIVE", 1, new BigDecimal("10000"))));

		assertEquals(new BigDecimal("5000"), beforeRoomAdded.minAvailablePricePerBed());
		assertEquals(new BigDecimal("5000"), beforeRoomAdded.maxAvailablePricePerBed());
		assertEquals(new BigDecimal("5000"), afterRoomAdded.minAvailablePricePerBed());
		assertEquals(new BigDecimal("10000"), afterRoomAdded.maxAvailablePricePerBed());
		verify(roomAvailabilityService, org.mockito.Mockito.times(2))
				.getByPropertyIds(Set.of(propertyId), true);
	}

	@Test
	void rejectsRoomsAndInlineImagesInsteadOfSilentlyDiscardingThem() {
		assertThrows(PropertyFeatureNotAvailableException.class,
				() -> propertyService.createProperty(
						request(List.of(), List.<Object>of(Map.of("roomNumber", "Room 1")), List.of()),
						new UserPrincipal(owner(OWNER_ID))));
		assertThrows(PropertyImageValidationException.class,
				() -> propertyService.createProperty(
						request(List.of(), List.of(), List.of("base64-image")),
						new UserPrincipal(owner(OWNER_ID))));

		verify(propertyRepository, never()).save(any(Property.class));
	}

	@Test
	void persistsValidatedFacilitiesOnAProperty() {
		var profile = ownerProfile(OWNER_ID, OwnerVerificationStatus.APPROVED);
		var owner = owner(OWNER_ID);
		when(ownerProfileRepository.findByUserId(new ObjectId(OWNER_ID))).thenReturn(Optional.of(profile));
		when(userRepository.findById(OWNER_ID)).thenReturn(Optional.of(owner));
		when(facilityService.validateSelection(List.of("High-Speed Wi-Fi")))
				.thenReturn(List.of("High-Speed Wi-Fi"));
		when(propertyRepository.save(any(Property.class))).thenAnswer(invocation -> {
			var property = invocation.getArgument(0, Property.class);
			property.setId(PROPERTY_ID);
			return property;
		});

		var result = propertyService.createProperty(
				request(List.of("High-Speed Wi-Fi"), List.of(), List.of()),
				new UserPrincipal(owner));

		assertEquals(List.of("High-Speed Wi-Fi"), result.amenities());
		verify(propertyFacilityService).replaceForProperty(
				any(ObjectId.class), org.mockito.ArgumentMatchers.eq(List.of("High-Speed Wi-Fi")));
	}

	@Test
	void rejectsASecondPropertyForTheSameOwner() {
		when(ownerProfileRepository.findByUserId(new ObjectId(OWNER_ID)))
				.thenReturn(Optional.of(ownerProfile(OWNER_ID, OwnerVerificationStatus.APPROVED)));
		when(propertyRepository.existsByOwnerIdAndStatusNot(
				new ObjectId(OWNER_ID), PropertyStatus.DELETED)).thenReturn(true);

		assertThrows(PropertyAlreadyExistsException.class,
				() -> propertyService.createProperty(request(List.of(), List.of(), List.of()),
						new UserPrincipal(owner(OWNER_ID))));
		verify(propertyRepository, never()).save(any(Property.class));
	}

	@Test
	void canCreateAReplacementAfterDeletingThePreviousProperty() {
		var existingProperty = property(PROPERTY_ID, OWNER_ID, PropertyStatus.HIDDEN);
		existingProperty.setAmenities(List.of("High-Speed Wi-Fi"));
		var profile = ownerProfile(OWNER_ID, OwnerVerificationStatus.APPROVED);
		profile.setPropertyId(new ObjectId(PROPERTY_ID));
		var owner = owner(OWNER_ID);
		when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(existingProperty));
		when(propertyRepository.findFirstByOwnerIdOrderByCreatedAtAsc(new ObjectId(OWNER_ID)))
				.thenReturn(Optional.of(existingProperty));
		when(ownerProfileRepository.findByUserId(new ObjectId(OWNER_ID))).thenReturn(Optional.of(profile));
		when(ownerProfileRepository.releasePropertyClaim(new ObjectId(OWNER_ID), new ObjectId(PROPERTY_ID)))
				.thenAnswer(invocation -> {
					profile.setPropertyId(null);
					return 1L;
				});
		when(propertyRepository.existsByOwnerIdAndStatusNot(
				new ObjectId(OWNER_ID), PropertyStatus.DELETED)).thenReturn(false);
		when(propertyRepository.save(any(Property.class))).thenAnswer(invocation -> {
			var saved = invocation.getArgument(0, Property.class);
			if (saved.getId() == null) saved.setId(PROPERTY_ID);
			return saved;
		});
		when(userRepository.findById(OWNER_ID)).thenReturn(Optional.of(owner));

		propertyService.deleteProperty(PROPERTY_ID, new UserPrincipal(owner));
		var result = propertyService.createProperty(
				request(List.of(), List.of(), List.of()), new UserPrincipal(owner));

		assertEquals(PropertyStatus.DELETED, existingProperty.getStatus());
		assertNotEquals(PROPERTY_ID, result.id());
		assertEquals("Green View Lodge", result.name());
		assertEquals("No. 45, Temple Road, Dalugama, Kelaniya", result.address());
		assertEquals(List.of("High-Speed Wi-Fi"), result.amenities());
		verify(ownerProfileRepository).releasePropertyClaim(new ObjectId(OWNER_ID), new ObjectId(PROPERTY_ID));
		verify(propertyRepository).existsByOwnerIdAndStatusNot(
				new ObjectId(OWNER_ID), PropertyStatus.DELETED);
	}

	@Test
	void clearsLegacyClaimWhenThePreviouslyDeletedPropertyIsReplaced() {
		var deletedProperty = property(PROPERTY_ID, OWNER_ID, PropertyStatus.DELETED);
		var profile = ownerProfile(OWNER_ID, OwnerVerificationStatus.APPROVED);
		profile.setPropertyId(new ObjectId(PROPERTY_ID));
		var owner = owner(OWNER_ID);
		when(ownerProfileRepository.findByUserId(new ObjectId(OWNER_ID))).thenReturn(Optional.of(profile));
		when(propertyRepository.existsByOwnerIdAndStatusNot(
				new ObjectId(OWNER_ID), PropertyStatus.DELETED)).thenReturn(false);
		when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(deletedProperty));
		when(ownerProfileRepository.releasePropertyClaim(new ObjectId(OWNER_ID), new ObjectId(PROPERTY_ID)))
				.thenAnswer(invocation -> {
					profile.setPropertyId(null);
					return 1L;
				});
		when(propertyRepository.save(any(Property.class))).thenAnswer(invocation -> invocation.getArgument(0));
		when(userRepository.findById(OWNER_ID)).thenReturn(Optional.of(owner));

		var result = propertyService.createProperty(
				request(List.of(), List.of(), List.of()), new UserPrincipal(owner));

		assertNotEquals(PROPERTY_ID, result.id());
		verify(ownerProfileRepository).releasePropertyClaim(new ObjectId(OWNER_ID), new ObjectId(PROPERTY_ID));
		verify(ownerProfileRepository).claimProperty(new ObjectId(OWNER_ID), new ObjectId(result.id()));
	}

	@Test
	void rejectsCreationWhenAnotherRequestAlreadyClaimedTheOwnerProfile() {
		when(ownerProfileRepository.findByUserId(new ObjectId(OWNER_ID)))
				.thenReturn(Optional.of(ownerProfile(OWNER_ID, OwnerVerificationStatus.APPROVED)));
		when(ownerProfileRepository.claimProperty(any(ObjectId.class), any(ObjectId.class))).thenReturn(0L);

		assertThrows(PropertyAlreadyExistsException.class,
				() -> propertyService.createProperty(request(List.of(), List.of(), List.of()),
						new UserPrincipal(owner(OWNER_ID))));
		verify(propertyRepository, never()).save(any(Property.class));
	}

	@Test
	void publicPropertySearchRequiresAllRequestedFacilities() {
		var propertyWithFacilities = property(PROPERTY_ID, OWNER_ID, PropertyStatus.ACTIVE);
		propertyWithFacilities.setAmenities(List.of("High-Speed Wi-Fi"));
		var owner = owner(OWNER_ID);
		owner.setStatus(UserStatus.ACTIVE);
		owner.setEmailVerified(true);
		var profile = ownerProfile(OWNER_ID, OwnerVerificationStatus.APPROVED);
		when(facilityService.validateSelection(List.of("High-Speed Wi-Fi")))
				.thenReturn(List.of("High-Speed Wi-Fi"));
		when(ownerProfileRepository.findByVerificationStatus(OwnerVerificationStatus.APPROVED))
				.thenReturn(List.of(profile));
		when(propertyRepository.findByStatusAndOwnerIdInOrderByCreatedAtDesc(
				PropertyStatus.ACTIVE, List.of(new ObjectId(OWNER_ID))))
				.thenReturn(List.of(propertyWithFacilities));
		when(ownerProfileRepository.findByUserIdIn(Set.of(new ObjectId(OWNER_ID))))
				.thenReturn(List.of(profile));
		when(userRepository.findAllById(List.of(OWNER_ID))).thenReturn(List.of(owner));
		when(propertyImageRepository.findByPropertyIdIn(Set.of(new ObjectId(PROPERTY_ID))))
				.thenReturn(List.of());

		var results = propertyService.getProperties(
				Map.of("amenities", "High-Speed Wi-Fi"), null);

		assertEquals(1, results.size());
		assertEquals(List.of("High-Speed Wi-Fi"), results.get(0).amenities());
	}

	@Test
	void comparisonMatchesNormalizedPropertyNameWithoutMatchingSimilarListings() {
		var firstOwner = activeOwner(OWNER_ID, "First Owner");
		var secondOwner = activeOwner(OTHER_OWNER_ID, "Second Owner");
		var firstProfile = ownerProfile(OWNER_ID, OwnerVerificationStatus.APPROVED);
		var secondProfile = ownerProfile(OTHER_OWNER_ID, OwnerVerificationStatus.APPROVED);
		var exactProperty = property(PROPERTY_ID, OWNER_ID, PropertyStatus.ACTIVE);
		exactProperty.setPropertyName("Reehan Boarding");
		var similarProperty = property("507f1f77bcf86cd799439014", OTHER_OWNER_ID, PropertyStatus.ACTIVE);
		similarProperty.setPropertyName("Reehan Boarding Annex");
		stubPublicComparisonCandidates(
				List.of(firstOwner, secondOwner),
				List.of(firstProfile, secondProfile),
				List.of(exactProperty, similarProperty));

		var matches = propertyService.findPublicPropertyCandidatesForComparison("  REEHAN'S   BOARDING ");

		assertEquals(1, matches.size());
		assertEquals("Reehan Boarding", matches.get(0).name());
	}

	@Test
	void comparisonResolvesOwnerNameOnlyThroughItsEligiblePropertyRelationship() {
		var owner = activeOwner(OWNER_ID, "Reehan Perera");
		var profile = ownerProfile(OWNER_ID, OwnerVerificationStatus.APPROVED);
		profile.setFullName("Reehan Perera");
		var property = property(PROPERTY_ID, OWNER_ID, PropertyStatus.ACTIVE);
		property.setPropertyName("Green View Lodge");
		stubPublicComparisonCandidates(List.of(owner), List.of(profile), List.of(property));

		var matches = propertyService.findPublicPropertyCandidatesForComparison("Reehan's boarding");

		assertEquals(1, matches.size());
		assertEquals(PROPERTY_ID, matches.get(0).id());
		assertEquals("Green View Lodge", matches.get(0).name());
	}

	@Test
	void comparisonReturnsAllExactMatchesForAmbiguityHandling() {
		var firstOwner = activeOwner(OWNER_ID, "First Owner");
		var secondOwner = activeOwner(OTHER_OWNER_ID, "Second Owner");
		var firstProfile = ownerProfile(OWNER_ID, OwnerVerificationStatus.APPROVED);
		var secondProfile = ownerProfile(OTHER_OWNER_ID, OwnerVerificationStatus.APPROVED);
		var firstProperty = property(PROPERTY_ID, OWNER_ID, PropertyStatus.ACTIVE);
		firstProperty.setPropertyName("Reehan Boarding");
		var secondProperty = property("507f1f77bcf86cd799439014", OTHER_OWNER_ID, PropertyStatus.ACTIVE);
		secondProperty.setPropertyName("Reehan Boarding");
		stubPublicComparisonCandidates(
				List.of(firstOwner, secondOwner),
				List.of(firstProfile, secondProfile),
				List.of(firstProperty, secondProperty));

		var matches = propertyService.findPublicPropertyCandidatesForComparison("Reehan's Boarding");

		assertEquals(2, matches.size());
	}

	private static PropertyCreateRequest request(
			List<String> amenities,
			List<Object> rooms,
			List<String> images) {
		return new PropertyCreateRequest(
				"Green View Lodge",
				"BOARDING_HOUSE",
				"Student accommodation with study areas.",
				"Client supplied address",
				"Client supplied city",
				"University of Kelaniya",
				"Male/Boys",
				new BigDecimal("25000"),
				new BigDecimal("10000"),
				1.2,
				"1.2 km",
				6.9744,
				79.9161,
				amenities,
				rooms,
				images,
				"Dalugama",
				"No. 45",
				"Temple Road");
	}

	private static PropertyUpdateRequest statusUpdate(String status) {
		return new PropertyUpdateRequest(
				null, null, null, null, null, null, null, null, null, null,
				null, null, null, status, null, null, null);
	}

	private static PropertyUpdateRequest amenitiesUpdate(List<String> amenities) {
		return new PropertyUpdateRequest(
				null, null, null, null, null, null, null, null, null, null,
				null, null, null, null, amenities, null, null);
	}

	private static PropertyUpdateRequest nameUpdate(String name) {
		return new PropertyUpdateRequest(
				name, null, null, null, null, null, null, null, null, null,
				null, null, null, null, null, null, null);
	}

	private static Property property(String id, String ownerId, PropertyStatus status) {
		var property = new Property();
		property.setId(id);
		property.setOwnerId(new ObjectId(ownerId));
		property.setPropertyName("Green View Lodge");
		property.setDescription("Student accommodation.");
		property.setAddress("45 Temple Road");
		property.setCity("Kelaniya");
		property.setNearestUniversity("University of Kelaniya");
		property.setGenderType(GenderPreference.MALE);
		property.setMonthlyRent(new BigDecimal("25000"));
		property.setDepositAmount(new BigDecimal("10000"));
		property.setDistanceKm(1.2);
		property.setStatus(status);
		return property;
	}

	private PropertyResponse publicResponseForRooms(List<RoomResponse> rooms) {
		var property = property(PROPERTY_ID, OWNER_ID, PropertyStatus.ACTIVE);
		var owner = owner(OWNER_ID);
		owner.setStatus(UserStatus.ACTIVE);
		owner.setEmailVerified(true);
		var ownerObjectId = new ObjectId(OWNER_ID);
		var propertyObjectId = new ObjectId(PROPERTY_ID);
		when(ownerProfileRepository.findByUserIdIn(Set.of(ownerObjectId)))
				.thenReturn(List.of(ownerProfile(OWNER_ID, OwnerVerificationStatus.APPROVED)));
		when(userRepository.findAllById(List.of(OWNER_ID))).thenReturn(List.of(owner));
		when(propertyImageRepository.findByPropertyIdIn(Set.of(propertyObjectId))).thenReturn(List.of());
		when(roomAvailabilityService.getByPropertyIds(Set.of(propertyObjectId), true))
				.thenReturn(Map.of(propertyObjectId, rooms));
		return propertyService.getPublicResponses(List.of(property)).get(0);
	}

	private static RoomResponse roomResponse(
			String id, String status, int availableBeds, BigDecimal pricePerBed) {
		return new RoomResponse(
				id, PROPERTY_ID, id, "2-Bed Shared", 2, 2 - availableBeds, availableBeds,
				pricePerBed, false, null, List.of(), null, null, status, null, null, List.of(), List.of());
	}

	private static OwnerProfile ownerProfile(String ownerId, OwnerVerificationStatus status) {
		var profile = new OwnerProfile();
		profile.setUserId(new ObjectId(ownerId));
		profile.setVerificationStatus(status);
		return profile;
	}

	private void stubPublicComparisonCandidates(
			List<User> owners,
			List<OwnerProfile> profiles,
			List<Property> properties) {
		when(ownerProfileRepository.findByVerificationStatus(OwnerVerificationStatus.APPROVED))
				.thenReturn(profiles);
		when(userRepository.findAllById(anyCollection())).thenReturn(owners);
		when(propertyRepository.findByStatusAndOwnerIdInOrderByCreatedAtDesc(any(), anyCollection()))
				.thenReturn(properties);
		when(ownerProfileRepository.findByUserIdIn(anyCollection())).thenReturn(profiles);
		when(propertyImageRepository.findByPropertyIdIn(anyCollection())).thenReturn(List.of());
	}

	private static PropertyImage image(
			String id,
			String propertyId,
			ObjectId ownerId,
			String objectPath,
			boolean primary,
			int displayOrder) {
		var image = new PropertyImage();
		image.setId(id);
		image.setPropertyId(new ObjectId(propertyId));
		image.setOwnerId(ownerId);
		image.setObjectPath("properties/" + objectPath);
		image.setOriginalFileName(objectPath);
		image.setContentType("image/jpeg");
		image.setPrimary(primary);
		image.setDisplayOrder(displayOrder);
		return image;
	}

	private static User owner(String id) {
		var user = new User();
		user.setId(id);
		user.setRole(UserRole.OWNER);
		user.setFullName("Property Owner");
		user.setPhone("+94771234567");
		return user;
	}

	private static User activeOwner(String id, String name) {
		var user = owner(id);
		user.setFullName(name);
		user.setStatus(UserStatus.ACTIVE);
		user.setEmailVerified(true);
		return user;
	}
}
