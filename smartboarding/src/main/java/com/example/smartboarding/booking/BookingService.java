package com.example.smartboarding.booking;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.Duration;
import java.util.List;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Scheduled;

import com.example.smartboarding.booking.dto.BookingResponse;
import com.example.smartboarding.booking.dto.CancelBookingRequest;
import com.example.smartboarding.booking.dto.CreateBookingRequest;
import com.example.smartboarding.booking.dto.RejectBookingRequest;
import com.example.smartboarding.notification.NotificationService;
import com.example.smartboarding.notification.NotificationType;
import com.example.smartboarding.owner.OwnerProfileRepository;
import com.example.smartboarding.owner.OwnerVerificationStatus;
import com.example.smartboarding.property.GenderPreference;
import com.example.smartboarding.property.PropertyStatus;
import com.example.smartboarding.room.BookingOccupancyService;
import com.example.smartboarding.room.BedReservationService;
import com.example.smartboarding.room.Room;
import com.example.smartboarding.room.RoomRepository;
import com.example.smartboarding.room.RoomStatus;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;

@Service
public class BookingService {
	private final BookingRepository bookingRepository;
	private final RoomRepository roomRepository;
	private final PropertyStatusResolver propertyStatusResolver;
	private final BookingOccupancyService occupancyService;
	private final BedReservationService bedReservationService;
	private final MongoTemplate mongoTemplate;
	private final UserRepository userRepository;
	private final NotificationService notificationService;

	public BookingService(
			BookingRepository bookingRepository,
			RoomRepository roomRepository,
			MongoTemplate mongoTemplate,
			BookingOccupancyService occupancyService,
			UserRepository userRepository,
			OwnerProfileRepository ownerProfileRepository,
			NotificationService notificationService,
			BedReservationService bedReservationService) {
		this.bookingRepository = bookingRepository;
		this.roomRepository = roomRepository;
		this.mongoTemplate = mongoTemplate;
		this.propertyStatusResolver = new PropertyStatusResolver(
				mongoTemplate, ownerProfileRepository, userRepository);
		this.occupancyService = occupancyService;
		this.bedReservationService = bedReservationService;
		this.userRepository = userRepository;
		this.notificationService = notificationService;
	}

