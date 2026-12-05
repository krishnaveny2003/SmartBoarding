package com.example.smartboarding.comparison;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "student_comparisons")
public class StudentComparison {
	@Id
	private ObjectId studentId;
	private List<ObjectId> propertyIds = new ArrayList<>();
	private Instant createdAt;
	private Instant updatedAt;

	public ObjectId getStudentId() {
		return studentId;
	}

	public void setStudentId(ObjectId studentId) {
		this.studentId = studentId;
	}

	public List<ObjectId> getPropertyIds() {
		return propertyIds;
	}

	public void setPropertyIds(List<ObjectId> propertyIds) {
		this.propertyIds = propertyIds == null ? new ArrayList<>() : new ArrayList<>(propertyIds);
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
