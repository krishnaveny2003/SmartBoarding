package com.example.smartboarding.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import com.example.smartboarding.property.Property;
import com.example.smartboarding.property.PropertyService;
import com.example.smartboarding.room.dto.RoomCreateRequest;
import com.example.smartboarding.room.dto.RoomResponse;
import com.example.smartboarding.room.dto.RoomUpdateRequest;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRole;

@ExtendWith(MockitoExtension.class)
class RoomServiceTests {
	private static final String PROPERTY_ID = "507f1f77bcf86cd799439011";
	private static final String OWNER_ID = "507f1f77bcf86cd799439012";
	private static final String ROOM_ID = "507f1f77bcf86cd799439013";

	@Mock
	private RoomRepository roomRepository;

	@Mock
	private PropertyService propertyService;

	@Mock
	private RoomAvailabilityService roomAvailabilityService;

	@Mock
	private BookingOccupancyService bookingOccupancyService;

	@Mock
	private BedReservationService bedReservationService;

	@InjectMocks
	private RoomService roomService;

	@Test
	void createsRoomForAuthenticatedPropertyOwner() {
		var principal = new UserPrincipal(owner(OWNER_ID));
		when(propertyService.getOwnedProperty(PROPERTY_ID, principal)).thenReturn(property());
		when(roomRepository.existsByPropertyIdAndRoomNumberIgnoreCaseAndStatusNot(
				new ObjectId(PROPERTY_ID), "Room 1", RoomStatus.DELETED)).thenReturn(false);
		when(roomRepository.save(any(Room.class))).thenAnswer(invocation -> {
			var room = invocation.getArgument(0, Room.class);
			room.setId(ROOM_ID);
			return room;
		});
		when(roomAvailabilityService.getResponse(any(Room.class))).thenAnswer(invocation ->
				response(invocation.getArgument(0, Room.class)));

		var response = roomService.createRoom(PROPERTY_ID, new RoomCreateRequest(
				"Room 1", "2-Bed Shared", 2, new BigDecimal("12500"), true,
				null, null, null, null), principal);

		var saved = ArgumentCaptor.forClass(Room.class);
		verify(roomRepository).save(saved.capture());
		assertEquals(new ObjectId(PROPERTY_ID), saved.getValue().getPropertyId());
		assertEquals(new ObjectId(OWNER_ID), saved.getValue().getOwnerId());
		assertEquals(RoomStatus.ACTIVE, saved.getValue().getStatus());
		assertEquals(2, response.totalBeds());
	}

	@Test
	void ownerCannotReduceCapacityBelowPendingAndApprovedBookings() {
		var principal = new UserPrincipal(owner(OWNER_ID));
		var room = room();
		when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room));
		when(propertyService.getOwnedProperty(PROPERTY_ID, principal)).thenReturn(property());
		when(bookingOccupancyService.countActiveUnassignedBookings(List.of(new ObjectId(ROOM_ID))))
				.thenReturn(Map.of());
		when(bedReservationService.hasReservationsAboveBedCount(new ObjectId(ROOM_ID), 1)).thenReturn(true);

		assertThrows(RoomConflictException.class, () -> roomService.updateRoom(
				ROOM_ID, new RoomUpdateRequest(null, null, 1, null, null, null, null, null, null), principal));

		verify(roomRepository, never()).save(any(Room.class));
	}

	@Test
	void roomWithPendingOrApprovedBookingsCannotBeDeleted() {
		var principal = new UserPrincipal(owner(OWNER_ID));
		when(roomRepository.findById(ROOM_ID)).thenReturn(Optional.of(room()));
		when(propertyService.getOwnedProperty(PROPERTY_ID, principal)).thenReturn(property());
		when(bookingOccupancyService.hasActiveBookings(new ObjectId(ROOM_ID))).thenReturn(true);

		assertThrows(RoomConflictException.class, () -> roomService.deleteRoom(ROOM_ID, principal));

		verify(roomRepository, never()).save(any(Room.class));
	}

	@Test
	void nonOwnersCannotMutateRooms() {
		var student = new User();
		student.setId("507f1f77bcf86cd799439014");
		student.setRole(UserRole.STUDENT);

		assertThrows(AccessDeniedException.class,
				() -> roomService.deleteRoom(ROOM_ID, new UserPrincipal(student)));

		verify(roomRepository, never()).findById(ROOM_ID);
	}

	@Test
	void roomNumbersMustBeUniqueWithinTheirProperty() {
		var principal = new UserPrincipal(owner(OWNER_ID));
		when(propertyService.getOwnedProperty(PROPERTY_ID, principal)).thenReturn(property());
		when(roomRepository.existsByPropertyIdAndRoomNumberIgnoreCaseAndStatusNot(
				new ObjectId(PROPERTY_ID), "Room 1", RoomStatus.DELETED)).thenReturn(true);

		assertThrows(RoomConflictException.class, () -> roomService.createRoom(
				PROPERTY_ID, new RoomCreateRequest(
						"Room 1", "Single Private", 1, new BigDecimal("18000"), false,
						null, null, null, null), principal));

		verify(roomRepository, never()).save(any(Room.class));
	}

	private static RoomResponse response(Room room) {
		return new RoomResponse(
				room.getId(), room.getPropertyId().toHexString(), room.getRoomNumber(), room.getType(),
				room.getTotalBeds(), 0, room.getTotalBeds(), room.getPricePerBed(), room.isHasAttachedBath(),
				room.getGenderRestriction(), room.getFacilities(), room.getDescription(), room.getFloorNumber(),
				room.getStatus().name(), room.getCreatedAt(), room.getUpdatedAt(), java.util.List.of(),
				java.util.List.of());
	}

	private static Property property() {
		var property = new Property();
		property.setId(PROPERTY_ID);
		property.setOwnerId(new ObjectId(OWNER_ID));
		return property;
	}

	private static Room room() {
		var room = new Room();
		room.setId(ROOM_ID);
		room.setPropertyId(new ObjectId(PROPERTY_ID));
		room.setOwnerId(new ObjectId(OWNER_ID));
		room.setRoomNumber("Room 1");
		room.setType("2-Bed Shared");
		room.setTotalBeds(2);
		room.setPricePerBed(new BigDecimal("12500"));
		room.setStatus(RoomStatus.ACTIVE);
		return room;
	}

	private static User owner(String id) {
		var owner = new User();
		owner.setId(id);
		owner.setRole(UserRole.OWNER);
		return owner;
	}
}
