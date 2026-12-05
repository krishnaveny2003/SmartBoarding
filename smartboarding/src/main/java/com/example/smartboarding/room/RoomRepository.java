package com.example.smartboarding.room;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface RoomRepository extends MongoRepository<Room, String> {
	List<Room> findByPropertyIdAndStatusNotOrderByRoomNumberAsc(ObjectId propertyId, RoomStatus status);

	List<Room> findByPropertyIdAndStatusOrderByRoomNumberAsc(ObjectId propertyId, RoomStatus status);

	List<Room> findByPropertyIdInAndStatusNot(Collection<ObjectId> propertyIds, RoomStatus status);

	List<Room> findByPropertyIdInAndStatus(Collection<ObjectId> propertyIds, RoomStatus status);

	Optional<Room> findByIdAndPropertyId(String id, ObjectId propertyId);

	boolean existsByPropertyIdAndRoomNumberIgnoreCaseAndStatusNot(
			ObjectId propertyId, String roomNumber, RoomStatus status);

	boolean existsByPropertyIdAndRoomNumberIgnoreCaseAndStatusNotAndIdNot(
			ObjectId propertyId, String roomNumber, RoomStatus status, String id);
}
