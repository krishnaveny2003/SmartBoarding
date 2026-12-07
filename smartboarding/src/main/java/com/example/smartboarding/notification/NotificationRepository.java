package com.example.smartboarding.notification;

import java.util.List;
import java.util.Optional;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface NotificationRepository extends MongoRepository<NotificationRecord, String> {
	List<NotificationRecord> findByUserIdOrderByCreatedAtDesc(ObjectId userId);
	List<NotificationRecord> findByUserIdAndIsReadFalseOrderByCreatedAtDesc(ObjectId userId);
	Optional<NotificationRecord> findByIdAndUserId(String id, ObjectId userId);
	boolean existsByUserIdAndTitle(ObjectId userId, String title);
}
