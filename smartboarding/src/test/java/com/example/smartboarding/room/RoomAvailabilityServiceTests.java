package com.example.smartboarding.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;

import com.example.smartboarding.storage.SupabaseStorageService;

@ExtendWith(MockitoExtension.class)
class RoomAvailabilityServiceTests {
	private static final ObjectId PROPERTY_ID = new ObjectId("507f1f77bcf86cd799439011");
	private static final ObjectId ROOM_ID = new ObjectId("507f1f77bcf86cd799439012");

	@Mock
	private RoomRepository roomRepository;

	@Mock
	private BookingOccupancyService bookingOccupancyService;

	@Mock
	private MongoTemplate mongoTemplate;

	@Mock
	private SupabaseStorageService storageService;

	@Test
	void derivesOccupiedAndAvailableBedsFromActiveBookings() {
		var room = new Room();
		room.setId(ROOM_ID.toHexString());
		room.setPropertyId(PROPERTY_ID);
		room.setOwnerId(new ObjectId("507f1f77bcf86cd799439013"));
		room.setRoomNumber("Room 1");
		room.setType("2-Bed Shared");
		room.setTotalBeds(2);
		room.setPricePerBed(new BigDecimal("12500"));
		room.setStatus(RoomStatus.ACTIVE);
		when(roomRepository.findByPropertyIdInAndStatus(List.of(PROPERTY_ID), RoomStatus.ACTIVE))
				.thenReturn(List.of(room));
		when(bookingOccupancyService.countActiveUnassignedBookings(List.of(ROOM_ID)))
				.thenReturn(Map.of(ROOM_ID, 1L));

		var rooms = new RoomAvailabilityService(
				roomRepository, bookingOccupancyService, new BedReservationService(mongoTemplate), storageService)
				.getForProperty(PROPERTY_ID, true);

		assertEquals(1, rooms.get(0).occupiedBeds());
		assertEquals(1, rooms.get(0).availableBeds());
	}

	@Test
	void includesOnlyTheRoomImagesInItsResponse() {
		var room = new Room();
		room.setId(ROOM_ID.toHexString());
		room.setPropertyId(PROPERTY_ID);
		room.setOwnerId(new ObjectId("507f1f77bcf86cd799439013"));
		room.setRoomNumber("Room 1");
		room.setType("Single");
		room.setTotalBeds(1);
		room.setStatus(RoomStatus.ACTIVE);
		var image = new RoomImage();
		image.setImageId("room-one-image");
		image.setStoragePath("properties/property/rooms/room-one/image.png");
		image.setOriginalFileName("room.png");
		image.setContentType("image/png");
		room.setImages(List.of(image));
		when(roomRepository.findByPropertyIdInAndStatus(List.of(PROPERTY_ID), RoomStatus.ACTIVE))
				.thenReturn(List.of(room));
		when(bookingOccupancyService.countActiveUnassignedBookings(List.of(ROOM_ID)))
				.thenReturn(Map.of());
		when(storageService.publicUrl(image.getStoragePath())).thenReturn("https://images.test/room.png");

		var response = new RoomAvailabilityService(
				roomRepository, bookingOccupancyService, new BedReservationService(mongoTemplate), storageService)
				.getForProperty(PROPERTY_ID, true)
				.get(0);

		assertEquals(1, response.images().size());
		assertEquals(ROOM_ID.toHexString(), response.images().get(0).roomId());
		assertEquals(PROPERTY_ID.toHexString(), response.images().get(0).propertyId());
		assertEquals("https://images.test/room.png", response.images().get(0).imageUrl());
	}
}
