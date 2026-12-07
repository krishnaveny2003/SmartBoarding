package com.example.smartboarding.owner;

import java.time.Instant;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "owners")
public class OwnerProfile {
	@Id
	private String id;
	private ObjectId userId;
	private ObjectId propertyId;
	private String fullName;
	private String email;
	private String phone;
	private String profileImageUrl;
	private String nicNumber;
	private String address;
	private String registrationPropertyName;
	private String registrationPropertyType;
	private String registrationPropertyGender;
	private String registrationPropertyAddress;
	private String registrationPropertyBuildingNumber;
	private String registrationPropertyStreetName;
	private String registrationPropertyArea;
	private Double registrationPropertyLatitude;
	private Double registrationPropertyLongitude;
	private OwnerVerificationStatus verificationStatus;
	private ObjectId verifiedBy;
	private Instant verifiedAt;
	private Instant createdAt;
	private Instant updatedAt;
	private Instant complaintWarningAt;
	private String complaintWarningReason;
	private String complaintWarningExplanation;
	private Instant complaintWarningExplanationAt;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public ObjectId getUserId() {
		return userId;
	}

	public void setUserId(ObjectId userId) {
		this.userId = userId;
	}

	public ObjectId getPropertyId() {
		return propertyId;
	}

	public void setPropertyId(ObjectId propertyId) {
		this.propertyId = propertyId;
	}

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public String getProfileImageUrl() {
		return profileImageUrl;
	}

	public void setProfileImageUrl(String profileImageUrl) {
		this.profileImageUrl = profileImageUrl;
	}

	public String getNicNumber() {
		return nicNumber;
	}

	public void setNicNumber(String nicNumber) {
		this.nicNumber = nicNumber;
	}

	public String getAddress() {
		return address;
	}

	public void setAddress(String address) {
		this.address = address;
	}

	public String getRegistrationPropertyName() {
		return registrationPropertyName;
	}

	public void setRegistrationPropertyName(String registrationPropertyName) {
		this.registrationPropertyName = registrationPropertyName;
	}

	public String getRegistrationPropertyType() {
		return registrationPropertyType;
	}

	public void setRegistrationPropertyType(String registrationPropertyType) {
		this.registrationPropertyType = registrationPropertyType;
	}

	public String getRegistrationPropertyGender() {
		return registrationPropertyGender;
	}

	public void setRegistrationPropertyGender(String registrationPropertyGender) {
		this.registrationPropertyGender = registrationPropertyGender;
	}

	public String getRegistrationPropertyAddress() {
		return registrationPropertyAddress;
	}

	public void setRegistrationPropertyAddress(String registrationPropertyAddress) {
		this.registrationPropertyAddress = registrationPropertyAddress;
	}

	public String getRegistrationPropertyBuildingNumber() {
		return registrationPropertyBuildingNumber;
	}

	public void setRegistrationPropertyBuildingNumber(String registrationPropertyBuildingNumber) {
		this.registrationPropertyBuildingNumber = registrationPropertyBuildingNumber;
	}

	public String getRegistrationPropertyStreetName() {
		return registrationPropertyStreetName;
	}

	public void setRegistrationPropertyStreetName(String registrationPropertyStreetName) {
		this.registrationPropertyStreetName = registrationPropertyStreetName;
	}

	public String getRegistrationPropertyArea() {
		return registrationPropertyArea;
	}

	public void setRegistrationPropertyArea(String registrationPropertyArea) {
		this.registrationPropertyArea = registrationPropertyArea;
	}

	public Double getRegistrationPropertyLatitude() {
		return registrationPropertyLatitude;
	}

	public void setRegistrationPropertyLatitude(Double registrationPropertyLatitude) {
		this.registrationPropertyLatitude = registrationPropertyLatitude;
	}

	public Double getRegistrationPropertyLongitude() {
		return registrationPropertyLongitude;
	}

	public void setRegistrationPropertyLongitude(Double registrationPropertyLongitude) {
		this.registrationPropertyLongitude = registrationPropertyLongitude;
	}

	public OwnerVerificationStatus getVerificationStatus() {
		return verificationStatus;
	}

	public void setVerificationStatus(OwnerVerificationStatus verificationStatus) {
		this.verificationStatus = verificationStatus;
	}

	public ObjectId getVerifiedBy() {
		return verifiedBy;
	}

	public void setVerifiedBy(ObjectId verifiedBy) {
		this.verifiedBy = verifiedBy;
	}

	public Instant getVerifiedAt() {
		return verifiedAt;
	}

	public void setVerifiedAt(Instant verifiedAt) {
		this.verifiedAt = verifiedAt;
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
	public Instant getComplaintWarningAt() { return complaintWarningAt; }
	public void setComplaintWarningAt(Instant complaintWarningAt) { this.complaintWarningAt = complaintWarningAt; }
	public String getComplaintWarningReason() { return complaintWarningReason; }
	public void setComplaintWarningReason(String complaintWarningReason) { this.complaintWarningReason = complaintWarningReason; }
	public String getComplaintWarningExplanation() { return complaintWarningExplanation; }
	public void setComplaintWarningExplanation(String complaintWarningExplanation) { this.complaintWarningExplanation = complaintWarningExplanation; }
	public Instant getComplaintWarningExplanationAt() { return complaintWarningExplanationAt; }
	public void setComplaintWarningExplanationAt(Instant complaintWarningExplanationAt) { this.complaintWarningExplanationAt = complaintWarningExplanationAt; }
}
