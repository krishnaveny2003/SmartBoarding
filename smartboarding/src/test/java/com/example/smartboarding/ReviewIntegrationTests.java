package com.example.smartboarding;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;

import org.bson.Document;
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
import com.example.smartboarding.property.GenderPreference;
import com.example.smartboarding.property.Property;
import com.example.smartboarding.property.PropertyStatus;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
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
class ReviewIntegrationTests {
	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private MongoTemplate mongoTemplate;

	private ObjectId ownerId;
	private ObjectId studentId;
	private ObjectId propertyId;
	private ObjectId eligibleBookingId;
	private ObjectId ineligibleBookingId;
	private UserPrincipal studentPrincipal;
	private UserPrincipal ownerPrincipal;

	@BeforeEach
	void setUp() {
		ownerId = new ObjectId();
		var owner = new User();
		owner.setId(ownerId.toHexString());
		owner.setFullName("Review Test Owner");
		owner.setEmail("review-owner-" + ownerId.toHexString() + "@example.test");
		owner.setPassword("integration-test-hash");
		owner.setRole(UserRole.OWNER);
		owner.setStatus(UserStatus.ACTIVE);
		owner.setEmailVerified(true);
		owner.setCreatedAt(Instant.now());
		owner.setUpdatedAt(Instant.now());
		mongoTemplate.save(owner);
		ownerPrincipal = new UserPrincipal(owner);

		var ownerProfile = new OwnerProfile();
		ownerProfile.setUserId(ownerId);
		ownerProfile.setVerificationStatus(OwnerVerificationStatus.APPROVED);
		ownerProfile.setCreatedAt(Instant.now());
		ownerProfile.setUpdatedAt(Instant.now());
		mongoTemplate.save(ownerProfile);

		studentId = new ObjectId();
		var student = new User();
		student.setId(studentId.toHexString());
		student.setFullName("Review Test Student");
		student.setEmail("review-student-" + studentId.toHexString() + "@example.test");
		student.setPassword("integration-test-hash");
		student.setRole(UserRole.STUDENT);
		student.setStatus(UserStatus.ACTIVE);
		student.setEmailVerified(true);
		student.setCreatedAt(Instant.now());
		student.setUpdatedAt(Instant.now());
		mongoTemplate.save(student);
		studentPrincipal = new UserPrincipal(student);

		var property = new Property();
		property.setOwnerId(ownerId);
		property.setPropertyName("Review Test Boarding");
		property.setPropertyType("BOARDING_HOUSE");
		property.setDescription("Integration review property");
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

		eligibleBookingId = new ObjectId();
		mongoTemplate.insert(new Document()
				.append("_id", eligibleBookingId)
				.append("studentId", studentId)
				.append("propertyId", propertyId)
				.append("bookingStatus", "COMPLETED")
				.append("stayCompletedAt", Instant.now()), "bookings");

		ineligibleBookingId = new ObjectId();
		mongoTemplate.insert(new Document()
				.append("_id", ineligibleBookingId)
				.append("studentId", studentId)
				.append("propertyId", propertyId)
				.append("bookingStatus", "CONFIRMED"), "bookings");
	}

	@AfterEach
	void cleanUp() {
		mongoTemplate.remove(Query.query(Criteria.where("studentId").is(studentId)), "reviews");
		mongoTemplate.remove(Query.query(Criteria.where("studentId").is(studentId)), "bookings");
		mongoTemplate.remove(Query.query(Criteria.where("_id").is(studentId)), "users");
		mongoTemplate.remove(Query.query(Criteria.where("_id").is(ownerId)), "users");
		mongoTemplate.remove(Query.query(Criteria.where("userId").is(ownerId)), "owners");
		mongoTemplate.remove(Query.query(Criteria.where("_id").is(propertyId)), "properties");
		mongoTemplate.remove(Query.query(Criteria.where("propertyId").is(propertyId)), "rooms");
	}

	@Test
	void completedBookingCanCreateUpdateAndDeleteReviewAndUpdatesRating() throws Exception {
		var result = mockMvc.perform(post("/reviews")
						.with(user(studentPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "bookingId":"%s",
								  "propertyId":"%s",
								  "rating":5,
								  "title":"Excellent stay",
								  "comment":"Clean and secure accommodation."
								}
								""".formatted(eligibleBookingId, propertyId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.rating").value(5))
				.andExpect(jsonPath("$.data.verifiedStay").value(true))
				.andReturn();

		var reviewId = com.jayway.jsonpath.JsonPath.read(
				result.getResponse().getContentAsString(), "$.data.id");

		mockMvc.perform(get("/reviews")
						.param("propertyId", propertyId.toHexString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].rating").value(5));

		mockMvc.perform(get("/reviews/owner").with(user(ownerPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(1))
				.andExpect(jsonPath("$.data[0].propertyId").value(propertyId.toHexString()));

		mockMvc.perform(get("/reviews/owner").with(user(studentPrincipal)))
				.andExpect(status().isForbidden());

		mockMvc.perform(put("/reviews/" + reviewId)
						.with(user(studentPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"rating":4,"title":"Good stay","comment":"Updated review."}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.rating").value(4));

		mockMvc.perform(delete("/reviews/" + reviewId)
						.with(user(studentPrincipal)))
				.andExpect(status().isNoContent());
	}

	@Test
	void ineligibleBookingAndDuplicateBookingAreRejected() throws Exception {
		mockMvc.perform(post("/reviews")
						.with(user(studentPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"bookingId":"%s","propertyId":"%s","rating":3,"comment":"Not eligible."}
								""".formatted(ineligibleBookingId, propertyId)))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/reviews")
						.with(user(studentPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"bookingId":"%s","propertyId":"%s","rating":5,"comment":"First review."}
								""".formatted(eligibleBookingId, propertyId)))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/reviews")
						.with(user(studentPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"bookingId":"%s","propertyId":"%s","rating":4,"comment":"Duplicate review."}
								""".formatted(eligibleBookingId, propertyId)))
				.andExpect(status().isConflict());
	}

	@Test
	void invalidRatingAndUnauthenticatedAccessAreRejected() throws Exception {
		mockMvc.perform(post("/reviews")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"bookingId":"%s","propertyId":"%s","rating":5,"comment":"Test."}
								""".formatted(eligibleBookingId, propertyId)))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(post("/reviews")
						.with(user(studentPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"bookingId":"%s","propertyId":"%s","rating":6,"comment":"Invalid rating."}
								""".formatted(eligibleBookingId, propertyId)))
				.andExpect(status().isBadRequest());
	}
}
