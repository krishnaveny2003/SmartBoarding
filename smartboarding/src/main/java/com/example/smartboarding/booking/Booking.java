package com.example.smartboarding.booking;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "bookings")
public class Booking {
	@Id
	private String id;
	private ObjectId studentId;
	private ObjectId ownerId;
	private ObjectId propertyId;
	private ObjectId roomId;
	private String bedId;
	private Integer bedNumber;
	private BookingStatus bookingStatus = BookingStatus.PENDING;
	private PaymentStatus paymentStatus = PaymentStatus.UNPAID;
	private LocalDate requestedCheckInDate;
	private LocalDate requestedCheckOutDate;
	private Instant actualCheckInAt;
	private Instant actualCheckOutAt;
	private Instant stayCompletedAt;
	private BigDecimal totalAmount;
	private BigDecimal monthlyRent;
	private BigDecimal depositAmount;
	private Integer stayDurationMonths;
	private String paymentOption;
	private String specialNotes;
	private String rejectionReason;
	private String cancellationReason;
	private String studentName;
	private String studentEmail;
	private String studentPhone;
	private String studentUniversity;
	private String propertyName;
	private String roomNumber;
	private String roomType;
	private String ownerName;
	private String transactionId;
	private boolean holdingFeePaid;
	private String holdingFeeTransactionId;
	private Instant bookingDate;
	private Instant createdAt;
	private Instant updatedAt;
	private Instant statusChangedAt;
	private Instant reservationExpiresAt;

	public String getId() { return id; }
	public void setId(String id) { this.id = id; }
	public ObjectId getStudentId() { return studentId; }
	public void setStudentId(ObjectId studentId) { this.studentId = studentId; }
	public ObjectId getOwnerId() { return ownerId; }
	public void setOwnerId(ObjectId ownerId) { this.ownerId = ownerId; }
	public ObjectId getPropertyId() { return propertyId; }
	public void setPropertyId(ObjectId propertyId) { this.propertyId = propertyId; }
	public ObjectId getRoomId() { return roomId; }
	public void setRoomId(ObjectId roomId) { this.roomId = roomId; }
	public String getBedId() { return bedId; }
	public void setBedId(String bedId) { this.bedId = bedId; }
	public Integer getBedNumber() { return bedNumber; }
	public void setBedNumber(Integer bedNumber) { this.bedNumber = bedNumber; }
	public BookingStatus getBookingStatus() { return bookingStatus; }
	public void setBookingStatus(BookingStatus bookingStatus) { this.bookingStatus = bookingStatus; }
	public PaymentStatus getPaymentStatus() { return paymentStatus; }
	public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }
	public LocalDate getRequestedCheckInDate() { return requestedCheckInDate; }
	public void setRequestedCheckInDate(LocalDate requestedCheckInDate) { this.requestedCheckInDate = requestedCheckInDate; }
	public LocalDate getRequestedCheckOutDate() { return requestedCheckOutDate; }
	public void setRequestedCheckOutDate(LocalDate requestedCheckOutDate) { this.requestedCheckOutDate = requestedCheckOutDate; }
	public Instant getActualCheckInAt() { return actualCheckInAt; }
	public void setActualCheckInAt(Instant actualCheckInAt) { this.actualCheckInAt = actualCheckInAt; }
	public Instant getActualCheckOutAt() { return actualCheckOutAt; }
	public void setActualCheckOutAt(Instant actualCheckOutAt) { this.actualCheckOutAt = actualCheckOutAt; }
	public Instant getStayCompletedAt() { return stayCompletedAt; }
	public void setStayCompletedAt(Instant stayCompletedAt) { this.stayCompletedAt = stayCompletedAt; }
	public BigDecimal getTotalAmount() { return totalAmount; }
	public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
	public BigDecimal getMonthlyRent() { return monthlyRent; }
	public void setMonthlyRent(BigDecimal monthlyRent) { this.monthlyRent = monthlyRent; }
	public BigDecimal getDepositAmount() { return depositAmount; }
	public void setDepositAmount(BigDecimal depositAmount) { this.depositAmount = depositAmount; }
	public Integer getStayDurationMonths() { return stayDurationMonths; }
	public void setStayDurationMonths(Integer stayDurationMonths) { this.stayDurationMonths = stayDurationMonths; }
	public String getPaymentOption() { return paymentOption; }
	public void setPaymentOption(String paymentOption) { this.paymentOption = paymentOption; }
	public String getSpecialNotes() { return specialNotes; }
	public void setSpecialNotes(String specialNotes) { this.specialNotes = specialNotes; }
	public String getRejectionReason() { return rejectionReason; }
	public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }
	public String getCancellationReason() { return cancellationReason; }
	public void setCancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; }
	public String getStudentName() { return studentName; }
	public void setStudentName(String studentName) { this.studentName = studentName; }
	public String getStudentEmail() { return studentEmail; }
	public void setStudentEmail(String studentEmail) { this.studentEmail = studentEmail; }
	public String getStudentPhone() { return studentPhone; }
	public void setStudentPhone(String studentPhone) { this.studentPhone = studentPhone; }
	public String getStudentUniversity() { return studentUniversity; }
	public void setStudentUniversity(String studentUniversity) { this.studentUniversity = studentUniversity; }
	public String getPropertyName() { return propertyName; }
	public void setPropertyName(String propertyName) { this.propertyName = propertyName; }
	public String getRoomNumber() { return roomNumber; }
	public void setRoomNumber(String roomNumber) { this.roomNumber = roomNumber; }
	public String getRoomType() { return roomType; }
	public void setRoomType(String roomType) { this.roomType = roomType; }
	public String getOwnerName() { return ownerName; }
	public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
	public String getTransactionId() { return transactionId; }
	public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
	public boolean isHoldingFeePaid() { return holdingFeePaid; }
	public void setHoldingFeePaid(boolean holdingFeePaid) { this.holdingFeePaid = holdingFeePaid; }
	public String getHoldingFeeTransactionId() { return holdingFeeTransactionId; }
	public void setHoldingFeeTransactionId(String holdingFeeTransactionId) {
		this.holdingFeeTransactionId = holdingFeeTransactionId;
	}
	public Instant getBookingDate() { return bookingDate; }
	public void setBookingDate(Instant bookingDate) { this.bookingDate = bookingDate; }
	public Instant getCreatedAt() { return createdAt; }
	public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
	public Instant getStatusChangedAt() { return statusChangedAt; }
	public void setStatusChangedAt(Instant statusChangedAt) { this.statusChangedAt = statusChangedAt; }
	public Instant getReservationExpiresAt() { return reservationExpiresAt; }
	public void setReservationExpiresAt(Instant reservationExpiresAt) {
		this.reservationExpiresAt = reservationExpiresAt;
	}
}
