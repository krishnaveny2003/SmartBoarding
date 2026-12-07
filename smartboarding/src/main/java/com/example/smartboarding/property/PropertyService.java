package com.example.smartboarding.property;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

import org.bson.types.ObjectId;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.example.smartboarding.facility.FacilityService;
import com.example.smartboarding.facility.PropertyFacilityService;
import com.example.smartboarding.owner.OwnerProfile;
import com.example.smartboarding.owner.OwnerProfileRepository;
import com.example.smartboarding.owner.OwnerVerificationStatus;
import com.example.smartboarding.property.dto.PropertyCreateRequest;
import com.example.smartboarding.property.dto.PropertyResponse;
import com.example.smartboarding.property.dto.PropertyUpdateRequest;
import com.example.smartboarding.room.RoomAvailabilityService;
import com.example.smartboarding.room.RoomStatus;
import com.example.smartboarding.room.dto.RoomResponse;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.storage.SupabaseStorageService;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;

@Service
public class PropertyService {
	private static final String UNSUPPORTED_FEATURES_MESSAGE =
			"Manage property rooms through the room management endpoints.";

	private final PropertyRepository propertyRepository;
	private final PropertyImageRepository propertyImageRepository;
	private final OwnerProfileRepository ownerProfileRepository;
	private final UserRepository userRepository;
	private final SupabaseStorageService storageService;
	private final RoomAvailabilityService roomAvailabilityService;
	private final FacilityService facilityService;
	private final PropertyFacilityService propertyFacilityService;

	public PropertyService(
			PropertyRepository propertyRepository,
			PropertyImageRepository propertyImageRepository,
			OwnerProfileRepository ownerProfileRepository,
			UserRepository userRepository,
			SupabaseStorageService storageService,
			RoomAvailabilityService roomAvailabilityService,
			FacilityService facilityService,
			PropertyFacilityService propertyFacilityService) {
		this.propertyRepository = propertyRepository;
		this.propertyImageRepository = propertyImageRepository;
		this.ownerProfileRepository = ownerProfileRepository;
		this.userRepository = userRepository;
		this.storageService = storageService;
		this.roomAvailabilityService = roomAvailabilityService;
		this.facilityService = facilityService;
		this.propertyFacilityService = propertyFacilityService;
	}

	private static void rejectUnsupportedPropertyData(boolean hasUnsupportedFeatures, boolean hasInlineImages) {
		if (hasUnsupportedFeatures) {
			throw new PropertyFeatureNotAvailableException(UNSUPPORTED_FEATURES_MESSAGE);
		}
		if (hasInlineImages) {
			throw new PropertyImageValidationException(
					"Upload images through the property image upload endpoint.");
		}
	}

	public List<PropertyResponse> getProperties(Map<String, String> filters, UserPrincipal principal) {
		var queryFilters = filters == null ? Map.<String, String>of() : filters;
		rejectUnsupportedPropertyFilters(queryFilters);
		var requestedAmenities = facilityService.validateSelection(extractAmenityFilters(queryFilters));

		List<Property> properties;
		var administrator = principal != null && principal.getRole() == UserRole.ADMIN;
		var ownerListing = principal != null && principal.getRole() == UserRole.OWNER
				&& queryFilters.containsKey("ownerId");
		var publicListing = !administrator && !ownerListing;
		if (administrator) {
			properties = propertyRepository.findByStatusNotOrderByCreatedAtDesc(PropertyStatus.DELETED);
		} else if (ownerListing) {
			properties = propertyRepository.findByOwnerIdAndStatusNotOrderByCreatedAtDesc(
					principalUserId(principal), PropertyStatus.DELETED);
		} else {
			var publicOwnerIds = findEligiblePublicOwnerIds();
			properties = publicOwnerIds.isEmpty()
					? List.of()
					: propertyRepository.findByStatusAndOwnerIdInOrderByCreatedAtDesc(
							PropertyStatus.ACTIVE, publicOwnerIds);
		}

		properties = applyFilters(properties, queryFilters, requestedAmenities);
		return toResponses(properties, administrator, publicListing);
	}

	public List<PropertyResponse> getOwnerProperties(UserPrincipal principal) {
		var ownerId = requireOwner(principal);
		var properties = propertyRepository.findByOwnerIdAndStatusNotOrderByCreatedAtDesc(
				ownerId, PropertyStatus.DELETED);
		return toResponses(properties, false, false);
	}

