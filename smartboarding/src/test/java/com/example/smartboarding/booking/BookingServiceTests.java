package com.example.smartboarding.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;

import com.example.smartboarding.notification.NotificationService;
import com.example.smartboarding.owner.OwnerProfile;
import com.example.smartboarding.owner.OwnerProfileRepository;
import com.example.smartboarding.owner.OwnerVerificationStatus;
import com.example.smartboarding.room.BedReservationService;
import com.example.smartboarding.room.BookingOccupancyService;
import com.example.smartboarding.room.Room;
import com.example.smartboarding.room.RoomRepository;
import com.example.smartboarding.room.RoomStatus;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserGender;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;
import com.example.smartboarding.user.UserRepository;

@ExtendWith(MockitoExtension.class)
class BookingServiceTests {
	@Mock
	private BookingRepository bookingRepository;
	@Mock
	private RoomRepository roomRepository;
	@Mock
	private MongoTemplate mongoTemplate;
	@Mock
	private BookingOccupancyService occupancyService;
	@Mock
	private UserRepository userRepository;
	@Mock
	private OwnerProfileRepository ownerProfileRepository;
	@Mock
	private NotificationService notificationService;
	@Mock
	private BedReservationService bedReservationService;

	@Test
	void createsBookingForOnlyTheSelectedBed() {
		var studentId = new ObjectId();
		var ownerId = new ObjectId();
		var propertyId = new ObjectId("507f1f77bcf86cd799439011");
		var roomId = new ObjectId("507f1f77bcf86cd799439012");
		var bedId = BedReservationService.bedId(roomId.toHexString(), 1);
		var student = new User();
		student.setId(studentId.toHexString());
		student.setRole(UserRole.STUDENT);
		student.setStatus(UserStatus.ACTIVE);
		student.setGender(UserGender.MALE);
		student.setFullName("Test Student");
		student.setEmail("student@example.com");
		var owner = new User();
		owner.setId(ownerId.toHexString());
		owner.setRole(UserRole.OWNER);
		owner.setStatus(UserStatus.ACTIVE);
		owner.setEmailVerified(true);
		owner.setFullName("Test Owner");
		var ownerProfile = new OwnerProfile();
		ownerProfile.setUserId(ownerId);
		ownerProfile.setVerificationStatus(OwnerVerificationStatus.APPROVED);
		var propertyDocument = new Document("status", "ACTIVE")
				.append("ownerId", ownerId)
				.append("genderType", "MALE")
				.append("propertyName", "Test Boarding")
				.append("monthlyRent", new org.bson.types.Decimal128(new BigDecimal("12500")))
				.append("depositAmount", new org.bson.types.Decimal128(new BigDecimal("5000")));
		var room = new Room();
		room.setId(roomId.toHexString());
		room.setPropertyId(propertyId);
		room.setOwnerId(ownerId);
		room.setRoomNumber("200");
		room.setType("4-Bed Shared");
		room.setTotalBeds(4);
		room.setPricePerBed(new BigDecimal("12500"));
		room.setStatus(RoomStatus.ACTIVE);
		var moveIn = LocalDate.now().plusDays(2);
		var principal = new UserPrincipal(student);

		when(mongoTemplate.findById(eq(propertyId), eq(Document.class), eq("properties")))
				.thenReturn(propertyDocument);
		when(ownerProfileRepository.findByUserId(ownerId)).thenReturn(Optional.of(ownerProfile));
		when(userRepository.findById(ownerId.toHexString())).thenReturn(Optional.of(owner));
		when(userRepository.findById(studentId.toHexString())).thenReturn(Optional.of(student));
		when(roomRepository.findById(roomId.toHexString())).thenReturn(Optional.of(room));
		when(occupancyService.countActiveUnassignedBookings(List.of(roomId))).thenReturn(java.util.Map.of());
		when(bedReservationService.reserve(
				eq(roomId), eq(bedId), eq(1), any(String.class),
				eq(moveIn), eq(moveIn.plusMonths(6)), any(Instant.class)))
				.thenReturn(true);
		when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

		var result = service().create(new com.example.smartboarding.booking.dto.CreateBookingRequest(
				propertyId.toHexString(),
				roomId.toHexString(),
				bedId,
				moveIn,
				6,
				null,
				"ONLINE"), principal);

		var savedBooking = org.mockito.ArgumentCaptor.forClass(Booking.class);
		verify(bookingRepository).save(savedBooking.capture());
		assertEquals(bedId, savedBooking.getValue().getBedId());
		assertEquals(1, savedBooking.getValue().getBedNumber());
		assertEquals(bedId, result.bedId());
		assertEquals(1, result.bedNumber());
	}

	@Test
	void unpaidHoldingFeeCancellationReleasesOnlyItsBedReservation() {
		var booking = new Booking();
		booking.setId(new ObjectId().toHexString());
		booking.setRoomId(new ObjectId());
		booking.setBookingStatus(BookingStatus.PENDING);
		booking.setReservationExpiresAt(Instant.now().plusSeconds(3600));
		when(bookingRepository.findById(booking.getId())).thenReturn(Optional.of(booking));
		when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

		service().cancelUnpaidHoldingFeeReservation(
				booking.getId(),
				"Holding-fee payment failed.",
				PaymentStatus.FAILED);

		assertEquals(BookingStatus.CANCELLED, booking.getBookingStatus());
		assertEquals(PaymentStatus.FAILED, booking.getPaymentStatus());
		assertNull(booking.getReservationExpiresAt());
		verify(bedReservationService).release(booking.getRoomId().toHexString(), booking.getId());
	}

	private BookingService service() {
		return new BookingService(
				bookingRepository,
				roomRepository,
				mongoTemplate,
				occupancyService,
				userRepository,
				ownerProfileRepository,
				notificationService,
				bedReservationService);
	}
}
