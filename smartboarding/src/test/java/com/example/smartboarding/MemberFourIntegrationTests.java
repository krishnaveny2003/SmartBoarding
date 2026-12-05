package com.example.smartboarding;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.example.smartboarding.owner.OwnerProfile;
import com.example.smartboarding.owner.OwnerVerificationStatus;
import com.example.smartboarding.booking.Booking;
import com.example.smartboarding.property.GenderPreference;
import com.example.smartboarding.property.Property;
import com.example.smartboarding.property.PropertyStatus;
import com.example.smartboarding.room.Room;
import com.example.smartboarding.room.BedReservationService;
import com.example.smartboarding.room.RoomStatus;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserGender;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;

@SpringBootTest(properties = {
		"app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"app.supabase.url=https://storage.example.test",
		"app.supabase.bucket=test-bucket",
		"spring.mongodb.uri=mongodb://127.0.0.1:27017/smartboarding_selenium_test",
		"spring.data.mongodb.auto-index-creation=false"
})
@AutoConfigureMockMvc
class MemberFourIntegrationTests {
	@Autowired private MockMvc mockMvc;
	@Autowired private MongoTemplate mongoTemplate;

	private ObjectId studentId;
	private ObjectId ownerId;
	private ObjectId propertyId;
	private ObjectId roomId;
	private UserPrincipal student;
	private UserPrincipal owner;

	@BeforeEach
	void setUp() {
		studentId = new ObjectId();
		ownerId = new ObjectId();
		student = principal(studentId, "Member Four Student", UserRole.STUDENT);
		owner = principal(ownerId, "Member Four Owner", UserRole.OWNER);

		var property = new Property();
		property.setOwnerId(ownerId);
		property.setPropertyName("Member Four House");
		property.setPropertyType("BOARDING_HOUSE");
		property.setDescription("Test");
		property.setAddress("Test Address");
		property.setCity("Kelaniya");
		property.setNearestUniversity("Test University");
		property.setGenderType(GenderPreference.MIXED);
		property.setMonthlyRent(new BigDecimal("18000"));
		property.setDepositAmount(new BigDecimal("18000"));
		property.setStatus(PropertyStatus.ACTIVE);
		property.setCreatedAt(Instant.now());
		property.setUpdatedAt(Instant.now());
		property = mongoTemplate.save(property);
		propertyId = new ObjectId(property.getId());

		var ownerProfile = new OwnerProfile();
		ownerProfile.setUserId(ownerId);
		ownerProfile.setVerificationStatus(OwnerVerificationStatus.APPROVED);
		ownerProfile.setCreatedAt(Instant.now());
		ownerProfile.setUpdatedAt(Instant.now());
		mongoTemplate.save(ownerProfile);

		var room = new Room();
		room.setPropertyId(propertyId);
		room.setOwnerId(ownerId);
		room.setRoomNumber("M4-1");
		room.setType("DOUBLE");
		room.setTotalBeds(1);
		room.setPricePerBed(new BigDecimal("18000"));
		room.setStatus(RoomStatus.ACTIVE);
		room.setReservedBeds(0);
		room.setOccupiedBeds(0);
		room.setCreatedAt(Instant.now());
		room.setUpdatedAt(Instant.now());
		room = mongoTemplate.save(room);
		roomId = new ObjectId(room.getId());
	}

	private UserPrincipal principal(ObjectId id, String name, UserRole role) {
		var user = new User();
		user.setId(id.toHexString());
		user.setFullName(name);
		user.setEmail(role.name().toLowerCase() + "-" + id + "@example.test");
		user.setPassword("integration-test-hash");
		user.setRole(role);
		if (role == UserRole.STUDENT) {
			user.setGender(UserGender.MALE);
		}
		user.setStatus(UserStatus.ACTIVE);
		user.setEmailVerified(true);
		user.setCreatedAt(Instant.now());
		user.setUpdatedAt(Instant.now());
		mongoTemplate.save(user);
		return new UserPrincipal(user);
	}

