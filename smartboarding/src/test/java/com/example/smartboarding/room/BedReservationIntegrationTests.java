package com.example.smartboarding.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"app.supabase.url=https://storage.example.test",
		"app.supabase.bucket=test-bucket",
		"spring.mongodb.uri=mongodb://127.0.0.1:27017/smartboarding_selenium_test",
		"spring.data.mongodb.auto-index-creation=false"
})
class BedReservationIntegrationTests {
	@Autowired
	private RoomRepository roomRepository;

	@Autowired
	private BedReservationService bedReservationService;

	private ObjectId roomId;
	private ObjectId otherRoomId;

	@BeforeEach
	void createTestRoom() {
		roomId = new ObjectId();
		var room = new Room();
		room.setId(roomId.toHexString());
		room.setPropertyId(new ObjectId());
		room.setOwnerId(new ObjectId());
		room.setRoomNumber("Concurrency Test Room");
		room.setType("4-Bed Shared");
		room.setTotalBeds(4);
		room.setStatus(RoomStatus.ACTIVE);
		roomRepository.save(room);
	}

	@AfterEach
	void removeTestRoom() {
		if (roomId != null) {
			roomRepository.deleteById(roomId.toHexString());
		}
		if (otherRoomId != null) {
			roomRepository.deleteById(otherRoomId.toHexString());
		}
	}

	@Test
	void simultaneousRequestsCanReserveOnlyOneClaimForTheSameBedAndDates() throws Exception {
		var start = LocalDate.now().plusMonths(2);
		var end = start.plusMonths(6);
		var expiry = Instant.now().plusSeconds(3600);
		var bedId = BedReservationService.bedId(roomId.toHexString(), 1);
		var ready = new CountDownLatch(2);
		var startTogether = new CountDownLatch(1);
		var executor = Executors.newFixedThreadPool(2);
		try {
			var first = executor.submit(() -> tryReserve(
					ready, startTogether, bedId, new ObjectId().toHexString(), start, end, expiry));
			var second = executor.submit(() -> tryReserve(
					ready, startTogether, bedId, new ObjectId().toHexString(), start, end, expiry));

			assertTrue(ready.await(5, TimeUnit.SECONDS));
			startTogether.countDown();
			var successfulReservations = (first.get(5, TimeUnit.SECONDS) ? 1 : 0)
					+ (second.get(5, TimeUnit.SECONDS) ? 1 : 0);

			assertEquals(1, successfulReservations);

			assertTrue(bedReservationService.reserve(
					roomId,
					bedId,
					1,
					new ObjectId().toHexString(),
					end,
					end.plusMonths(6),
					expiry));
			assertTrue(bedReservationService.reserve(
					roomId,
					BedReservationService.bedId(roomId.toHexString(), 2),
					2,
					new ObjectId().toHexString(),
					start,
					end,
					expiry));

			var room = roomRepository.findById(roomId.toHexString()).orElseThrow();
			assertEquals(3, room.getBedReservations().size());
			assertEquals(2, bedReservationService.getBeds(room, start, end, 0).stream()
					.filter(bed -> !bed.available())
					.count());
			assertFalse(bedReservationService.reserve(
					roomId,
					bedId,
					1,
					new ObjectId().toHexString(),
					start,
					end,
					expiry));

			otherRoomId = new ObjectId();
			var otherRoom = new Room();
			otherRoom.setId(otherRoomId.toHexString());
			otherRoom.setPropertyId(new ObjectId());
			otherRoom.setOwnerId(new ObjectId());
			otherRoom.setRoomNumber("Independent Test Room");
			otherRoom.setTotalBeds(1);
			otherRoom.setStatus(RoomStatus.ACTIVE);
			roomRepository.save(otherRoom);
			assertTrue(bedReservationService.reserve(
					otherRoomId,
					BedReservationService.bedId(otherRoomId.toHexString(), 1),
					1,
					new ObjectId().toHexString(),
					start,
					end,
					expiry));
			assertEquals(2, bedReservationService.getBeds(
					roomRepository.findById(roomId.toHexString()).orElseThrow(),
					start,
					end,
					0).stream().filter(bed -> !bed.available()).count());

			for (var bedNumber = 3; bedNumber <= 4; bedNumber++) {
				assertTrue(bedReservationService.reserve(
						roomId,
						BedReservationService.bedId(roomId.toHexString(), bedNumber),
						bedNumber,
						new ObjectId().toHexString(),
						start,
						end,
						expiry));
			}
			room = roomRepository.findById(roomId.toHexString()).orElseThrow();
			assertEquals(0, bedReservationService.getBeds(room, start, end, 0).stream()
					.filter(bed -> bed.available())
					.count());
		} finally {
			executor.shutdownNow();
		}
	}

	private boolean tryReserve(
			CountDownLatch ready,
			CountDownLatch startTogether,
			String bedId,
			String bookingId,
			LocalDate start,
			LocalDate end,
			Instant expiry) throws InterruptedException {
		ready.countDown();
		startTogether.await();
		return bedReservationService.reserve(roomId, bedId, 1, bookingId, start, end, expiry);
	}
}