	public List<PropertyResponse> getPublicResponses(List<Property> properties) {
		return toResponses(properties, false, true);
	}

	public List<PropertyResponse> findPublicPropertyCandidatesForComparison(String requestedName) {
		var normalizedName = normalizeComparisonName(requestedName);
		if (normalizedName.isBlank()) {
			return List.of();
		}
		var eligibleOwnerIds = findEligiblePublicOwnerIds();
		if (eligibleOwnerIds.isEmpty()) {
			return List.of();
		}
		var eligibleOwnerIdSet = Set.copyOf(eligibleOwnerIds);
		var seenPropertyIds = new HashSet<String>();
		var publicProperties = propertyRepository
				.findByStatusAndOwnerIdInOrderByCreatedAtDesc(PropertyStatus.ACTIVE, eligibleOwnerIds).stream()
				.filter(property -> property.getEffectiveModerationStatus() == PropertyModerationStatus.APPROVED)
				.filter(property -> property.getId() != null && seenPropertyIds.add(property.getId()))
				.toList();
		var propertyNameMatches = publicProperties.stream()
				.filter(property -> normalizedName.equals(normalizeComparisonName(property.getPropertyName())))
				.toList();
		if (!propertyNameMatches.isEmpty()) {
			return getPublicResponses(propertyNameMatches);
		}

		var matchingOwnerIds = new HashSet<ObjectId>();
		ownerProfileRepository.findByUserIdIn(eligibleOwnerIdSet).stream()
				.filter(profile -> ownerNameMatches(profile.getFullName(), normalizedName))
				.map(OwnerProfile::getUserId)
				.filter(Objects::nonNull)
				.forEach(matchingOwnerIds::add);
		userRepository.findAllById(eligibleOwnerIds.stream().map(ObjectId::toHexString).toList()).stream()
				.filter(owner -> ownerNameMatches(owner.getFullName(), normalizedName))
				.filter(owner -> ObjectId.isValid(owner.getId()))
				.map(owner -> new ObjectId(owner.getId()))
				.forEach(matchingOwnerIds::add);

		var ownerPropertyMatches = publicProperties.stream()
				.filter(property -> matchingOwnerIds.contains(property.getOwnerId()))
				.toList();
		return getPublicResponses(ownerPropertyMatches);
	}

	public List<PropertyResponse> getAdminResponses(List<Property> properties) {
		return toResponses(properties, true, false);
	}

	public PropertyResponse getProperty(String propertyId, UserPrincipal principal) {
		var property = findProperty(propertyId);
		var isOwner = principal != null && principal.getRole() == UserRole.OWNER
				&& property.getOwnerId().equals(principalUserId(principal));
		var isAdministrator = principal != null && principal.getRole() == UserRole.ADMIN;
		var ownerProfile = ownerProfileRepository.findByUserId(property.getOwnerId()).orElse(null);
		var owner = userRepository.findById(property.getOwnerId().toHexString()).orElse(null);
		if (property.getStatus() == PropertyStatus.DELETED
				|| (!isOwner && !isAdministrator && !isPubliclyAvailable(property, ownerProfile, owner))) {
			throw new PropertyNotFoundException();
		}
		var images = propertyImageRepository.findByPropertyIdOrderByDisplayOrderAsc(
				new ObjectId(property.getId()));
		var rooms = roomAvailabilityService.getForProperty(
				new ObjectId(property.getId()), !isOwner && !isAdministrator);
		return toResponse(property, ownerProfile, isAdministrator, owner, images, rooms);
	}

