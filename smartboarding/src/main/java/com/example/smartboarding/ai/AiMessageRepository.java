package com.example.smartboarding.ai;

import java.util.List;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AiMessageRepository extends MongoRepository<AiMessage, String> {
	List<AiMessage> findByConversationIdAndStudentIdOrderByTimestampAsc(String conversationId, ObjectId studentId);
	void deleteByConversationIdAndStudentId(String conversationId, ObjectId studentId);
}
