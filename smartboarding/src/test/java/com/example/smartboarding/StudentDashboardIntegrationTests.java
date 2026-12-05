package com.example.smartboarding;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import org.springframework.test.web.servlet.MockMvc;

import com.example.smartboarding.comparison.StudentComparison;
import com.example.smartboarding.favorite.StudentFavorite;
import com.example.smartboarding.owner.OwnerProfile;
import com.example.smartboarding.owner.OwnerVerificationStatus;
import com.example.smartboarding.property.GenderPreference;
import com.example.smartboarding.property.Property;
import com.example.smartboarding.property.PropertyStatus;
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
class StudentDashboardIntegrationTests {
	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private MongoTemplate mongoTemplate;

	private ObjectId studentId;
	private ObjectId ownerId;
	private ObjectId propertyId;
	private UserPrincipal studentPrincipal;
	private UserPrincipal ownerPrincipal;

	@BeforeEach
	void setUp() {
		studentId = new ObjectId();
		ownerId = new ObjectId();

		var student = new User();
		student.setId(studentId.toHexString());
		student.setFullName("Dashboard Student");
		student.setEmail("dashboard-" + studentId + "@example.test");
		student.setPassword("integration-test-hash");
		student.setRole(UserRole.STUDENT);
		student.setGender(UserGender.FEMALE);
		student.setStudentId("STU-DASH");
		student.setUniversityName("Test University");
		student.setDegreeProgram("Computer Science");
		student.setStatus(UserStatus.ACTIVE);
		student.setEmailVerified(true);
		student.setCreatedAt(Instant.now());
		student.setUpdatedAt(Instant.now());
		mongoTemplate.save(student);
		studentPrincipal = new UserPrincipal(student);

		var owner = new User();
		owner.setId(ownerId.toHexString());
		owner.setFullName("Dashboard Owner");
		owner.setEmail("dashboard-owner-" + ownerId + "@example.test");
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

		var property = new Property();
		property.setOwnerId(ownerId);
		property.setPropertyName("Dashboard Boarding");
		property.setPropertyType("BOARDING_HOUSE");
		property.setDescription("Dashboard test property");
		property.setAddress("Test Address");
		property.setCity("Kelaniya");
		property.setNearestUniversity("Test University");
		property.setGenderType(GenderPreference.FEMALE);
		property.setMonthlyRent(new BigDecimal("18000"));
		property.setDepositAmount(new BigDecimal("18000"));
		property.setStatus(PropertyStatus.ACTIVE);
		property.setRating(4.5);
		property.setReviewCount(2);
		property.setCreatedAt(Instant.now());
		property.setUpdatedAt(Instant.now());
		property = mongoTemplate.save(property);
		propertyId = new ObjectId(property.getId());

		var favorite = new StudentFavorite();
		favorite.setStudentId(studentId);
		favorite.setPropertyIds(java.util.List.of(propertyId));
		favorite.setCreatedAt(Instant.now());
		favorite.setUpdatedAt(Instant.now());
		mongoTemplate.save(favorite);

		var comparison = new StudentComparison();
		comparison.setStudentId(studentId);
		comparison.setPropertyIds(java.util.List.of(propertyId));
		comparison.setCreatedAt(Instant.now());
		comparison.setUpdatedAt(Instant.now());
		mongoTemplate.save(comparison);

		mongoTemplate.insert(new Document()
				.append("_id", new ObjectId())
				.append("studentId", studentId)
				.append("propertyId", propertyId)
				.append("bookingStatus", "CONFIRMED")
				.append("roomNumber", "A1")
				.append("createdAt", Instant.now()), "bookings");
	}

	@AfterEach
	void cleanUp() {
		mongoTemplate.remove(Query.query(Criteria.where("_id").is(studentId)), "student_favorites");
		mongoTemplate.remove(Query.query(Criteria.where("_id").is(studentId)), "student_comparisons");
		mongoTemplate.remove(Query.query(Criteria.where("studentId").is(studentId)), "bookings");
		mongoTemplate.remove(Query.query(Criteria.where("userId").is(ownerId)), "owners");
		mongoTemplate.remove(Query.query(Criteria.where("_id").is(propertyId)), "properties");
		mongoTemplate.remove(Query.query(Criteria.where("_id").is(studentId)), "users");
		mongoTemplate.remove(Query.query(Criteria.where("_id").is(ownerId)), "users");
	}

	@Test
	void authenticatedStudentGetsRealDashboardCounts() throws Exception {
		mockMvc.perform(get("/student/dashboard").with(user(studentPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.profile.user.fullName").value("Dashboard Student"))
				.andExpect(jsonPath("$.data.profile.student.studentId").value("STU-DASH"))
				.andExpect(jsonPath("$.data.totalFavorites").value(1))
				.andExpect(jsonPath("$.data.totalCompared").value(1))
				.andExpect(jsonPath("$.data.bookingSummary.totalBookings").value(1))
				.andExpect(jsonPath("$.data.bookingSummary.activeBookings").value(1))
				.andExpect(jsonPath("$.data.recentBookings[0].propertyName").value("Dashboard Boarding"))
				.andExpect(jsonPath("$.data.recommendedProperties[0].name").value("Dashboard Boarding"))
				.andExpect(jsonPath("$.data.profile.user.password").doesNotExist());
	}

	@Test
	void ownerCannotAccessStudentDashboard() throws Exception {
		mockMvc.perform(get("/student/dashboard").with(user(ownerPrincipal)))
				.andExpect(status().isForbidden());
	}

	@Test
	void unauthenticatedStudentDashboardIsRejected() throws Exception {
		mockMvc.perform(get("/student/dashboard"))
				.andExpect(status().isUnauthorized());
	}
}
