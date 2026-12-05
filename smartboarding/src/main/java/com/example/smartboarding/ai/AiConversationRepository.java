package com.example.smartboarding.ai;

import java.util.List;
import java.util.Optional;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AiConversationRepository extends MongoRepository<AiConversation, String> {
	List<AiConversation> findByStudentIdOrderByUpdatedAtDesc(ObjectId studentId);
	Optional<AiConversation> findByIdAndStudentId(String id, ObjectId studentId);
}
