package com.example.smartboarding.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

@ExtendWith(MockitoExtension.class)
class BedReservationServiceTests {
	private static final String ROOM_ID = "507f1f77bcf86cd799439011";

	@Mock
	private MongoTemplate mongoTemplate;

	@Test
	void listsEachBedAndRespectsRequestedDateOverlap() {
		var room = roomWithReservation(
				1, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 4, 1), null);
		var service = new BedReservationService(mongoTemplate);

		var overlapping = service.getBeds(
				room, LocalDate.of(2027, 3, 1), LocalDate.of(2027, 6, 1), 0);
		var nonOverlapping = service.getBeds(
				room, LocalDate.of(2027, 4, 1), LocalDate.of(2027, 7, 1), 0);

		assertEquals(4, overlapping.size());
		assertFalse(overlapping.get(0).available());
		assertEquals(3, overlapping.stream().filter(bed -> bed.available()).count());
		assertTrue(nonOverlapping.get(0).available());
		assertEquals(4, nonOverlapping.stream().filter(bed -> bed.available()).count());
	}

	@Test
	void bookingTwoDifferentBedsLeavesTheOtherTwoAvailable() {
		var room = roomWithReservation(1, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 4, 1), null);
		var secondReservation = new BedReservation();
		secondReservation.setBedId(BedReservationService.bedId(ROOM_ID, 2));
		secondReservation.setBookingId(new ObjectId().toHexString());
		secondReservation.setMoveInDate(LocalDate.of(2027, 1, 1));
		secondReservation.setMoveOutDate(LocalDate.of(2027, 4, 1));
		room.getBedReservations().add(secondReservation);

		var beds = new BedReservationService(mongoTemplate).getBeds(
				room, LocalDate.of(2027, 2, 1), LocalDate.of(2027, 3, 1), 0);

		assertEquals(2, beds.stream().filter(bed -> !bed.available()).count());
		assertEquals(2, beds.stream().filter(bed -> bed.available()).count());
	}

	@Test
	void reservesOnlyWhenAtomicRoomUpdateFindsTheBedFree() {
		var room = roomWithReservation(0, null, null, null);
		when(mongoTemplate.findAndModify(
				any(Query.class),
				any(Update.class),
				any(FindAndModifyOptions.class),
				eq(Room.class)))
				.thenReturn(room)
				.thenReturn(null);
		var service = new BedReservationService(mongoTemplate);
		var roomObjectId = new ObjectId(ROOM_ID);
		var start = LocalDate.of(2027, 1, 1);
		var end = LocalDate.of(2027, 4, 1);
		var expiresAt = Instant.parse("2026-12-01T00:00:00Z");
		var bedId = BedReservationService.bedId(ROOM_ID, 1);

		assertTrue(service.reserve(roomObjectId, bedId, 1, new ObjectId().toHexString(), start, end, expiresAt));
		assertFalse(service.reserve(roomObjectId, bedId, 1, new ObjectId().toHexString(), start, end, expiresAt));
		verify(mongoTemplate, org.mockito.Mockito.times(2)).findAndModify(
				any(Query.class), any(Update.class), any(FindAndModifyOptions.class), eq(Room.class));
	}

	@Test
	void rejectsBedIdsOutsideTheSelectedRoomCapacity() {
		assertThrows(RoomConflictException.class, () -> BedReservationService.bedNumber(
				ROOM_ID, BedReservationService.bedId(ROOM_ID, 5), 4));
	}

	private static Room roomWithReservation(
			int bedNumber,
			LocalDate moveIn,
			LocalDate moveOut,
			Instant expiresAt) {
		var room = new Room();
		room.setId(ROOM_ID);
		room.setPropertyId(new ObjectId());
		room.setRoomNumber("200");
		room.setTotalBeds(4);
		room.setStatus(RoomStatus.ACTIVE);
		if (bedNumber > 0) {
			var reservation = new BedReservation();
			reservation.setBedId(BedReservationService.bedId(ROOM_ID, bedNumber));
			reservation.setBookingId(new ObjectId().toHexString());
			reservation.setMoveInDate(moveIn);
			reservation.setMoveOutDate(moveOut);
			reservation.setExpiresAt(expiresAt);
			room.setBedReservations(List.of(reservation));
		}
		return room;
	}
}
