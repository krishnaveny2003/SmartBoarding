package com.example.smartboarding.review;

import java.time.Instant;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "reviews")
public class StudentReview {
	@Id
	private String id;
	private ObjectId bookingId;
	private ObjectId studentId;
	private ObjectId propertyId;
	private String studentName;
	private String studentAvatar;
	private int rating;
	private String title;
	private String comment;
	private Instant createdAt;
	private Instant updatedAt;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public ObjectId getBookingId() {
		return bookingId;
	}

	public void setBookingId(ObjectId bookingId) {
		this.bookingId = bookingId;
	}

	public ObjectId getStudentId() {
		return studentId;
	}

	public void setStudentId(ObjectId studentId) {
		this.studentId = studentId;
	}

	public ObjectId getPropertyId() {
		return propertyId;
	}

	public void setPropertyId(ObjectId propertyId) {
		this.propertyId = propertyId;
	}

	public String getStudentName() {
		return studentName;
	}

	public void setStudentName(String studentName) {
		this.studentName = studentName;
	}

	public String getStudentAvatar() {
		return studentAvatar;
	}

	public void setStudentAvatar(String studentAvatar) {
		this.studentAvatar = studentAvatar;
	}

	public int getRating() {
		return rating;
	}

	public void setRating(int rating) {
		this.rating = rating;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getComment() {
		return comment;
	}

	public void setComment(String comment) {
		this.comment = comment;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(Instant updatedAt) {
		this.updatedAt = updatedAt;
	}
}