	public PropertyResponse createProperty(PropertyCreateRequest request, UserPrincipal principal) {
		var ownerId = requireOwner(principal);
		rejectUnsupportedPropertyData(request.hasUnsupportedFeatures(), request.hasInlineImages());
		var ownerProfile = requireOwnerProfile(ownerId);
		var originalProperty = propertyRepository.findFirstByOwnerIdOrderByCreatedAtAsc(ownerId).orElse(null);
		var propertyType = originalProperty == null
				? normalizePropertyType(firstNonBlank(
						ownerProfile.getRegistrationPropertyType(), request.propertyType()))
				: normalizePropertyType(originalProperty.getPropertyType());
		var amenities = originalProperty == null
				? facilityService.validateSelection(request.amenities())
				: originalProperty.getAmenities();
		if (propertyRepository.existsByOwnerIdAndStatusNot(ownerId, PropertyStatus.DELETED)) {
			throw new PropertyAlreadyExistsException();
		}
		releaseDeletedPropertyClaim(ownerId, ownerProfile);
		var propertyName = originalProperty == null
				? firstNonBlank(ownerProfile.getRegistrationPropertyName(), request.name())
				: originalProperty.getPropertyName();
		var area = originalProperty == null
				? firstNonBlank(request.area(), ownerProfile.getRegistrationPropertyArea())
				: firstNonBlank(originalProperty.getArea(),
						firstNonBlank(request.area(), ownerProfile.getRegistrationPropertyArea()));
		if (!PropertyArea.isValid(area)) {
			throw new IllegalArgumentException("Select a valid property area.");
		}
		var buildingNumber = originalProperty == null
				? firstNonBlank(ownerProfile.getRegistrationPropertyBuildingNumber(), request.buildingNumber())
				: firstNonBlank(originalProperty.getBuildingNumber(),
						firstNonBlank(ownerProfile.getRegistrationPropertyBuildingNumber(), request.buildingNumber()));
		var streetName = originalProperty == null
				? firstNonBlank(ownerProfile.getRegistrationPropertyStreetName(), request.streetName())
				: firstNonBlank(originalProperty.getStreetName(),
						firstNonBlank(ownerProfile.getRegistrationPropertyStreetName(), request.streetName()));
		var legacyAddress = originalProperty == null
				? ownerProfile.getRegistrationPropertyAddress() : originalProperty.getAddress();
		var address = buildingNumber != null && !buildingNumber.isBlank()
				&& streetName != null && !streetName.isBlank()
						? PropertyArea.formatAddress(buildingNumber, streetName, area)
						: cleanRequired(legacyAddress);
		var city = PropertyArea.cityFor(area);
		var genderCategory = firstNonBlank(
				ownerProfile.getRegistrationPropertyGender(), request.genderCategory());
		if (originalProperty != null) {
			genderCategory = originalProperty.getGenderType() == null
					? null : originalProperty.getGenderType().toFrontend();
		}
		var latitude = originalProperty != null
				&& originalProperty.getLatitude() != null
						? originalProperty.getLatitude()
				: ownerProfile.getRegistrationPropertyLatitude() == null
						? request.latitude() : ownerProfile.getRegistrationPropertyLatitude();
		var longitude = originalProperty != null
				&& originalProperty.getLongitude() != null
						? originalProperty.getLongitude()
				: ownerProfile.getRegistrationPropertyLongitude() == null
						? request.longitude() : ownerProfile.getRegistrationPropertyLongitude();
		if (latitude == null || longitude == null) {
			throw new IllegalArgumentException("Select the exact property location on the map.");
		}
		var campusDistanceKm = UniversityDistanceCalculator.distanceKm(latitude, longitude);
		var presetReferenceName = PropertyArea.referenceNameFor(area);
		var distanceDisplay = UniversityDistanceCalculator.formatNote(presetReferenceName, campusDistanceKm);
		var propertyId = new ObjectId();
		var now = Instant.now();
		var property = new Property();
		property.setId(propertyId.toHexString());
		property.setOwnerId(ownerId);
		property.setPropertyName(cleanRequired(propertyName));
		property.setPropertyType(propertyType);
		property.setDescription(originalProperty == null
				? cleanOptional(request.description()) : originalProperty.getDescription());
		property.setAddress(address);
		property.setBuildingNumber(cleanOptional(buildingNumber));
		property.setStreetName(cleanOptional(streetName));
		property.setArea(area);
		property.setCity(city);
		property.setPresetReferenceName(presetReferenceName);
		property.setNearestUniversity(originalProperty == null
				? cleanOptional(request.nearestUniversity()) : originalProperty.getNearestUniversity());
		property.setGenderType(GenderPreference.fromFrontend(genderCategory));
		property.setMonthlyRent(originalProperty == null ? request.monthlyPrice() : originalProperty.getMonthlyRent());
		property.setDepositAmount(
				originalProperty == null ? request.depositAmount() : originalProperty.getDepositAmount());
		property.setDistanceKm(campusDistanceKm);
		property.setDistanceDisplay(distanceDisplay);
		property.setDistanceCalculationType(UniversityDistanceCalculator.CALCULATION_TYPE);
		property.setLatitude(latitude);
		property.setLongitude(longitude);
		property.setAmenities(amenities);
		property.setStatus(PropertyStatus.HIDDEN);
		property.setModerationStatus(PropertyModerationStatus.PENDING);
		property.setCreatedAt(now);
		property.setUpdatedAt(now);
		if (ownerProfileRepository.claimProperty(ownerId, propertyId) == 0) {
			throw new PropertyAlreadyExistsException();
		}
		try {
			var savedProperty = propertyRepository.save(property);
			if (originalProperty == null) {
				propertyFacilityService.replaceForProperty(propertyId, amenities);
			} else {
				propertyFacilityService.backfillForProperty(propertyId, amenities);
			}
			return toResponse(savedProperty, ownerProfile, false);
		} catch (RuntimeException exception) {
			propertyFacilityService.deleteForProperty(propertyId);
			propertyRepository.deleteById(propertyId.toHexString());
			ownerProfileRepository.releasePropertyClaim(ownerId, propertyId);
			throw exception;
		}
	}

