package com.example.smartboarding.booking;

import java.util.List;
import java.time.Instant;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface BookingRepository extends MongoRepository<Booking, String> {
	List<Booking> findByStudentIdOrderByCreatedAtDesc(ObjectId studentId);
	List<Booking> findByOwnerIdOrderByCreatedAtDesc(ObjectId ownerId);
	List<Booking> findByBookingStatusAndHoldingFeePaidFalseAndReservationExpiresAtBefore(
			BookingStatus bookingStatus, Instant expiresBefore);
}
