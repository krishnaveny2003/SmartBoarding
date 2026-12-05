package com.example.smartboarding.room;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.HashSet;
import java.time.LocalDate;

import org.bson.types.ObjectId;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.example.smartboarding.property.Property;
import com.example.smartboarding.property.PropertyService;
import com.example.smartboarding.property.dto.PropertyResponse;
import com.example.smartboarding.room.dto.RoomCreateRequest;
import com.example.smartboarding.room.dto.RoomResponse;
import com.example.smartboarding.room.dto.RoomUpdateRequest;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.UserRole;

@Service
public class RoomService {
	private final RoomRepository roomRepository;
	private final PropertyService propertyService;
	private final RoomAvailabilityService roomAvailabilityService;
	private final BookingOccupancyService bookingOccupancyService;
	private final BedReservationService bedReservationService;

	public RoomService(
			RoomRepository roomRepository,
			PropertyService propertyService,
			RoomAvailabilityService roomAvailabilityService,
			BookingOccupancyService bookingOccupancyService,
			BedReservationService bedReservationService) {
		this.roomRepository = roomRepository;
		this.propertyService = propertyService;
		this.roomAvailabilityService = roomAvailabilityService;
		this.bookingOccupancyService = bookingOccupancyService;
		this.bedReservationService = bedReservationService;
	}

	public List<RoomResponse> getPropertyRooms(String propertyId, UserPrincipal principal) {
		return getPropertyRooms(propertyId, principal, null, null);
	}

	public List<RoomResponse> getPropertyRooms(
			String propertyId,
			UserPrincipal principal,
			LocalDate moveInDate,
			Integer stayDurationMonths) {
		var property = accessibleProperty(propertyId, principal);
		if ((moveInDate == null) != (stayDurationMonths == null)) {
			throw new IllegalArgumentException("Provide both move-in date and stay duration.");
		}
		if (moveInDate != null && (stayDurationMonths < 1 || stayDurationMonths > 24
				|| moveInDate.isBefore(LocalDate.now()))) {
			throw new IllegalArgumentException("Enter a valid future move-in date and stay duration.");
		}
		var ownerView = principal != null
				&& principal.getRole() == UserRole.OWNER
				&& property.getOwnerId().equals(new ObjectId(principal.getUser().getId()));
		if (moveInDate != null) {
			return roomAvailabilityService.getForProperty(
					new ObjectId(property.getId()),
					!ownerView,
					moveInDate,
					moveInDate.plusMonths(stayDurationMonths));
		}
		return roomAvailabilityService.getForProperty(
				new ObjectId(property.getId()), !ownerView);
	}

	public RoomResponse getRoom(String roomId, UserPrincipal principal) {
		var room = findRoom(roomId);
		var property = accessibleProperty(room.getPropertyId().toHexString(), principal);
		var ownerView = principal != null
				&& principal.getRole() == UserRole.OWNER
				&& property.getOwnerId().equals(new ObjectId(principal.getUser().getId()));
		if (room.getStatus() == RoomStatus.DELETED || (!ownerView && room.getStatus() != RoomStatus.ACTIVE)) {
			throw new RoomNotFoundException();
		}
		return roomAvailabilityService.getResponse(room);
	}

	public RoomResponse createRoom(
			String propertyId,
			RoomCreateRequest request,
			UserPrincipal principal) {
		var property = propertyService.getOwnedProperty(propertyId, principal);
		validateRoomNumber(property.getId(), request.roomNumber(), null);
		validateFloorNumber(request.floorNumber());
		var now = Instant.now();
		var room = new Room();
		room.setPropertyId(new ObjectId(property.getId()));
		room.setOwnerId(property.getOwnerId());
		room.setRoomNumber(cleanRequired(request.roomNumber(), "Room number"));
		room.setType(cleanRequired(request.type(), "Room type"));
		room.setTotalBeds(request.totalBeds());
		room.setPricePerBed(request.pricePerBed());
		room.setHasAttachedBath(request.hasAttachedBath());
		room.setGenderRestriction(cleanOptional(request.genderRestriction()));
		room.setFacilities(cleanFacilities(request.facilities()));
		room.setDescription(cleanOptional(request.description()));
		room.setFloorNumber(request.floorNumber());
		room.setStatus(RoomStatus.ACTIVE);
		room.setCreatedAt(now);
		room.setUpdatedAt(now);
		return roomAvailabilityService.getResponse(roomRepository.save(room));
	}