	public PropertyResponse updateProperty(
			String propertyId,
			PropertyUpdateRequest request,
			UserPrincipal principal) {
		var property = findOwnedProperty(propertyId, principal);
		if (request.hasPropertyDetails()) {
			throw new AccessDeniedException("Property details are read-only after owner registration.");
		}
		if (!request.hasEditableFields() && !request.hasUnsupportedFeatures() && !request.hasInlineImages()) {
			throw new IllegalArgumentException("Provide at least one property field to update.");
		}
		rejectUnsupportedPropertyData(request.hasUnsupportedFeatures(), request.hasInlineImages());

		if (request.amenities() != null) {
			property.setAmenities(facilityService.validateSelection(request.amenities()));
		}
		if (request.status() != null) {
			if ("ACTIVE".equalsIgnoreCase(request.status())
					&& property.getEffectiveModerationStatus() != PropertyModerationStatus.APPROVED) {
				throw new PropertyModerationConflictException(
						"An administrator must approve this property before it can be activated.");
			}
			property.setStatus(statusFromFrontend(request.status(), requireOwnerProfile(property.getOwnerId())));
		}
		if (property.getStatus() == PropertyStatus.ACTIVE) {
			validateProperty(property);
		}
		property.setUpdatedAt(Instant.now());
		var savedProperty = propertyRepository.save(property);
		if (request.amenities() != null) {
			propertyFacilityService.replaceForProperty(new ObjectId(propertyId), request.amenities());
		}
		var ownerProfile = ownerProfileRepository.findByUserId(property.getOwnerId()).orElse(null);
		return toResponse(savedProperty, ownerProfile, false);
	}

	public PropertyResponse activateProperty(String propertyId, UserPrincipal principal) {
		return updateStatus(propertyId, PropertyStatus.ACTIVE, principal);
	}

	public PropertyResponse deactivateProperty(String propertyId, UserPrincipal principal) {
		return updateStatus(propertyId, PropertyStatus.HIDDEN, principal);
	}

	public void deleteProperty(String propertyId, UserPrincipal principal) {
		var property = findOwnedProperty(propertyId, principal);
		property.setStatus(PropertyStatus.DELETED);
		property.setUpdatedAt(Instant.now());
		ownerProfileRepository.releasePropertyClaim(property.getOwnerId(), new ObjectId(property.getId()));
		propertyRepository.save(property);
	}

	private PropertyResponse updateStatus(
			String propertyId,
			PropertyStatus status,
			UserPrincipal principal) {
		var property = findOwnedProperty(propertyId, principal);
		if (status == PropertyStatus.ACTIVE
				&& property.getEffectiveModerationStatus() != PropertyModerationStatus.APPROVED) {
			throw new PropertyModerationConflictException(
					"An administrator must approve this property before it can be activated.");
		}
		property.setStatus(statusFromFrontend(status.name(), requireOwnerProfile(property.getOwnerId())));
		if (status == PropertyStatus.ACTIVE) {
			validateProperty(property);
		}
		property.setUpdatedAt(Instant.now());
		var savedProperty = propertyRepository.save(property);
		var ownerProfile = ownerProfileRepository.findByUserId(property.getOwnerId()).orElse(null);
		return toResponse(savedProperty, ownerProfile, false);
	}