	public BookingResponse create(CreateBookingRequest request, UserPrincipal principal) {
		var studentId = requireRole(principal, UserRole.STUDENT);
		validateDateRange(request.moveInDate(), request.stayDurationMonths());

		var propertyId = parseObjectId(request.propertyId(), "property");
		var roomId = parseObjectId(request.roomId(), "room");
		var bookingId = new ObjectId();
		var property = propertyStatusResolver.requirePublicProperty(propertyId);
		var student = userRepository.findById(studentId.toHexString())
				.filter(user -> user.getRole() == UserRole.STUDENT)
				.orElseThrow(() -> new BookingException("The authenticated student profile is unavailable."));
		if (student.getGender() == null) {
			throw new BookingException("Add your gender to your student profile before booking.");
		}
		if (!property.genderType.isCompatibleWith(student.getGender())) {
			throw new BookingException("This boarding is not available for your gender.");
		}
		var room = roomRepository.findById(roomId.toHexString()).orElse(null);
		if (room == null || room.getStatus() == RoomStatus.DELETED
				|| room.getStatus() == RoomStatus.INACTIVE
				|| !room.getPropertyId().equals(propertyId)
				|| !room.getOwnerId().equals(property.ownerId)) {
			throw new BookingException("The selected room is not available.");
		}
		var now = Instant.now();
		var checkOutDate = request.moveInDate().plusMonths(request.stayDurationMonths());
		var bedNumber = BedReservationService.bedNumber(
				room.getId(), request.bedId(), room.getTotalBeds());
		var legacyBookings = occupancyService.countActiveUnassignedBookings(List.of(roomId))
				.getOrDefault(roomId, 0L);
		if (bedNumber <= legacyBookings) {
			throw new BookingException("The selected bed is already reserved.");
		}
		var monthlyRent = room.getPricePerBed();
		if (monthlyRent == null) {
			monthlyRent = property.monthlyRent;
		}
		if (monthlyRent == null || monthlyRent.compareTo(BigDecimal.ZERO) <= 0) {
			throw new BookingException("Room pricing is unavailable.");
		}
		var deposit = property.depositAmount == null ? BigDecimal.ZERO : property.depositAmount;
		var total = monthlyRent.add(deposit);
		var reservationExpiresAt = now.plus(Duration.ofHours(23));
		if (!bedReservationService.reserve(
				roomId, request.bedId(), bedNumber, bookingId.toHexString(),
				request.moveInDate(), checkOutDate, reservationExpiresAt)) {
			throw new BookingException("The selected bed has already been reserved for these dates.");
		}
		var booking = new Booking();
		booking.setId(bookingId.toHexString());
		booking.setStudentId(studentId);
		booking.setOwnerId(property.ownerId);
		booking.setPropertyId(propertyId);
		booking.setRoomId(roomId);
		booking.setBedId(request.bedId());
		booking.setBedNumber(bedNumber);
		booking.setBookingStatus(BookingStatus.PENDING);
		booking.setPaymentStatus(PaymentStatus.UNPAID);
		booking.setRequestedCheckInDate(request.moveInDate());
		booking.setRequestedCheckOutDate(checkOutDate);
		booking.setReservationExpiresAt(reservationExpiresAt);
		booking.setTotalAmount(total);
		booking.setMonthlyRent(monthlyRent);
		booking.setDepositAmount(deposit);
		booking.setStayDurationMonths(request.stayDurationMonths());
		booking.setPaymentOption(normalizePaymentOption(request.paymentOption()));
		booking.setSpecialNotes(cleanOptional(request.specialNotes()));
		booking.setStudentName(student.getFullName());
		booking.setStudentEmail(student.getEmail());
		booking.setStudentPhone(student.getPhone());
		booking.setStudentUniversity(student.getUniversityName());
		booking.setPropertyName(property.name);
		booking.setRoomNumber(room.getRoomNumber());
		booking.setRoomType(room.getType());
		booking.setOwnerName(property.ownerName);
		booking.setBookingDate(now);
		booking.setCreatedAt(now);
		booking.setUpdatedAt(now);
		booking.setStatusChangedAt(now);
		try {
			var saved = bookingRepository.save(booking);
			return toResponse(saved);
		} catch (RuntimeException exception) {
			bedReservationService.release(room.getId(), bookingId.toHexString());
			throw exception;
		}
	}

	public List<BookingResponse> listForCurrentUser(UserPrincipal principal) {
		if (principal == null) throw new AccessDeniedException("Authentication is required.");
		if (principal.getRole() == UserRole.STUDENT) {
			var studentId = requireRole(principal, UserRole.STUDENT);
			return bookingRepository.findByStudentIdOrderByCreatedAtDesc(studentId).stream()
					.map(this::toResponse).toList();
		}
		if (principal.getRole() == UserRole.OWNER) {
			var ownerId = requireRole(principal, UserRole.OWNER);
			return bookingRepository.findByOwnerIdOrderByCreatedAtDesc(ownerId).stream()
					.map(this::toResponse).toList();
		}
		if (principal.getRole() == UserRole.ADMIN) {
			return bookingRepository.findAll().stream()
					.sorted((left, right) -> right.getCreatedAt().compareTo(left.getCreatedAt()))
					.map(this::toResponse).toList();
		}
		throw new AccessDeniedException("You cannot view bookings.");
	}

	public BookingResponse get(String bookingId, UserPrincipal principal) {
		var booking = findBooking(bookingId);
		authorizeRead(booking, principal);
		return toResponse(booking);
	}

	public List<BookingResponse> ownerHistory(UserPrincipal principal) {
		var ownerId = requireRole(principal, UserRole.OWNER);
		return bookingRepository.findByOwnerIdOrderByCreatedAtDesc(ownerId).stream()
				.filter(Booking::isHoldingFeePaid)
				.map(this::toResponse).toList();
	}

