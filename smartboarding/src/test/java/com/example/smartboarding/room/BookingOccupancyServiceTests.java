package com.example.smartboarding.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

@ExtendWith(MockitoExtension.class)
class BookingOccupancyServiceTests {
	@Mock
	private MongoTemplate mongoTemplate;

	@Test
	void queriesBookingCollectionUsingTheProvidedRoomReferenceAndActiveStatuses() {
		var roomId = new ObjectId("507f1f77bcf86cd799439011");
		when(mongoTemplate.count(any(Query.class), eq("bookings"))).thenReturn(1L);

		var count = new BookingOccupancyService(mongoTemplate).countActiveBookings(roomId);

		assertEquals(1L, count);
		var query = ArgumentCaptor.forClass(Query.class);
		verify(mongoTemplate).count(query.capture(), eq("bookings"));
		var fields = query.getValue().getQueryObject().toJson();
		assertTrue(fields.contains(roomId.toHexString()));
		assertTrue(fields.contains("bookingStatus"));
		assertTrue(fields.contains("PENDING"));
	}
}