	private List<PropertyResponse> toResponses(
			List<Property> properties,
			boolean includeOwnerPhone,
			boolean requireApprovedOwner) {
		if (properties.isEmpty()) {
			return List.of();
		}
		var ownerIds = properties.stream()
				.map(Property::getOwnerId)
				.filter(Objects::nonNull)
				.collect(java.util.stream.Collectors.toSet());
		var ownerProfiles = new HashMap<ObjectId, OwnerProfile>();
		ownerProfileRepository.findByUserIdIn(ownerIds)
				.forEach(profile -> ownerProfiles.put(profile.getUserId(), profile));
		var owners = new HashMap<ObjectId, User>();
		userRepository.findAllById(ownerIds.stream().map(ObjectId::toHexString).toList())
				.forEach(owner -> {
					if (ObjectId.isValid(owner.getId())) {
						owners.put(new ObjectId(owner.getId()), owner);
					}
				});
		var propertyIds = properties.stream()
				.map(Property::getId)
				.filter(ObjectId::isValid)
				.map(ObjectId::new)
				.collect(java.util.stream.Collectors.toSet());
		var imagesByPropertyId = new HashMap<ObjectId, List<PropertyImage>>();
		propertyImageRepository.findByPropertyIdIn(propertyIds)
				.forEach(image -> imagesByPropertyId
						.computeIfAbsent(image.getPropertyId(), ignored -> new ArrayList<>())
						.add(image));
		var roomsByPropertyId = roomAvailabilityService.getByPropertyIds(propertyIds, requireApprovedOwner);

		var responses = new ArrayList<PropertyResponse>();
		for (var property : properties) {
			var ownerProfile = ownerProfiles.get(property.getOwnerId());
			var owner = owners.get(property.getOwnerId());
			if (requireApprovedOwner
					&& (property.getEffectiveModerationStatus() != PropertyModerationStatus.APPROVED
							|| !isEligiblePublicOwner(ownerProfile, owner))) {
				continue;
			}
			responses.add(toResponse(
					property, ownerProfile, includeOwnerPhone, owner,
					ObjectId.isValid(property.getId())
							? imagesByPropertyId.getOrDefault(new ObjectId(property.getId()), List.of())
							: List.of(),
					ObjectId.isValid(property.getId())
							? roomsByPropertyId.getOrDefault(new ObjectId(property.getId()), List.of())
							: List.of()));
		}
		return List.copyOf(responses);
	}

	private PropertyResponse toResponse(
			Property property,
			OwnerProfile ownerProfile,
			boolean includeOwnerPhone) {
		User owner = property.getOwnerId() == null
				? null
				: userRepository.findById(property.getOwnerId().toHexString()).orElse(null);
		var images = property.getId() == null
				? List.<PropertyImage>of()
				: propertyImageRepository.findByPropertyIdOrderByDisplayOrderAsc(
						new ObjectId(property.getId()));
		return toResponse(property, ownerProfile, includeOwnerPhone, owner, images);
	}

	private PropertyResponse toResponse(
			Property property,
			OwnerProfile ownerProfile,
			boolean includeOwnerPhone,
			User owner,
			List<PropertyImage> images) {
		var rooms = property.getId() == null || !ObjectId.isValid(property.getId())
				? List.<RoomResponse>of()
				: roomAvailabilityService.getForProperty(new ObjectId(property.getId()), false);
		return toResponse(property, ownerProfile, includeOwnerPhone, owner, images, rooms);
	}