	public BookingResponse accept(String bookingId, UserPrincipal principal) {
		var ownerId = requireRole(principal, UserRole.OWNER);
		var booking = findOwnedBooking(bookingId, ownerId);
		requireStatus(booking, BookingStatus.PENDING);
		if (!booking.isHoldingFeePaid()) {
			throw new BookingException("The student must pay the booking holding fee before acceptance.");
		}
		var room = roomRepository.findById(booking.getRoomId().toHexString()).orElse(null);
		if (room == null || room.getStatus() != RoomStatus.ACTIVE) {
			throw new BookingException("The room is no longer available.");
		}
		booking.setBookingStatus(BookingStatus.CONFIRMED);
		booking.setReservationExpiresAt(null);
		var saved = saveStatus(booking);
		notificationService.create(
				booking.getStudentId(),
				NotificationType.BOOKING_CONFIRMED,
				"Booking confirmed",
				"Your booking for " + booking.getPropertyName() + " was confirmed.",
				new ObjectId(saved.getId()),
				null);
		return toResponse(saved);
	}

	public BookingResponse reject(String bookingId, RejectBookingRequest request, UserPrincipal principal) {
		var ownerId = requireRole(principal, UserRole.OWNER);
		var booking = findOwnedBooking(bookingId, ownerId);
		requireStatus(booking, BookingStatus.PENDING);
		releaseReservation(booking);
		booking.setBookingStatus(BookingStatus.REJECTED);
		booking.setReservationExpiresAt(null);
		booking.setRejectionReason(request.reason().trim());
		var saved = saveStatus(booking);
		notificationService.create(
				booking.getStudentId(),
				NotificationType.BOOKING_REJECTED,
				"Booking rejected",
				"Your booking for " + booking.getPropertyName() + " was rejected.",
				new ObjectId(saved.getId()),
				null);
		return toResponse(saved);
	}

	public BookingResponse confirm(String bookingId, UserPrincipal principal) {
		var ownerId = requireRole(principal, UserRole.OWNER);
		var booking = findOwnedBooking(bookingId, ownerId);
		requireStatus(booking, BookingStatus.CONFIRMED);
		if (booking.getPaymentStatus() != PaymentStatus.PAID) {
			throw new BookingException("Payment must be completed before confirmation.");
		}
		return toResponse(saveStatus(booking));
	}

	public BookingResponse checkIn(String bookingId, UserPrincipal principal) {
		var ownerId = requireRole(principal, UserRole.OWNER);
		var booking = findOwnedBooking(bookingId, ownerId);
		requireStatus(booking, BookingStatus.CONFIRMED);
		booking.setBookingStatus(BookingStatus.CHECKED_IN);
		booking.setActualCheckInAt(Instant.now());
		return toResponse(saveStatus(booking));
	}

	public BookingResponse complete(String bookingId, UserPrincipal principal) {
		var ownerId = requireRole(principal, UserRole.OWNER);
		var booking = findOwnedBooking(bookingId, ownerId);
		requireStatus(booking, BookingStatus.CHECKED_IN);
		releaseReservation(booking);
		var now = Instant.now();
		booking.setBookingStatus(BookingStatus.COMPLETED);
		booking.setActualCheckOutAt(now);
		booking.setStayCompletedAt(now);
		return toResponse(saveStatus(booking));
	}

	public BookingResponse cancel(String bookingId, CancelBookingRequest request, UserPrincipal principal) {
		var booking = findBooking(bookingId);
		if (principal.getRole() == UserRole.STUDENT) {
			var studentId = requireRole(principal, UserRole.STUDENT);
			if (!studentId.equals(booking.getStudentId())) throw new BookingNotFoundException();
		} else if (principal.getRole() == UserRole.OWNER) {
			var ownerId = requireRole(principal, UserRole.OWNER);
			if (!ownerId.equals(booking.getOwnerId())) throw new BookingNotFoundException();
		} else {
			throw new AccessDeniedException("You cannot cancel this booking.");
		}
		if (booking.getBookingStatus() == BookingStatus.COMPLETED
				|| booking.getBookingStatus() == BookingStatus.CANCELLED) {
			throw new BookingException("This booking cannot be cancelled.");
		}
		releaseReservation(booking);
		booking.setBookingStatus(BookingStatus.CANCELLED);
		booking.setReservationExpiresAt(null);
		booking.setCancellationReason(request == null || request.reason() == null
				? null : request.reason().trim());
		var saved = saveStatus(booking);
		notificationService.create(
				booking.getStudentId(),
				NotificationType.BOOKING_CANCELLED,
				"Booking cancelled",
				"Your booking for " + booking.getPropertyName() + " was cancelled.",
				new ObjectId(saved.getId()),
				null);
		return toResponse(saved);
	}

