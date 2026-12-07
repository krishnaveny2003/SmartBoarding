package com.example.smartboarding.notification;

import java.time.Instant;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "notifications")
public class NotificationRecord {
	@Id private String id;
	private ObjectId userId;
	private NotificationType type;
	private String title;
	private String message;
	private ObjectId relatedBookingId;
	private ObjectId relatedPaymentId;
	private ObjectId relatedComplaintId;
	private boolean isRead;
	private String category;
	private String link;
	private Instant createdAt;

	public String getId() { return id; } public void setId(String id) { this.id=id; }
	public ObjectId getUserId() { return userId; } public void setUserId(ObjectId userId) { this.userId=userId; }
	public NotificationType getType() { return type; } public void setType(NotificationType type) { this.type=type; }
	public String getTitle() { return title; } public void setTitle(String title) { this.title=title; }
	public String getMessage() { return message; } public void setMessage(String message) { this.message=message; }
	public ObjectId getRelatedBookingId() { return relatedBookingId; } public void setRelatedBookingId(ObjectId relatedBookingId) { this.relatedBookingId=relatedBookingId; }
	public ObjectId getRelatedPaymentId() { return relatedPaymentId; } public void setRelatedPaymentId(ObjectId relatedPaymentId) { this.relatedPaymentId=relatedPaymentId; }
	public ObjectId getRelatedComplaintId() { return relatedComplaintId; } public void setRelatedComplaintId(ObjectId relatedComplaintId) { this.relatedComplaintId=relatedComplaintId; }
	public boolean isRead() { return isRead; } public void setRead(boolean read) { isRead=read; }
	public String getCategory() { return category; } public void setCategory(String category) { this.category=category; }
	public String getLink() { return link; } public void setLink(String link) { this.link=link; }
	public Instant getCreatedAt() { return createdAt; } public void setCreatedAt(Instant createdAt) { this.createdAt=createdAt; }
}