	private PropertyResponse toResponse(
			Property property,
			OwnerProfile ownerProfile,
			boolean includeOwnerPhone,
			User owner,
			List<PropertyImage> images,
			List<RoomResponse> rooms) {
		var availablePrices = rooms.stream()
				.filter(room -> RoomStatus.ACTIVE.name().equals(room.status()))
				.filter(room -> room.availableBeds() > 0)
				.map(RoomResponse::pricePerBed)
				.filter(Objects::nonNull)
				.filter(price -> price.signum() > 0)
				.toList();
		var minAvailablePricePerBed = availablePrices.stream().min(BigDecimal::compareTo).orElse(null);
		var maxAvailablePricePerBed = availablePrices.stream().max(BigDecimal::compareTo).orElse(null);
		return new PropertyResponse(
				property.getId(),
				property.getOwnerId() == null ? null : property.getOwnerId().toHexString(),
				owner == null ? null : owner.getFullName(),
				includeOwnerPhone && owner != null ? owner.getPhone() : null,
				property.getPropertyName(),
				property.getPropertyType(),
				property.getDescription(),
				property.getAddress(),
				property.getCity(),
				property.getNearestUniversity(),
				property.getGenderType() == null ? null : property.getGenderType().toFrontend(),
				property.getMonthlyRent(),
				property.getDepositAmount(),
				property.getDistanceKm(),
				null,
				property.getDistanceDisplay(),
				property.getLatitude(),
				property.getLongitude(),
				statusForFrontend(property.getStatus()),
				ownerProfile == null || ownerProfile.getVerificationStatus() == null
						? "PENDING" : ownerProfile.getVerificationStatus().name(),
				property.getAmenities() == null ? List.of() : List.copyOf(property.getAmenities()),
				rooms,
				images.stream()
						.sorted(Comparator.comparing(PropertyImage::isPrimary).reversed()
								.thenComparingInt(PropertyImage::getDisplayOrder))
						.map(image -> storageService.publicUrl(image.getObjectPath()))
						.toList(),
				property.getCreatedAt(),
				property.getUpdatedAt(),
				property.getRating(),
				property.getReviewCount(),
				minAvailablePricePerBed,
				maxAvailablePricePerBed,
				property.getEffectiveModerationStatus().name(),
				property.getModerationReason(),
				property.getModerationReviewedBy() == null
						? null : property.getModerationReviewedBy().toHexString(),
				property.getModerationReviewedAt(),
				includeOwnerPhone && owner != null ? owner.getEmail() : null,
				property.getArea(),
				property.getBuildingNumber(),
				property.getStreetName(),
				property.getPresetReferenceName(),
				property.getDistanceCalculationType());
	}