	private void releaseReservation(Booking booking) {
		if (booking.getRoomId() != null && booking.getId() != null) {
			bedReservationService.release(booking.getRoomId().toHexString(), booking.getId());
		}
	}

	public void cancelUnpaidHoldingFeeReservation(
			String bookingId,
			String reason,
			com.example.smartboarding.booking.PaymentStatus paymentStatus) {
		var booking = findBooking(bookingId);
		if (booking.getBookingStatus() != BookingStatus.PENDING || booking.isHoldingFeePaid()) {
			return;
		}
		booking.setBookingStatus(BookingStatus.CANCELLED);
		booking.setCancellationReason(reason);
		booking.setPaymentStatus(paymentStatus);
		booking.setReservationExpiresAt(null);
		releaseReservation(booking);
		saveStatus(booking);
	}

	@Scheduled(fixedDelayString = "${app.booking.reservation-cleanup-interval-ms:60000}")
	public void releaseExpiredHoldingFeeReservations() {
		var now = Instant.now();
		for (var booking : bookingRepository.findByBookingStatusAndHoldingFeePaidFalseAndReservationExpiresAtBefore(
				BookingStatus.PENDING, now)) {
			cancelUnpaidHoldingFeeReservation(
					booking.getId(),
					"Holding-fee reservation expired.",
					com.example.smartboarding.booking.PaymentStatus.CANCELLED);
		}
	}

	private Booking findBooking(String bookingId) {
		if (!ObjectId.isValid(bookingId)) throw new BookingNotFoundException();
		return bookingRepository.findById(bookingId).orElseThrow(BookingNotFoundException::new);
	}

	private Booking findOwnedBooking(String bookingId, ObjectId ownerId) {
		var booking = findBooking(bookingId);
		if (!ownerId.equals(booking.getOwnerId())) throw new BookingNotFoundException();
		return booking;
	}

	private void authorizeRead(Booking booking, UserPrincipal principal) {
		if (principal == null) throw new AccessDeniedException("Authentication is required.");
		if (principal.getRole() == UserRole.ADMIN) return;
		if (principal.getRole() == UserRole.STUDENT
				&& requireRole(principal, UserRole.STUDENT).equals(booking.getStudentId())) return;
		if (principal.getRole() == UserRole.OWNER
				&& requireRole(principal, UserRole.OWNER).equals(booking.getOwnerId())) return;
		throw new BookingNotFoundException();
	}

	private Booking saveStatus(Booking booking) {
		var now = Instant.now();
		booking.setUpdatedAt(now);
		booking.setStatusChangedAt(now);
		return bookingRepository.save(booking);
	}

	private static void requireStatus(Booking booking, BookingStatus required) {
		if (booking.getBookingStatus() != required) {
			throw new BookingException("Invalid booking state transition.");
		}
	}

	private static ObjectId requireRole(UserPrincipal principal, UserRole role) {
		if (principal == null || principal.getRole() != role
				|| !ObjectId.isValid(principal.getUser().getId())) {
			throw new AccessDeniedException("Only " + role.name().toLowerCase() + " users can perform this operation.");
		}
		return new ObjectId(principal.getUser().getId());
	}

	private static ObjectId parseObjectId(String value, String label) {
		if (value == null || !ObjectId.isValid(value)) {
			throw new BookingException("Enter a valid " + label + " ID.");
		}
		return new ObjectId(value);
	}

	private static void validateDateRange(LocalDate checkIn, Integer months) {
		if (checkIn == null || months == null || months < 1 || months > 24) {
			throw new BookingException("Enter valid check-in dates and stay duration.");
		}
		if (checkIn.isBefore(LocalDate.now(ZoneOffset.UTC))) {
			throw new BookingException("Check-in date cannot be in the past.");
		}
	}

	private static String normalizePaymentOption(String value) {
		if (value == null || value.isBlank()) return "ONLINE";
		var normalized = value.trim().toUpperCase();
		return normalized.equals("PHYSICAL") ? "PHYSICAL" : "ONLINE";
	}

