package com.example.smartboarding.property;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "properties")
public class Property {
	@Id
	private String id;
	private ObjectId ownerId;
	private String propertyName;
	private String propertyType;
	private String description;
	private String address;
	private String buildingNumber;
	private String streetName;
	private String area;
	private String city;
	private String presetReferenceName;
	private String nearestUniversity;
	private GenderPreference genderType;
	private BigDecimal monthlyRent;
	private BigDecimal depositAmount;
	private Double distanceKm;
	private String distanceDisplay;
	private String distanceCalculationType;
	private Double latitude;
	private Double longitude;
	private List<String> amenities = new ArrayList<>();
	private Double rating;
	private int reviewCount;
	private PropertyStatus status;
	private PropertyModerationStatus moderationStatus;
	private String moderationReason;
	private ObjectId moderationReviewedBy;
	private Instant moderationReviewedAt;
	private Instant createdAt;
	private Instant updatedAt;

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

	public String getPropertyName() {
		return propertyName;
	}

	public void setPropertyName(String propertyName) {
		this.propertyName = propertyName;
	}

	public String getPropertyType() {
		return propertyType;
	}

	public void setPropertyType(String propertyType) {
		this.propertyType = propertyType;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public String getAddress() {
		return address;
	}

	public void setAddress(String address) {
		this.address = address;
	}

	public String getBuildingNumber() {
		return buildingNumber;
	}

	public void setBuildingNumber(String buildingNumber) {
		this.buildingNumber = buildingNumber;
	}

	public String getStreetName() {
		return streetName;
	}

	public void setStreetName(String streetName) {
		this.streetName = streetName;
	}

	public String getArea() {
		return area;
	}

	public void setArea(String area) {
		this.area = area;
	}

	public String getCity() {
		return city;
	}

	public void setCity(String city) {
		this.city = city;
	}

	public String getPresetReferenceName() {
		return presetReferenceName;
	}

	public void setPresetReferenceName(String presetReferenceName) {
		this.presetReferenceName = presetReferenceName;
	}

	public String getNearestUniversity() {
		return nearestUniversity;
	}

	public void setNearestUniversity(String nearestUniversity) {
		this.nearestUniversity = nearestUniversity;
	}

	public GenderPreference getGenderType() {
		return genderType;
	}

	public void setGenderType(GenderPreference genderType) {
		this.genderType = genderType;
	}

	public BigDecimal getMonthlyRent() {
		return monthlyRent;
	}

	public void setMonthlyRent(BigDecimal monthlyRent) {
		this.monthlyRent = monthlyRent;
	}

	public BigDecimal getDepositAmount() {
		return depositAmount;
	}

	public void setDepositAmount(BigDecimal depositAmount) {
		this.depositAmount = depositAmount;
	}

	public Double getDistanceKm() {
		return distanceKm;
	}

	public void setDistanceKm(Double distanceKm) {
		this.distanceKm = distanceKm;
	}

	public String getDistanceDisplay() {
		return distanceDisplay;
	}

	public void setDistanceDisplay(String distanceDisplay) {
		this.distanceDisplay = distanceDisplay;
	}

	public String getDistanceCalculationType() {
		return distanceCalculationType;
	}

	public void setDistanceCalculationType(String distanceCalculationType) {
		this.distanceCalculationType = distanceCalculationType;
	}

	public Double getLatitude() {
		return latitude;
	}

	public void setLatitude(Double latitude) {
		this.latitude = latitude;
	}

	public Double getLongitude() {
		return longitude;
	}

	public void setLongitude(Double longitude) {
		this.longitude = longitude;
	}

	public List<String> getAmenities() {
		return amenities;
	}

	public void setAmenities(List<String> amenities) {
		this.amenities = amenities == null ? new ArrayList<>() : new ArrayList<>(amenities);
	}

	public Double getRating() {
		return rating;
	}

	public void setRating(Double rating) {
		this.rating = rating;
	}

	public int getReviewCount() {
		return reviewCount;
	}

	public void setReviewCount(int reviewCount) {
		this.reviewCount = reviewCount;
	}

	public PropertyStatus getStatus() {
		return status;
	}

	public void setStatus(PropertyStatus status) {
		this.status = status;
	}

	public PropertyModerationStatus getModerationStatus() {
		return moderationStatus;
	}

	public void setModerationStatus(PropertyModerationStatus moderationStatus) {
		this.moderationStatus = moderationStatus;
	}

	public PropertyModerationStatus getEffectiveModerationStatus() {
		if (moderationStatus != null) {
			return moderationStatus;
		}
		return PropertyModerationStatus.APPROVED;
	}

	public String getModerationReason() {
		return moderationReason;
	}

	public void setModerationReason(String moderationReason) {
		this.moderationReason = moderationReason;
	}

	public ObjectId getModerationReviewedBy() {
		return moderationReviewedBy;
	}

	public void setModerationReviewedBy(ObjectId moderationReviewedBy) {
		this.moderationReviewedBy = moderationReviewedBy;
	}

	public Instant getModerationReviewedAt() {
		return moderationReviewedAt;
	}

	public void setModerationReviewedAt(Instant moderationReviewedAt) {
		this.moderationReviewedAt = moderationReviewedAt;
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
