package com.example.smartboarding.complaint;

import java.time.Instant;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "complaints")
public class StudentComplaint {
	@Id
	private String id;
	private String complaintNumber;
	private ObjectId studentId;
	private ObjectId propertyId;
	private ObjectId ownerId;
	private String submittedBy;
	private String studentEmail;
	private String targetType;
	private String targetName;
	private String ownerName;
	private ComplaintCategory category;
	private String categoryDisplay;
	private String title;
	private String description;
	private ComplaintStatus status = ComplaintStatus.SUBMITTED;
	private String resolutionNotes;
	private String resolvedBy;
	private Instant submittedAt;
	private Instant createdAt;
	private Instant updatedAt;
	private Instant resolvedAt;

	public String getId() { return id; }
	public void setId(String id) { this.id = id; }
	public String getComplaintNumber() { return complaintNumber; }
	public void setComplaintNumber(String complaintNumber) { this.complaintNumber = complaintNumber; }
	public ObjectId getStudentId() { return studentId; }
	public void setStudentId(ObjectId studentId) { this.studentId = studentId; }
	public ObjectId getPropertyId() { return propertyId; }
	public void setPropertyId(ObjectId propertyId) { this.propertyId = propertyId; }
	public ObjectId getOwnerId() { return ownerId; }
	public void setOwnerId(ObjectId ownerId) { this.ownerId = ownerId; }
	public String getSubmittedBy() { return submittedBy; }
	public void setSubmittedBy(String submittedBy) { this.submittedBy = submittedBy; }
	public String getStudentEmail() { return studentEmail; }
	public void setStudentEmail(String studentEmail) { this.studentEmail = studentEmail; }
	public String getTargetType() { return targetType; }
	public void setTargetType(String targetType) { this.targetType = targetType; }
	public String getTargetName() { return targetName; }
	public void setTargetName(String targetName) { this.targetName = targetName; }
	public String getOwnerName() { return ownerName; }
	public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
	public ComplaintCategory getCategory() { return category; }
	public void setCategory(ComplaintCategory category) { this.category = category; }
	public String getCategoryDisplay() { return categoryDisplay; }
	public void setCategoryDisplay(String categoryDisplay) { this.categoryDisplay = categoryDisplay; }
	public String getTitle() { return title; }
	public void setTitle(String title) { this.title = title; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public ComplaintStatus getStatus() { return status; }
	public void setStatus(ComplaintStatus status) { this.status = status; }
	public String getResolutionNotes() { return resolutionNotes; }
	public void setResolutionNotes(String resolutionNotes) { this.resolutionNotes = resolutionNotes; }
	public String getResolvedBy() { return resolvedBy; }
	public void setResolvedBy(String resolvedBy) { this.resolvedBy = resolvedBy; }
	public Instant getSubmittedAt() { return submittedAt; }
	public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
	public Instant getCreatedAt() { return createdAt; }
	public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
	public Instant getResolvedAt() { return resolvedAt; }
	public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
}