	private static String cleanOptional(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	private BookingResponse toResponse(Booking booking) {
		return new BookingResponse(
				booking.getId(),
				booking.getStudentId() == null ? null : booking.getStudentId().toHexString(),
				booking.getStudentName(),
				booking.getStudentEmail(),
				booking.getStudentPhone(),
				booking.getStudentUniversity(),
				booking.getOwnerId() == null ? null : booking.getOwnerId().toHexString(),
				booking.getOwnerName(),
				booking.getPropertyId() == null ? null : booking.getPropertyId().toHexString(),
				booking.getPropertyName(),
				booking.getRoomId() == null ? null : booking.getRoomId().toHexString(),
				booking.getRoomNumber(),
				booking.getRoomType(),
				booking.getBookingStatus() == null ? null : booking.getBookingStatus().toFrontend(),
				booking.getPaymentStatus() == null ? "Unpaid" : booking.getPaymentStatus().name(),
				booking.getRequestedCheckInDate(),
				booking.getRequestedCheckOutDate(),
				booking.getStayDurationMonths(),
				booking.getMonthlyRent(),
				booking.getDepositAmount(),
				booking.getTotalAmount(),
				booking.getPaymentOption(),
				booking.getSpecialNotes(),
				booking.getRejectionReason(),
				booking.getCancellationReason(),
				booking.getTransactionId(),
				booking.getBookingDate(),
				booking.getCreatedAt(),
				booking.getUpdatedAt(),
				booking.getActualCheckInAt(),
				booking.getActualCheckOutAt(),
				booking.getStayCompletedAt(),
				booking.isHoldingFeePaid(),
				booking.getHoldingFeeTransactionId(),
				booking.getBedId(),
				booking.getBedNumber());
	}

	private record PublicProperty(
			ObjectId ownerId,
			String name,
			BigDecimal monthlyRent,
			BigDecimal depositAmount,
			String ownerName,
			GenderPreference genderType) {}

	private static class PropertyStatusResolver {
		private final MongoTemplate mongoTemplate;
		private final OwnerProfileRepository ownerProfileRepository;
		private final UserRepository userRepository;

		PropertyStatusResolver(
				MongoTemplate mongoTemplate,
				OwnerProfileRepository ownerProfileRepository,
				UserRepository userRepository) {
			this.mongoTemplate = mongoTemplate;
			this.ownerProfileRepository = ownerProfileRepository;
			this.userRepository = userRepository;
		}

		PublicProperty requirePublicProperty(ObjectId propertyId) {
			var property = mongoTemplate.findById(propertyId, Document.class, "properties");
			if (property == null) throw new com.example.smartboarding.property.PropertyNotFoundException();
			if (!PropertyStatus.ACTIVE.name().equals(property.getString("status"))) {
				throw new BookingException("This property is not available for booking.");
			}
			var moderationStatus = property.getString("moderationStatus");
			if (moderationStatus != null && !"APPROVED".equals(moderationStatus)) {
				throw new BookingException("This property is not available for booking.");
			}
			var ownerId = property.getObjectId("ownerId");
			if (ownerId == null) throw new BookingException("Property owner is unavailable.");
			var ownerProfile = ownerProfileRepository.findByUserId(ownerId).orElse(null);
			var owner = userRepository.findById(ownerId.toHexString()).orElse(null);
			if (ownerProfile == null
					|| ownerProfile.getVerificationStatus() != OwnerVerificationStatus.APPROVED
					|| owner == null || owner.getStatus() != UserStatus.ACTIVE || !owner.isEmailVerified()) {
				throw new BookingException("This property is not available for booking.");
			}
			GenderPreference genderType;
			try {
				genderType = GenderPreference.valueOf(property.getString("genderType"));
			} catch (IllegalArgumentException | NullPointerException exception) {
				throw new BookingException("This property's accommodation gender is missing or invalid.");
			}
			var monthly = decimalProperty(property.get("monthlyRent"));
			if (monthly == null) monthly = decimalProperty(property.get("monthlyPrice"));
			var deposit = decimalProperty(property.get("depositAmount"));
			return new PublicProperty(ownerId, property.getString("propertyName"),
					monthly, deposit, owner.getFullName(), genderType);
		}
		private static BigDecimal decimalProperty(Object value) {
			if (value instanceof org.bson.types.Decimal128 decimal) return decimal.bigDecimalValue();
			if (value instanceof Number number) return BigDecimal.valueOf(number.doubleValue());
			return null;
		}
	}
}
