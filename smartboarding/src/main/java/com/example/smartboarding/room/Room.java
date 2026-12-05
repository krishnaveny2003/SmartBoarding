package com.example.smartboarding.room;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "rooms")
public class Room {
	@Id
	private String id;
	private ObjectId propertyId;
	private ObjectId ownerId;
	private String roomNumber;
	private String type;
	private int totalBeds;
	private BigDecimal pricePerBed;
	private boolean hasAttachedBath;
	private String genderRestriction;
	private List<String> facilities = new ArrayList<>();
	private String description;
	private Integer floorNumber;
	private RoomStatus status;
	private List<RoomImage> images = new ArrayList<>();
	private int reservedBeds;
	private int occupiedBeds;
	private List<BedReservation> bedReservations = new ArrayList<>();
	private Instant createdAt;
	private Instant updatedAt;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public ObjectId getPropertyId() {
		return propertyId;
	}

	public void setPropertyId(ObjectId propertyId) {
		this.propertyId = propertyId;
	}

	public ObjectId getOwnerId() {
		return ownerId;
	}

	public void setOwnerId(ObjectId ownerId) {
		this.ownerId = ownerId;
	}

	public String getRoomNumber() {
		return roomNumber;
	}

	public void setRoomNumber(String roomNumber) {
		this.roomNumber = roomNumber;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public int getTotalBeds() {
		return totalBeds;
	}

	public void setTotalBeds(int totalBeds) {
		this.totalBeds = totalBeds;
	}

	public BigDecimal getPricePerBed() {
		return pricePerBed;
	}

	public void setPricePerBed(BigDecimal pricePerBed) {
		this.pricePerBed = pricePerBed;
	}

	public boolean isHasAttachedBath() {
		return hasAttachedBath;
	}

	public void setHasAttachedBath(boolean hasAttachedBath) {
		this.hasAttachedBath = hasAttachedBath;
	}

	public String getGenderRestriction() {
		return genderRestriction;
	}

	public void setGenderRestriction(String genderRestriction) {
		this.genderRestriction = genderRestriction;
	}

	public List<String> getFacilities() {
		return facilities;
	}

	public void setFacilities(List<String> facilities) {
		this.facilities = facilities == null ? new ArrayList<>() : new ArrayList<>(facilities);
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public Integer getFloorNumber() {
		return floorNumber;
	}

	public void setFloorNumber(Integer floorNumber) {
		this.floorNumber = floorNumber;
	}

	public RoomStatus getStatus() {
		return status;
	}

	public void setStatus(RoomStatus status) {
		this.status = status;
	}

	public List<RoomImage> getImages() {
		return images;
	}

	public void setImages(List<RoomImage> images) {
		this.images = images == null ? new ArrayList<>() : new ArrayList<>(images);
	}

	public int getReservedBeds() {
		return reservedBeds;
	}

	public void setReservedBeds(int reservedBeds) {
		this.reservedBeds = reservedBeds;
	}

	public int getOccupiedBeds() {
		return occupiedBeds;
	}

	public void setOccupiedBeds(int occupiedBeds) {
		this.occupiedBeds = occupiedBeds;
	}

	public List<BedReservation> getBedReservations() {
		return bedReservations;
	}

	public void setBedReservations(List<BedReservation> bedReservations) {
		this.bedReservations = bedReservations == null ? new ArrayList<>() : new ArrayList<>(bedReservations);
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
