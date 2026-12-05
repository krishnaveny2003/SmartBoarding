package com.example.smartboarding.room;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import com.example.smartboarding.room.dto.BedAvailabilityResponse;

@Service
public class BedReservationService {
	private final MongoTemplate mongoTemplate;

	public BedReservationService(MongoTemplate mongoTemplate) {
		this.mongoTemplate = mongoTemplate;
	}

	public static String bedId(String roomId, int bedNumber) {
		return roomId + "-bed-" + bedNumber;
	}

	public static int bedNumber(String roomId, String bedId, int totalBeds) {
		if (roomId == null || bedId == null) {
			throw new RoomConflictException("Select an available bed.");
		}
		for (var number = 1; number <= totalBeds; number++) {
			if (bedId(roomId, number).equals(bedId)) {
				return number;
			}
		}
		throw new RoomConflictException("The selected bed does not belong to this room.");
	}

	public boolean reserve(
			ObjectId roomId,
			String bedId,
			int bedNumber,
			String bookingId,
			LocalDate moveInDate,
			LocalDate moveOutDate,
			Instant expiresAt) {
		var now = Instant.now();
		var overlappingReservation = new Criteria().andOperator(
				Criteria.where("bedId").is(bedId),
				Criteria.where("moveInDate").lt(moveOutDate),
				Criteria.where("moveOutDate").gt(moveInDate),
				new Criteria().orOperator(
						Criteria.where("expiresAt").is(null),
						Criteria.where("expiresAt").gt(now)));
		var query = Query.query(new Criteria().andOperator(
				Criteria.where("_id").is(roomId),
				Criteria.where("status").is(RoomStatus.ACTIVE.name()),
				Criteria.where("totalBeds").gte(bedNumber),
				Criteria.where("bedReservations").not().elemMatch(overlappingReservation)));

		var reservation = new BedReservation();
		reservation.setBedId(bedId);
		reservation.setBookingId(bookingId);
		reservation.setMoveInDate(moveInDate);
		reservation.setMoveOutDate(moveOutDate);
		reservation.setExpiresAt(expiresAt);
		return mongoTemplate.findAndModify(
				query,
				new Update().push("bedReservations", reservation),
				FindAndModifyOptions.options().returnNew(true),
				Room.class) != null;
	}

	public void activate(String roomId, String bookingId) {
		mongoTemplate.updateFirst(
				Query.query(Criteria.where("_id").is(new ObjectId(roomId))
						.and("bedReservations.bookingId").is(bookingId)),
				new Update().unset("bedReservations.$.expiresAt"),
				Room.class);
	}

	public void release(String roomId, String bookingId) {
		mongoTemplate.updateFirst(
				Query.query(Criteria.where("_id").is(new ObjectId(roomId))),
				new Update().pull("bedReservations", Query.query(
						Criteria.where("bookingId").is(bookingId)).getQueryObject()),
				Room.class);
	}

	public boolean hasReservationsAboveBedCount(ObjectId roomId, int totalBeds) {
		var room = mongoTemplate.findById(roomId, Room.class);
		return room != null && room.getBedReservations() != null && room.getBedReservations().stream()
				.anyMatch(reservation -> {
					try {
						return Integer.parseInt(reservation.getBedId()
								.substring(reservation.getBedId().lastIndexOf("-bed-") + 5)) > totalBeds;
					} catch (RuntimeException exception) {
						return true;
					}
				});
	}

	public List<BedAvailabilityResponse> getBeds(
			Room room,
			LocalDate moveInDate,
			LocalDate moveOutDate,
			long legacyUnassignedBookings) {
		var now = Instant.now();
		var reservations = room.getBedReservations() == null ? List.<BedReservation>of()
				: room.getBedReservations();
		var beds = new ArrayList<BedAvailabilityResponse>(room.getTotalBeds());
		for (var number = 1; number <= room.getTotalBeds(); number++) {
			var id = bedId(room.getId(), number);
			var reserved = number <= legacyUnassignedBookings || reservations.stream()
					.filter(reservation -> id.equals(reservation.getBedId()))
					.anyMatch(reservation -> isUnavailable(reservation, moveInDate, moveOutDate, now));
			beds.add(new BedAvailabilityResponse(
					id, number, reserved ? "UNAVAILABLE" : "AVAILABLE", !reserved));
		}
		return List.copyOf(beds);
	}

	private static boolean isUnavailable(
			BedReservation reservation,
			LocalDate moveInDate,
			LocalDate moveOutDate,
			Instant now) {
		if (reservation.getExpiresAt() != null && !reservation.getExpiresAt().isAfter(now)) {
			return false;
		}
		if (moveInDate == null || moveOutDate == null
				|| reservation.getMoveInDate() == null || reservation.getMoveOutDate() == null) {
			return true;
		}
		return reservation.getMoveInDate().isBefore(moveOutDate)
				&& reservation.getMoveOutDate().isAfter(moveInDate);
	}
}
