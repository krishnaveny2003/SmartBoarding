package com.example.smartboarding.ai;

import java.time.Instant;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "chat_messages")
public class AiMessage {
	@Id private String id;
	private String conversationId;
	private ObjectId studentId;
	private String role;
	private String content;
	private Instant timestamp;

	public AiMessage() {}
	public AiMessage(String role, String content, Instant timestamp) {
		this.role = role;
		this.content = content;
		this.timestamp = timestamp;
	}
	public String getId() { return id; } public void setId(String id) { this.id = id; }
	public String getConversationId() { return conversationId; } public void setConversationId(String conversationId) { this.conversationId = conversationId; }
	public ObjectId getStudentId() { return studentId; } public void setStudentId(ObjectId studentId) { this.studentId = studentId; }
	public String getRole() { return role; } public void setRole(String role) { this.role = role; }
	public String getContent() { return content; } public void setContent(String content) { this.content = content; }
	public Instant getTimestamp() { return timestamp; } public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
}
