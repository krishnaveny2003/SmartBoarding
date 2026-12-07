package com.example.smartboarding.complaint;

import java.time.Instant;

public class ComplaintEvidence {
	private String objectPath;
	private String contentType;
	private String uploadedByRole;
	private Instant uploadedAt;

	public ComplaintEvidence() {}

	public ComplaintEvidence(String objectPath, String contentType, String uploadedByRole, Instant uploadedAt) {
		this.objectPath = objectPath;
		this.contentType = contentType;
		this.uploadedByRole = uploadedByRole;
		this.uploadedAt = uploadedAt;
	}

	public String getObjectPath() { return objectPath; }
	public void setObjectPath(String objectPath) { this.objectPath = objectPath; }
	public String getContentType() { return contentType; }
	public void setContentType(String contentType) { this.contentType = contentType; }
	public String getUploadedByRole() { return uploadedByRole; }
	public void setUploadedByRole(String uploadedByRole) { this.uploadedByRole = uploadedByRole; }
	public Instant getUploadedAt() { return uploadedAt; }
	public void setUploadedAt(Instant uploadedAt) { this.uploadedAt = uploadedAt; }
}
