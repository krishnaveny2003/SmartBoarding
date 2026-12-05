package com.example.smartboarding.payment;

import java.util.List;
import java.util.Optional;

import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PaymentRepository extends MongoRepository<PaymentRecord, String> {
	List<PaymentRecord> findByStudentIdOrderByCreatedAtDesc(ObjectId studentId);
	List<PaymentRecord> findByOwnerIdOrderByCreatedAtDesc(ObjectId ownerId);
	Optional<PaymentRecord> findByBookingId(ObjectId bookingId);
	Optional<PaymentRecord> findFirstByBookingIdAndPaymentPurposeOrderByCreatedAtDesc(
			ObjectId bookingId, String paymentPurpose);
	Optional<PaymentRecord> findByStripeSessionId(String stripeSessionId);
	Optional<PaymentRecord> findFirstByStudentIdAndPaymentPurposeOrderByCreatedAtDesc(
			ObjectId studentId, String paymentPurpose);
	Optional<PaymentRecord> findFirstByOwnerIdAndPaymentPurposeOrderByCreatedAtDesc(
			ObjectId ownerId, String paymentPurpose);
}
