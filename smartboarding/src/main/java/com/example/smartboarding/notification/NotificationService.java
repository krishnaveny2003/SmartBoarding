package com.example.smartboarding.notification;

import java.time.Instant;
import java.util.List;

import org.bson.types.ObjectId;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.example.smartboarding.security.UserPrincipal;

@Service
public class NotificationService {
	private final NotificationRepository repository;

	public NotificationService(NotificationRepository repository) {
		this.repository = repository;
	}

	public NotificationRecord create(
			ObjectId userId,
			NotificationType type,
			String title,
			String message,
			ObjectId bookingId,
			ObjectId paymentId) {
		var record = new NotificationRecord();
		record.setUserId(userId);
		record.setType(type);
		record.setTitle(title);
		record.setMessage(message);
		record.setRelatedBookingId(bookingId);
		record.setRelatedPaymentId(paymentId);
		record.setRead(false);
		record.setCategory(type.name().startsWith("PAYMENT") ? "Payment" : "Booking");
		record.setLink(type.name().startsWith("PAYMENT")
				? "/student/payments" : "/student/bookings");
		record.setCreatedAt(Instant.now());
		return repository.save(record);
	}

	public NotificationRecord createFavorite(ObjectId ownerId, String studentName, String propertyName) {
		var record = new NotificationRecord();
		record.setUserId(ownerId);
		record.setType(NotificationType.PROPERTY_FAVORITED);
		record.setTitle("New favorite");
		record.setMessage(studentName + " liked your boarding, " + propertyName + ".");
		record.setRead(false);
		record.setCategory("Property");
		record.setLink("/owner/properties");
		record.setCreatedAt(Instant.now());
		return repository.save(record);
	}

	public NotificationRecord createComplaint(
			ObjectId recipientId,
			NotificationType type,
			String title,
			String message,
			ObjectId complaintId,
			String link) {
		var record = new NotificationRecord();
		record.setUserId(recipientId);
		record.setType(type);
		record.setTitle(title);
		record.setMessage(message);
		record.setRelatedComplaintId(complaintId);
		record.setRead(false);
		record.setCategory("Complaint");
		record.setLink(link);
		record.setCreatedAt(Instant.now());
		return repository.save(record);
	}

	public boolean hasComplaintWarning(ObjectId ownerId) {
		return repository.existsByUserIdAndTitle(ownerId, "Complaint accountability warning");
	}

	public List<NotificationRecordResponse> list(UserPrincipal principal, boolean unreadOnly) {
		var userId = requireUser(principal);
		var records = unreadOnly
				? repository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(userId)
				: repository.findByUserIdOrderByCreatedAtDesc(userId);
		return records.stream().map(this::toResponse).toList();
	}

	public void markRead(String notificationId, UserPrincipal principal) {
		var record = repository.findByIdAndUserId(notificationId, requireUser(principal))
				.orElseThrow(NotificationNotFoundException::new);
		record.setRead(true);
		repository.save(record);
	}

	public void markAllRead(UserPrincipal principal) {
		var userId = requireUser(principal);
		repository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(userId).forEach(record -> {
			record.setRead(true);
			repository.save(record);
		});
	}

	public void delete(String notificationId, UserPrincipal principal) {
		var record = repository.findByIdAndUserId(notificationId, requireUser(principal))
				.orElseThrow(NotificationNotFoundException::new);
		repository.delete(record);
	}

	private static ObjectId requireUser(UserPrincipal principal) {
		if (principal == null || !ObjectId.isValid(principal.getUser().getId())) {
			throw new AccessDeniedException("Authentication is required.");
		}
		return new ObjectId(principal.getUser().getId());
	}

	private NotificationRecordResponse toResponse(NotificationRecord record) {
		return new NotificationRecordResponse(
				record.getId(),
				record.getType() == null ? null : record.getType().name(),
				record.getTitle(),
				record.getMessage(),
				record.getRelatedBookingId() == null ? null : record.getRelatedBookingId().toHexString(),
				record.getRelatedPaymentId() == null ? null : record.getRelatedPaymentId().toHexString(),
				record.isRead(),
				record.getCategory(),
				record.getLink(),
				record.getCreatedAt());
	}
}