	@AfterEach
	void cleanUp() {
		mongoTemplate.remove(Query.query(Criteria.where("studentId").is(studentId)), "bookings");
		mongoTemplate.remove(Query.query(Criteria.where("studentId").is(studentId)), "payments");
		mongoTemplate.remove(Query.query(Criteria.where("userId").is(studentId)), "chat_sessions");
		mongoTemplate.remove(Query.query(Criteria.where("studentId").is(studentId)), "chat_sessions");
		mongoTemplate.remove(Query.query(Criteria.where("studentId").is(studentId)), "chat_messages");
		mongoTemplate.remove(Query.query(Criteria.where("userId").is(studentId)), "notifications");
		mongoTemplate.remove(Query.query(Criteria.where("userId").is(ownerId)), "owners");
		mongoTemplate.remove(Query.query(Criteria.where("_id").is(propertyId)), "properties");
		mongoTemplate.remove(Query.query(Criteria.where("_id").is(roomId)), "rooms");
		mongoTemplate.remove(Query.query(Criteria.where("_id").is(studentId)), "users");
		mongoTemplate.remove(Query.query(Criteria.where("_id").is(ownerId)), "users");
	}

	@Test
	void studentCreatesPendingBookingAndOwnerAcceptsIt() throws Exception {
		var result = mockMvc.perform(post("/bookings")
						.with(user(student))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"propertyId":"%s","roomId":"%s","bedId":"%s","moveInDate":"2027-01-15",
								 "stayDurationMonths":6,"paymentOption":"ONLINE"}
								""".formatted(propertyId, roomId, bedId())))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.status").value("Requested"))
				.andExpect(jsonPath("$.data.holdingFeePaid").value(false))
				.andExpect(jsonPath("$.data.studentId").value(studentId.toHexString()))
				.andReturn();
		var bookingId = com.jayway.jsonpath.JsonPath.read(
				result.getResponse().getContentAsString(), "$.data.id");

		mockMvc.perform(get("/bookings").with(user(owner)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(1))
				.andExpect(jsonPath("$.data[0].id").value(bookingId))
				.andExpect(jsonPath("$.data[0].holdingFeePaid").value(false));
		mockMvc.perform(get("/bookings/" + bookingId).with(user(owner)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("Requested"));

		mockMvc.perform(put("/owner/bookings/" + bookingId + "/accept")
						.with(user(owner)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message")
						.value("The student must pay the booking holding fee before acceptance."));

		var booking = mongoTemplate.findById(bookingId, Booking.class);
		booking.setHoldingFeePaid(true);
		booking.setHoldingFeeTransactionId("STRIPE-holding-fee");
		mongoTemplate.save(booking);

		mockMvc.perform(put("/owner/bookings/" + bookingId + "/accept")
						.with(user(owner)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("Confirmed"));

		mockMvc.perform(get("/bookings/" + bookingId).with(user(student)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("Confirmed"));
	}

	@Test
	void overbookingIsRejectedAndStudentCannotActAsOwner() throws Exception {
		var content = """
				{"propertyId":"%s","roomId":"%s","bedId":"%s","moveInDate":"2027-01-15",
				 "stayDurationMonths":3,"paymentOption":"ONLINE"}
				""".formatted(propertyId, roomId, bedId());
		mockMvc.perform(post("/bookings").with(user(student))
						.contentType(MediaType.APPLICATION_JSON).content(content))
				.andExpect(status().isCreated());
		mockMvc.perform(post("/bookings").with(user(student))
						.contentType(MediaType.APPLICATION_JSON).content(content))
				.andExpect(status().isBadRequest());
		mockMvc.perform(put("/owner/bookings/507f1f77bcf86cd799439011/accept")
						.with(user(student)))
				.andExpect(status().isForbidden());
	}

	@Test
	void directBookingRejectsBothGenderMismatches() throws Exception {
		var content = bookingContent();
		var property = mongoTemplate.findById(propertyId, Property.class);
		property.setGenderType(GenderPreference.FEMALE);
		mongoTemplate.save(property);

		mockMvc.perform(post("/bookings").with(user(student))
						.contentType(MediaType.APPLICATION_JSON).content(content))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("This boarding is not available for your gender."));

		property.setGenderType(GenderPreference.MALE);
		mongoTemplate.save(property);
		var persistedStudent = mongoTemplate.findById(studentId, User.class);
		persistedStudent.setGender(UserGender.FEMALE);
		mongoTemplate.save(persistedStudent);

		mockMvc.perform(post("/bookings").with(user(student))
						.contentType(MediaType.APPLICATION_JSON).content(content))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("This boarding is not available for your gender."));
	}

	@Test
	void persistedFemaleStudentCanBookMixedBoardingWithAvailableBeds() throws Exception {
		var persistedStudent = mongoTemplate.findById(studentId, User.class);
		persistedStudent.setGender(UserGender.FEMALE);
		mongoTemplate.save(persistedStudent);

		mockMvc.perform(post("/bookings").with(user(student))
						.contentType(MediaType.APPLICATION_JSON).content(bookingContent()))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.status").value("Requested"));
	}

	@Test
	void directBookingRejectsMissingPropertyGender() throws Exception {
		var property = mongoTemplate.findById(propertyId, Property.class);
		property.setGenderType(null);
		mongoTemplate.save(property);

		mockMvc.perform(post("/bookings").with(user(student))
						.contentType(MediaType.APPLICATION_JSON).content(bookingContent()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message")
						.value("This property's accommodation gender is missing or invalid."));
	}

	@Test
	void directBookingRejectsMissingGenderAndUnverifiedOrInactiveProperties() throws Exception {
		var content = bookingContent();
		student.getUser().setGender(null);
		mongoTemplate.save(student.getUser());

		mockMvc.perform(post("/bookings").with(user(student))
						.contentType(MediaType.APPLICATION_JSON).content(content))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Add your gender to your student profile before booking."));

		student.getUser().setGender(UserGender.MALE);
		mongoTemplate.save(student.getUser());
		mongoTemplate.updateFirst(
				Query.query(Criteria.where("userId").is(ownerId)),
				new org.springframework.data.mongodb.core.query.Update()
						.set("verificationStatus", OwnerVerificationStatus.PENDING),
				"owners");

		mockMvc.perform(post("/bookings").with(user(student))
						.contentType(MediaType.APPLICATION_JSON).content(content))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("This property is not available for booking."));

		mongoTemplate.updateFirst(
				Query.query(Criteria.where("userId").is(ownerId)),
				new org.springframework.data.mongodb.core.query.Update()
						.set("verificationStatus", OwnerVerificationStatus.APPROVED),
				"owners");
		mongoTemplate.updateFirst(
				Query.query(Criteria.where("_id").is(propertyId)),
				new org.springframework.data.mongodb.core.query.Update().set("status", PropertyStatus.HIDDEN),
				"properties");

		mockMvc.perform(post("/bookings").with(user(student))
						.contentType(MediaType.APPLICATION_JSON).content(content))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("This property is not available for booking."));
	}

	@Test
	void aiAndPaymentEndpointsRequireTheCorrectRole() throws Exception {
		mockMvc.perform(post("/ai/chat").with(user(student))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"message\":\"How do I compare accommodation?\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.replyText").isNotEmpty());

		mockMvc.perform(post("/payments/create-checkout-session").with(user(owner))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"bookingId\":\"507f1f77bcf86cd799439011\"}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/payments/webhook")
						.header("Stripe-Signature", "invalid")
						.content("{}"))
				.andExpect(status().isBadRequest());
	}

	private String bookingContent() {
		return """
				{"propertyId":"%s","roomId":"%s","bedId":"%s","moveInDate":"2027-01-15",
				 "stayDurationMonths":6,"paymentOption":"ONLINE"}
				""".formatted(propertyId, roomId, bedId());
	}

	private String bedId() {
		return BedReservationService.bedId(roomId.toHexString(), 1);
	}
}