	private List<Property> applyFilters(
			List<Property> properties,
			Map<String, String> filters,
			List<String> requestedAmenities) {
		var keyword = normalizedFilter(filters.get("keyword"));
		var university = normalizedFilter(filters.get("university"));
		var city = normalizedFilter(filters.get("city"));
		var gender = normalizedFilter(filters.get("gender"));
		var minimumPrice = decimalFilter(filters.get("minPrice"));
		var maximumPrice = decimalFilter(filters.get("maxPrice"));
		var maximumDistance = doubleFilter(filters.get("maxDistance"));
		var minimumRating = ratingFilter(filters.get("minRating"));

		Predicate<Property> matches = property ->
				containsAny(keyword, property.getPropertyName(), property.getCity(),
						property.getAddress(), property.getNearestUniversity())
				&& (university.isEmpty() || university.equals("all")
						|| contains(property.getNearestUniversity(), university))
				&& (city.isEmpty() || contains(property.getCity(), city))
				&& matchesGender(property, gender)
				&& matchesAmenities(property, requestedAmenities)
				&& (minimumPrice == null || property.getMonthlyRent().compareTo(minimumPrice) >= 0)
				&& (maximumPrice == null || property.getMonthlyRent().compareTo(maximumPrice) <= 0)
				&& (maximumDistance == null || property.getDistanceKm() != null
						&& property.getDistanceKm() <= maximumDistance)
				&& (minimumRating == null || property.getRating() != null
						&& property.getRating() >= minimumRating);

		var result = new ArrayList<>(properties.stream().filter(matches).toList());
		var sortBy = normalizedFilter(filters.get("sortBy"));
		switch (sortBy) {
			case "price-desc" -> result.sort(Comparator.comparing(
					Property::getMonthlyRent, Comparator.nullsLast(Comparator.reverseOrder())));
			case "distance-asc" -> result.sort(Comparator.comparing(
					Property::getDistanceKm, Comparator.nullsLast(Comparator.naturalOrder())));
			case "rating-desc" -> result.sort(Comparator.comparing(
					Property::getRating, Comparator.nullsLast(Comparator.reverseOrder())));
			case "newest" -> result.sort(Comparator.comparing(
					Property::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())));
			case "", "price-asc" -> result.sort(Comparator.comparing(
					Property::getMonthlyRent, Comparator.nullsLast(Comparator.naturalOrder())));
			default -> throw new IllegalArgumentException("Choose a supported property sort order.");
		}
		return result;
	}

	private static boolean matchesGender(Property property, String gender) {
		if (gender.isEmpty() || gender.equals("all")) {
			return true;
		}
		try {
			return property.getGenderType() == GenderPreference.fromFrontend(gender);
		} catch (IllegalArgumentException exception) {
			throw new IllegalArgumentException("Choose a supported accommodation category.");
		}
	}

	private static boolean containsAny(String term, String... values) {
		if (term.isEmpty()) {
			return true;
		}
		for (var value : values) {
			if (contains(value, term)) {
				return true;
			}
		}
		return false;
	}

	private static boolean contains(String value, String term) {
		return value != null && value.toLowerCase(Locale.ROOT).contains(term);
	}

	private static String normalizedFilter(String value) {
		return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
	}

	private static BigDecimal decimalFilter(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			return new BigDecimal(value);
		} catch (NumberFormatException exception) {
			throw new IllegalArgumentException("Enter a valid price filter.");
		}
	}

	private static Double doubleFilter(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		try {
			var parsed = Double.valueOf(value);
			if (!Double.isFinite(parsed) || parsed < 0) {
				throw new NumberFormatException();
			}
			return parsed;
		} catch (NumberFormatException exception) {
			throw new IllegalArgumentException("Enter a valid distance filter.");
		}
	}

	private static Double ratingFilter(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		var rating = doubleFilter(value);
		if (rating == null || rating < 1 || rating > 5) {
			throw new IllegalArgumentException("Minimum rating must be between 1 and 5.");
		}
		return rating;
	}

	private static List<String> extractAmenityFilters(Map<String, String> filters) {
		var amenities = new ArrayList<String>();
		for (var entry : filters.entrySet()) {
			if ((entry.getKey().equals("amenities") || entry.getKey().startsWith("amenities["))
					&& entry.getValue() != null && !entry.getValue().isBlank()) {
				java.util.Arrays.stream(entry.getValue().split(","))
						.map(String::trim)
						.filter(value -> !value.isEmpty())
						.forEach(amenities::add);
			}
		}
		return List.copyOf(amenities);
	}

	private static boolean matchesAmenities(Property property, List<String> requestedAmenities) {
		return requestedAmenities.isEmpty()
				|| property.getAmenities() != null && property.getAmenities().containsAll(requestedAmenities);
	}

	private static void rejectUnsupportedPropertyFilters(Map<String, String> filters) {
		ratingFilter(filters.get("minRating"));
	}

	private static PropertyStatus statusFromFrontend(String value, OwnerProfile ownerProfile) {
		var normalized = value.trim().toUpperCase(Locale.ROOT);
		return switch (normalized) {
			case "ACTIVE" -> {
				if (ownerProfile.getVerificationStatus() != OwnerVerificationStatus.APPROVED) {
					throw new AccessDeniedException("Only verified owners can publish properties.");
				}
				yield PropertyStatus.ACTIVE;
			}
			case "HIDDEN", "INACTIVE" -> PropertyStatus.HIDDEN;
			default -> throw new IllegalArgumentException("Owners may only activate or hide their property.");
		};
	}

	private static String statusForFrontend(PropertyStatus status) {
		return switch (status) {
			case ACTIVE -> "Active";
			case HIDDEN -> "Hidden";
			case SUSPENDED -> "Suspended";
			case DELETED -> "Deleted";
		};
	}

	Property findOwnedProperty(String propertyId, UserPrincipal principal) {
		var ownerId = requireOwner(principal);
		var property = findProperty(propertyId);
		if (!ownerId.equals(property.getOwnerId()) || property.getStatus() == PropertyStatus.DELETED) {
			throw new PropertyNotFoundException();
		}
		return property;
	}

	public Property getOwnedProperty(String propertyId, UserPrincipal principal) {
		return findOwnedProperty(propertyId, principal);
	}

	private Property findProperty(String propertyId) {
		if (propertyId == null || !ObjectId.isValid(propertyId)) {
			throw new PropertyNotFoundException();
		}
		return propertyRepository.findById(propertyId).orElseThrow(PropertyNotFoundException::new);
	}

	private boolean isPubliclyAvailable(
			Property property,
			OwnerProfile ownerProfile,
			User owner) {
		return property.getStatus() == PropertyStatus.ACTIVE
				&& property.getEffectiveModerationStatus() == PropertyModerationStatus.APPROVED
				&& isEligiblePublicOwner(ownerProfile, owner);
	}

	public List<ObjectId> findEligiblePublicOwnerIds() {
		var approvedOwnerIds = ownerProfileRepository.findByVerificationStatus(OwnerVerificationStatus.APPROVED)
				.stream()
				.map(OwnerProfile::getUserId)
				.filter(Objects::nonNull)
				.distinct()
				.toList();
		if (approvedOwnerIds.isEmpty()) {
			return List.of();
		}
		var approvedUserIds = approvedOwnerIds.stream().map(ObjectId::toHexString).toList();
		return userRepository.findAllById(approvedUserIds).stream()
				.filter(owner -> owner.getStatus() == UserStatus.ACTIVE && owner.isEmailVerified())
				.map(owner -> ObjectId.isValid(owner.getId()) ? new ObjectId(owner.getId()) : null)
				.filter(Objects::nonNull)
				.distinct()
				.toList();
	}

	private static boolean isEligiblePublicOwner(OwnerProfile ownerProfile, User owner) {
		return ownerProfile != null
				&& ownerProfile.getVerificationStatus() == OwnerVerificationStatus.APPROVED
				&& owner != null
				&& owner.getStatus() == UserStatus.ACTIVE
				&& owner.isEmailVerified();
	}

	private OwnerProfile requireOwnerProfile(ObjectId ownerId) {
		return ownerProfileRepository.findByUserId(ownerId).orElseThrow(PropertyNotFoundException::new);
	}

	private void releaseDeletedPropertyClaim(ObjectId ownerId, OwnerProfile ownerProfile) {
		var claimedPropertyId = ownerProfile.getPropertyId();
		if (claimedPropertyId == null) {
			return;
		}
		var claimedProperty = propertyRepository.findById(claimedPropertyId.toHexString()).orElse(null);
		if (claimedProperty == null || claimedProperty.getStatus() == PropertyStatus.DELETED) {
			ownerProfileRepository.releasePropertyClaim(ownerId, claimedPropertyId);
		}
	}

	private static ObjectId requireOwner(UserPrincipal principal) {
		if (principal == null || principal.getRole() != UserRole.OWNER) {
			throw new AccessDeniedException("Only owners can manage properties.");
		}
		return principalUserId(principal);
	}

	private static ObjectId principalUserId(UserPrincipal principal) {
		var userId = principal.getUser().getId();
		if (!ObjectId.isValid(userId)) {
			throw new AccessDeniedException("The authenticated owner account is invalid.");
		}
		return new ObjectId(userId);
	}

	private static String cleanRequired(String value) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException("Required property information is missing.");
		}
		return value.trim();
	}

	private static String cleanOptional(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	private static boolean ownerNameMatches(String ownerName, String requestedName) {
		var normalizedOwnerName = normalizeComparisonName(ownerName);
		return normalizedOwnerName.equals(requestedName)
				|| normalizedOwnerName.startsWith(requestedName + " ");
	}

	private static String normalizeComparisonName(String name) {
		if (name == null || name.isBlank()) {
			return "";
		}
		var normalized = name.toLowerCase(Locale.ROOT)
				.replaceAll("['’]s\\b", "")
				.replaceFirst("^\\s*the\\s+", "")
				.replaceAll("\\s+(?:boarding(?:\\s+house)?|house|accommodations?|properties?)\\s*$", "");
		return normalized.replaceAll("[^\\p{L}\\p{N}]+", " ")
				.trim()
				.replaceAll("\\s+", " ");
	}

	private static String firstNonBlank(String value, String fallback) {
		return value == null || value.isBlank() ? fallback : value;
	}

	private static String normalizePropertyType(String value) {
		if (value == null || value.isBlank()) {
			return PropertyType.BOARDING_HOUSE.name();
		}
		try {
			return PropertyType.valueOf(value.trim().toUpperCase(Locale.ROOT)).name();
		} catch (IllegalArgumentException exception) {
			throw new IllegalArgumentException("Choose a supported property type.");
		}
	}

	private static void validateProperty(Property property) {
		cleanRequired(property.getPropertyName());
		cleanRequired(property.getDescription());
		cleanRequired(property.getAddress());
		if (property.getGenderType() == null
				|| property.getLatitude() == null || property.getLongitude() == null
				|| property.getLatitude() < -90 || property.getLatitude() > 90
				|| property.getLongitude() < -180 || property.getLongitude() > 180) {
			throw new IllegalArgumentException("Property accommodation type or registered location is invalid.");
		}
	}
}
