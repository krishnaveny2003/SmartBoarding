package com.example.smartboarding.ai;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "chat_sessions")
public class AiConversation {
	static final int CHAT_HISTORY_TTL_SECONDS = 7776000;

	@Id private String id;
	private ObjectId studentId;
	private String title;
	private List<AiMessage> messages = new ArrayList<>();
	private Instant createdAt;
	private Instant updatedAt;

	public String getId() { return id; } public void setId(String id) { this.id=id; }
	public ObjectId getStudentId() { return studentId; } public void setStudentId(ObjectId studentId) { this.studentId=studentId; }
	public String getTitle() { return title; } public void setTitle(String title) { this.title=title; }
	public List<AiMessage> getMessages() { return messages; } public void setMessages(List<AiMessage> messages) { this.messages=messages==null?new ArrayList<>():messages; }
	public Instant getCreatedAt() { return createdAt; } public void setCreatedAt(Instant createdAt) { this.createdAt=createdAt; }
	public Instant getUpdatedAt() { return updatedAt; } public void setUpdatedAt(Instant updatedAt) { this.updatedAt=updatedAt; }
}
