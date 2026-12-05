package com.example.smartboarding.room;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

@Service
public class BookingOccupancyService {
	private static final List<String> ACTIVE_STATUSES =
			List.of("PENDING", "APPROVED", "CONFIRMED", "CHECKED_IN");
	private final MongoTemplate mongoTemplate;

	public BookingOccupancyService(MongoTemplate mongoTemplate) {
		this.mongoTemplate = mongoTemplate;
	}

	public long countActiveBookings(ObjectId roomId) {
		return mongoTemplate.count(activeBookingQuery(roomId), "bookings");
	}

	public boolean hasActiveBookings(ObjectId roomId) {
		return mongoTemplate.exists(activeBookingQuery(roomId), "bookings");
	}

	public Map<ObjectId, Long> countActiveBookings(Collection<ObjectId> roomIds) {
		if (roomIds.isEmpty() || !mongoTemplate.collectionExists("bookings")) {
			return Map.of();
		}
		var pipeline = List.of(
				new Document("$match", new Document("roomId", new Document("$in", roomIds))
						.append("$or", List.of(
								new Document("bookingStatus", new Document("$in", ACTIVE_STATUSES)),
								new Document("status", new Document("$in", ACTIVE_STATUSES))))),
				new Document("$group", new Document("_id", "$roomId").append("count", new Document("$sum", 1))));
		var result = new HashMap<ObjectId, Long>();
		for (var document : mongoTemplate.getCollection("bookings").aggregate(pipeline)) {
			if (document.get("_id") instanceof ObjectId roomId
					&& document.get("count") instanceof Number count) {
				result.put(roomId, count.longValue());
			}
		}
		return result;
	}

	public Map<ObjectId, Long> countActiveUnassignedBookings(Collection<ObjectId> roomIds) {
		if (roomIds.isEmpty() || !mongoTemplate.collectionExists("bookings")) {
			return Map.of();
		}
		var pipeline = List.of(
				new Document("$match", new Document("roomId", new Document("$in", roomIds))
						.append("bedId", null)
						.append("$or", List.of(
								new Document("bookingStatus", new Document("$in", ACTIVE_STATUSES)),
								new Document("status", new Document("$in", ACTIVE_STATUSES))))),
				new Document("$group", new Document("_id", "$roomId").append("count", new Document("$sum", 1))));
		var result = new HashMap<ObjectId, Long>();
		for (var document : mongoTemplate.getCollection("bookings").aggregate(pipeline)) {
			if (document.get("_id") instanceof ObjectId roomId
					&& document.get("count") instanceof Number count) {
				result.put(roomId, count.longValue());
			}
		}
		return Map.copyOf(result);
	}

	private static Query activeBookingQuery(ObjectId roomId) {
		return Query.query(new Criteria().andOperator(
				Criteria.where("roomId").is(roomId),
				new Criteria().orOperator(
						Criteria.where("bookingStatus").in(ACTIVE_STATUSES),
						Criteria.where("status").in(ACTIVE_STATUSES))));
	}
}
