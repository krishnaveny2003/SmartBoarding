package com.example.smartboarding.payment;

import java.math.BigDecimal;
import java.time.Instant;

import org.bson.types.ObjectId;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "payments")
public class PaymentRecord {
	@Id private String id;
	private ObjectId bookingId;
	private ObjectId studentId;
	private ObjectId propertyId;
	private ObjectId ownerId;
	private BigDecimal amount;
	private String currency = "LKR";
	private PaymentStatus paymentStatus = PaymentStatus.PENDING;
	private String stripeSessionId;
	private String stripeAttemptId;
	private String stripePaymentIntentId;
	private String receiptNumber;
	private String transactionRef;
	private String paymentPurpose;
	private String paymentMethod;
	private Instant paidAt;
	private Instant createdAt;
	private Instant updatedAt;
	private String studentName;
	private String propertyName;
	private String roomNumber;
	private String ownerName;
	private String slipUrl;
	private String checkoutUrl;

	public String getId() { return id; } public void setId(String id) { this.id=id; }
	public ObjectId getBookingId() { return bookingId; } public void setBookingId(ObjectId bookingId) { this.bookingId=bookingId; }
	public ObjectId getStudentId() { return studentId; } public void setStudentId(ObjectId studentId) { this.studentId=studentId; }
	public ObjectId getPropertyId() { return propertyId; } public void setPropertyId(ObjectId propertyId) { this.propertyId=propertyId; }
	public ObjectId getOwnerId() { return ownerId; } public void setOwnerId(ObjectId ownerId) { this.ownerId=ownerId; }
	public BigDecimal getAmount() { return amount; } public void setAmount(BigDecimal amount) { this.amount=amount; }
	public String getCurrency() { return currency; } public void setCurrency(String currency) { this.currency=currency; }
	public PaymentStatus getPaymentStatus() { return paymentStatus; } public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus=paymentStatus; }
	public String getStripeSessionId() { return stripeSessionId; } public void setStripeSessionId(String stripeSessionId) { this.stripeSessionId=stripeSessionId; }
	public String getStripeAttemptId() { return stripeAttemptId; } public void setStripeAttemptId(String stripeAttemptId) { this.stripeAttemptId=stripeAttemptId; }
	public String getStripePaymentIntentId() { return stripePaymentIntentId; } public void setStripePaymentIntentId(String stripePaymentIntentId) { this.stripePaymentIntentId=stripePaymentIntentId; }
	public String getReceiptNumber() { return receiptNumber; } public void setReceiptNumber(String receiptNumber) { this.receiptNumber=receiptNumber; }
	public String getTransactionRef() { return transactionRef; } public void setTransactionRef(String transactionRef) { this.transactionRef=transactionRef; }
	public String getPaymentPurpose() { return paymentPurpose; } public void setPaymentPurpose(String paymentPurpose) { this.paymentPurpose=paymentPurpose; }
	public String getPaymentMethod() { return paymentMethod; } public void setPaymentMethod(String paymentMethod) { this.paymentMethod=paymentMethod; }
	public Instant getPaidAt() { return paidAt; } public void setPaidAt(Instant paidAt) { this.paidAt=paidAt; }
	public Instant getCreatedAt() { return createdAt; } public void setCreatedAt(Instant createdAt) { this.createdAt=createdAt; }
	public Instant getUpdatedAt() { return updatedAt; } public void setUpdatedAt(Instant updatedAt) { this.updatedAt=updatedAt; }
	public String getStudentName() { return studentName; } public void setStudentName(String studentName) { this.studentName=studentName; }
	public String getPropertyName() { return propertyName; } public void setPropertyName(String propertyName) { this.propertyName=propertyName; }
	public String getRoomNumber() { return roomNumber; } public void setRoomNumber(String roomNumber) { this.roomNumber=roomNumber; }
	public String getOwnerName() { return ownerName; } public void setOwnerName(String ownerName) { this.ownerName=ownerName; }
	public String getSlipUrl() { return slipUrl; } public void setSlipUrl(String slipUrl) { this.slipUrl=slipUrl; }
	public String getCheckoutUrl() { return checkoutUrl; } public void setCheckoutUrl(String checkoutUrl) { this.checkoutUrl=checkoutUrl; }
}
