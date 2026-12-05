package com.example.smartboarding.verification;

import java.time.Instant;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "verification_requests")
@CompoundIndex(name = "owner_submission_desc", def = "{'ownerId': 1, 'submittedAt': -1}")
public class VerificationRequest {
	@Id
	private String id;
	private ObjectId ownerId;
	private ObjectId propertyId;
	private String electricityBillNumber;
	private String electricityBillImageUrl;
	private String nicImageUrl;
	private String houseDeedImageUrl;
	private String submittedAddress;
	private VerificationRequestStatus status;
	private String adminRemarks;
	private ObjectId reviewedBy;
	private Instant submittedAt;
	private Instant reviewedAt;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public ObjectId getOwnerId() {
		return ownerId;
	}

	public void setOwnerId(ObjectId ownerId) {
		this.ownerId = ownerId;
	}

	public ObjectId getPropertyId() {
		return propertyId;
	}

	public void setPropertyId(ObjectId propertyId) {
		this.propertyId = propertyId;
	}

	public String getElectricityBillNumber() {
		return electricityBillNumber;
	}

	public void setElectricityBillNumber(String electricityBillNumber) {
		this.electricityBillNumber = electricityBillNumber;
	}

	public String getElectricityBillImageUrl() {
		return electricityBillImageUrl;
	}

	public void setElectricityBillImageUrl(String electricityBillImageUrl) {
		this.electricityBillImageUrl = electricityBillImageUrl;
	}

	public String getNicImageUrl() {
		return nicImageUrl;
	}

	public void setNicImageUrl(String nicImageUrl) {
		this.nicImageUrl = nicImageUrl;
	}

	public String getHouseDeedImageUrl() {
		return houseDeedImageUrl;
	}

	public void setHouseDeedImageUrl(String houseDeedImageUrl) {
		this.houseDeedImageUrl = houseDeedImageUrl;
	}

	public String getSubmittedAddress() {
		return submittedAddress;
	}

	public void setSubmittedAddress(String submittedAddress) {
		this.submittedAddress = submittedAddress;
	}

	public VerificationRequestStatus getStatus() {
		return status;
	}

	public void setStatus(VerificationRequestStatus status) {
		this.status = status;
	}

	public String getAdminRemarks() {
		return adminRemarks;
	}

	public void setAdminRemarks(String adminRemarks) {
		this.adminRemarks = adminRemarks;
	}

	public ObjectId getReviewedBy() {
		return reviewedBy;
	}

	public void setReviewedBy(ObjectId reviewedBy) {
		this.reviewedBy = reviewedBy;
	}

	public Instant getSubmittedAt() {
		return submittedAt;
	}

	public void setSubmittedAt(Instant submittedAt) {
		this.submittedAt = submittedAt;
	}

	public Instant getReviewedAt() {
		return reviewedAt;
	}

	public void setReviewedAt(Instant reviewedAt) {
		this.reviewedAt = reviewedAt;
	}
}