	public RoomResponse updateRoom(
			String roomId,
			RoomUpdateRequest request,
			UserPrincipal principal) {
		var room = findOwnedRoom(roomId, principal);
		if (!request.hasEditableFields()) {
			throw new IllegalArgumentException("Provide at least one room field to update.");
		}
		if (request.roomNumber() != null) {
			validateRoomNumber(room.getPropertyId().toHexString(), request.roomNumber(), room.getId());
			room.setRoomNumber(cleanRequired(request.roomNumber(), "Room number"));
		}
		if (request.type() != null) {
			room.setType(cleanRequired(request.type(), "Room type"));
		}
		if (request.totalBeds() != null) {
			var capacityRoomId = new ObjectId(room.getId());
			var legacyBookings = bookingOccupancyService
					.countActiveUnassignedBookings(List.of(capacityRoomId))
					.getOrDefault(capacityRoomId, 0L);
			if (legacyBookings > request.totalBeds()
					|| bedReservationService.hasReservationsAboveBedCount(capacityRoomId, request.totalBeds())) {
				throw new RoomConflictException("Total beds cannot be lower than reserved bed numbers.");
			}
			room.setTotalBeds(request.totalBeds());
		}
		if (request.pricePerBed() != null) {
			room.setPricePerBed(request.pricePerBed());
		}
		if (request.hasAttachedBath() != null) {
			room.setHasAttachedBath(request.hasAttachedBath());
		}
		if (request.genderRestriction() != null) {
			room.setGenderRestriction(cleanOptional(request.genderRestriction()));
		}
		if (request.facilities() != null) {
			room.setFacilities(cleanFacilities(request.facilities()));
		}
		if (request.description() != null) {
			room.setDescription(cleanOptional(request.description()));
		}
		if (request.floorNumber() != null) {
			validateFloorNumber(request.floorNumber());
			room.setFloorNumber(request.floorNumber());
		}
		room.setUpdatedAt(Instant.now());
		return roomAvailabilityService.getResponse(roomRepository.save(room));
	}

	public void deleteRoom(String roomId, UserPrincipal principal) {
		var room = findOwnedRoom(roomId, principal);
		if (bookingOccupancyService.hasActiveBookings(new ObjectId(room.getId()))) {
			throw new RoomConflictException("A room with pending or approved bookings cannot be deleted.");
		}
		room.setStatus(RoomStatus.DELETED);
		room.setUpdatedAt(Instant.now());
		roomRepository.save(room);
	}

	public RoomResponse activateRoom(String roomId, UserPrincipal principal) {
		return updateStatus(roomId, RoomStatus.ACTIVE, principal);
	}

	public RoomResponse deactivateRoom(String roomId, UserPrincipal principal) {
		return updateStatus(roomId, RoomStatus.INACTIVE, principal);
	}

	private RoomResponse updateStatus(String roomId, RoomStatus status, UserPrincipal principal) {
		var room = findOwnedRoom(roomId, principal);
		room.setStatus(status);
		room.setUpdatedAt(Instant.now());
		return roomAvailabilityService.getResponse(roomRepository.save(room));
	}

	private Room findOwnedRoom(String roomId, UserPrincipal principal) {
		if (principal == null || principal.getRole() != UserRole.OWNER) {
			throw new AccessDeniedException("Only owners can manage rooms.");
		}
		var room = findRoom(roomId);
		var property = propertyService.getOwnedProperty(room.getPropertyId().toHexString(), principal);
		if (!Objects.equals(room.getOwnerId(), property.getOwnerId())
				|| room.getStatus() == RoomStatus.DELETED) {
			throw new RoomNotFoundException();
		}
		return room;
	}

	public Room getOwnedRoom(String roomId, UserPrincipal principal) {
		return findOwnedRoom(roomId, principal);
	}

	private Property accessibleProperty(String propertyId, UserPrincipal principal) {
		if (principal != null && principal.getRole() == UserRole.OWNER) {
			return propertyService.getOwnedProperty(propertyId, principal);
		}
		PropertyResponse response = propertyService.getProperty(propertyId, principal);
		var property = new Property();
		property.setId(response.id());
		property.setOwnerId(new ObjectId(response.ownerId()));
		return property;
	}

	private Room findRoom(String roomId) {
		if (roomId == null || !ObjectId.isValid(roomId)) {
			throw new RoomNotFoundException();
		}
		return roomRepository.findById(roomId).orElseThrow(RoomNotFoundException::new);
	}

	private void validateRoomNumber(String propertyId, String roomNumber, String excludedRoomId) {
		var normalized = cleanRequired(roomNumber, "Room number");
		var duplicate = excludedRoomId == null
				? roomRepository.existsByPropertyIdAndRoomNumberIgnoreCaseAndStatusNot(
						new ObjectId(propertyId), normalized, RoomStatus.DELETED)
				: roomRepository.existsByPropertyIdAndRoomNumberIgnoreCaseAndStatusNotAndIdNot(
						new ObjectId(propertyId), normalized, RoomStatus.DELETED, excludedRoomId);
		if (duplicate) {
			throw new RoomConflictException("A room with this number already exists at the property.");
		}
	}

	private static List<String> cleanFacilities(List<String> facilities) {
		if (facilities == null) {
			return List.of();
		}
		var seen = new HashSet<String>();
		var cleaned = new java.util.ArrayList<String>();
		for (var facility : facilities) {
			var value = cleanRequired(facility, "Facility");
			if (!seen.add(value.toLowerCase(Locale.ROOT))) {
				throw new IllegalArgumentException("Room facilities cannot contain duplicates.");
			}
			cleaned.add(value);
		}
		return List.copyOf(cleaned);
	}

	private static void validateFloorNumber(Integer floorNumber) {
		if (floorNumber != null && floorNumber < 0) {
			throw new IllegalArgumentException("Floor number cannot be negative.");
		}
	}

	private static String cleanRequired(String value, String field) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException(field + " is required.");
		}
		return value.trim();
	}

	private static String cleanOptional(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
