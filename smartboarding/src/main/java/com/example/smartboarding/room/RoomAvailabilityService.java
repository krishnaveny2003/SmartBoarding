package com.example.smartboarding.room;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.time.LocalDate;

import org.bson.types.ObjectId;
import org.springframework.stereotype.Service;

import com.example.smartboarding.room.dto.RoomResponse;
import com.example.smartboarding.room.dto.RoomImageResponse;
import com.example.smartboarding.storage.SupabaseStorageService;

@Service
public class RoomAvailabilityService {
	private final RoomRepository roomRepository;
	private final BookingOccupancyService bookingOccupancyService;
	private final BedReservationService bedReservationService;
	private final SupabaseStorageService storageService;

	public RoomAvailabilityService(
			RoomRepository roomRepository,
			BookingOccupancyService bookingOccupancyService,
			BedReservationService bedReservationService,
			SupabaseStorageService storageService) {
		this.roomRepository = roomRepository;
		this.bookingOccupancyService = bookingOccupancyService;
		this.bedReservationService = bedReservationService;
		this.storageService = storageService;
	}

	public Map<ObjectId, List<RoomResponse>> getByPropertyIds(
			Collection<ObjectId> propertyIds,
			boolean activeOnly) {
		return getByPropertyIds(propertyIds, activeOnly, null, null);
	}

	public Map<ObjectId, List<RoomResponse>> getByPropertyIds(
			Collection<ObjectId> propertyIds,
			boolean activeOnly,
			LocalDate moveInDate,
			LocalDate moveOutDate) {
		if (propertyIds.isEmpty()) {
			return Map.of();
		}
		var rooms = activeOnly
				? roomRepository.findByPropertyIdInAndStatus(propertyIds, RoomStatus.ACTIVE)
				: roomRepository.findByPropertyIdInAndStatusNot(propertyIds, RoomStatus.DELETED);
		var roomIds = rooms.stream().map(room -> new ObjectId(room.getId())).toList();
		var unassignedBookingsByRoom = bookingOccupancyService.countActiveUnassignedBookings(roomIds);
		var result = new HashMap<ObjectId, List<RoomResponse>>();
		for (var room : rooms) {
			result.computeIfAbsent(room.getPropertyId(), ignored -> new java.util.ArrayList<>())
					.add(toResponse(room, moveInDate, moveOutDate,
							unassignedBookingsByRoom.getOrDefault(new ObjectId(room.getId()), 0L)));
		}
		result.replaceAll((ignored, propertyRooms) -> propertyRooms.stream()
				.sorted(java.util.Comparator.comparing(RoomResponse::roomNumber,
						String.CASE_INSENSITIVE_ORDER))
				.toList());
		return Map.copyOf(result);
	}

	public List<RoomResponse> getForProperty(ObjectId propertyId, boolean activeOnly) {
		return getByPropertyIds(List.of(propertyId), activeOnly).getOrDefault(propertyId, List.of());
	}

	public List<RoomResponse> getForProperty(
			ObjectId propertyId,
			boolean activeOnly,
			LocalDate moveInDate,
			LocalDate moveOutDate) {
		return getByPropertyIds(List.of(propertyId), activeOnly, moveInDate, moveOutDate)
				.getOrDefault(propertyId, List.of());
	}

	public RoomResponse getResponse(Room room) {
		var roomId = new ObjectId(room.getId());
		var unassigned = bookingOccupancyService.countActiveUnassignedBookings(List.of(roomId))
				.getOrDefault(roomId, 0L);
		return toResponse(room, null, null, unassigned);
	}

	private RoomResponse toResponse(
			Room room,
			LocalDate moveInDate,
			LocalDate moveOutDate,
			long legacyUnassignedBookings) {
		var beds = bedReservationService.getBeds(room, moveInDate, moveOutDate, legacyUnassignedBookings);
		var occupiedBeds = Math.toIntExact(beds.stream().filter(bed -> !bed.available()).count());
		var images = room.getImages() == null ? List.<RoomImageResponse>of() : room.getImages().stream()
				.map(image -> new RoomImageResponse(
						image.getImageId(),
						room.getId(),
						room.getPropertyId().toHexString(),
						storageService.publicUrl(image.getStoragePath()),
						image.getOriginalFileName(),
						image.getContentType(),
						image.getUploadedAt()))
				.toList();
		return new RoomResponse(
				room.getId(),
				room.getPropertyId().toHexString(),
				room.getRoomNumber(),
				room.getType(),
				room.getTotalBeds(),
				occupiedBeds,
				room.getTotalBeds() - occupiedBeds,
				room.getPricePerBed(),
				room.isHasAttachedBath(),
				room.getGenderRestriction(),
				List.copyOf(room.getFacilities()),
				room.getDescription(),
				room.getFloorNumber(),
				room.getStatus().name(),
				room.getCreatedAt(),
				room.getUpdatedAt(),
				beds,
				images);
	}
}
