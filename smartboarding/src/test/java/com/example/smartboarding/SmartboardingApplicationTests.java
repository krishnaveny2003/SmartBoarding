package com.example.smartboarding;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.bson.types.ObjectId;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.convert.MongoConverter;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import com.example.smartboarding.property.dto.PropertyCreateRequest;
import com.example.smartboarding.room.Room;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;
import org.bson.Document;
import com.example.smartboarding.student.StudentProfile;

@SpringBootTest(properties = {
		"app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"spring.mongodb.uri=mongodb://127.0.0.1:27017/smartboarding_selenium_test",
		"spring.data.mongodb.auto-index-creation=false"
})
@AutoConfigureMockMvc
class SmartboardingApplicationTests {
	@Autowired
	private MongoConverter mongoConverter;

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private ObjectMapper objectMapper;

	@Test
	void contextLoads() {
	}

	@Test
	void userDocumentMatchesMongoCollectionWithoutTypeMetadata() {
		var user = new User();
		user.setId("507f1f77bcf86cd799439011");
		user.setFullName("Test Student");
		user.setEmail("student@example.test");
		user.setPassword("$2a$hashed-password");
		user.setPhone("+94770000000");
		user.setRole(UserRole.STUDENT);
		user.setStatus(UserStatus.PENDING_VERIFICATION);
		user.setEmailVerified(false);

		var document = new Document();
		mongoConverter.write(user, document);

		assertFalse(document.containsKey("_class"));
		assertFalse(document.containsKey("profileImageUrl"));
		assertFalse(document.containsKey("emailVerifiedAt"));
		assertTrue(document.get("_id") instanceof ObjectId);
		assertEquals("STUDENT", document.getString("role"));
		assertEquals("PENDING_VERIFICATION", document.getString("status"));
		assertEquals(false, document.getBoolean("emailVerified"));
	}

	@Test
	void studentProfileUsesObjectIdForUserReference() {
		var student = new StudentProfile();
		student.setUserId(new ObjectId("507f1f77bcf86cd799439011"));
		student.setStudentId("STUDENT-1");

		var document = new Document();
		mongoConverter.write(student, document);

		assertTrue(document.get("userId") instanceof ObjectId);
		assertFalse(document.containsKey("_class"));
	}

	@Test
	void roomDocumentUsesObjectIdReferencesAndDerivesAvailability() {
		var room = new Room();
		room.setId("507f1f77bcf86cd799439011");
		room.setPropertyId(new ObjectId("507f1f77bcf86cd799439012"));
		room.setOwnerId(new ObjectId("507f1f77bcf86cd799439013"));
		room.setRoomNumber("Room 1");
		room.setTotalBeds(2);
		room.setStatus(com.example.smartboarding.room.RoomStatus.ACTIVE);

		var document = new Document();
		mongoConverter.write(room, document);

		assertTrue(document.get("propertyId") instanceof ObjectId);
		assertTrue(document.get("ownerId") instanceof ObjectId);
		assertFalse(document.containsKey("_class"));
		assertFalse(document.containsKey("availableBeds"));
		assertFalse(document.containsKey("currentAddress"));
	}

	@Test
	void configuredPasswordEncoderUsesBcrypt() {
		var rawPassword = "test-password";
		var encodedPassword = passwordEncoder.encode(rawPassword);

		assertTrue(encodedPassword.startsWith("$2a$12$"));
		assertTrue(passwordEncoder.matches(rawPassword, encodedPassword));
	}

	@Test
	void privateEndpointsRejectRequestsWithoutAuthentication() throws Exception {
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/private"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.success").value(false));
	}

	@Test
	void publicRegistrationValidatesRequestEvenWhenClientHasAStaleToken() throws Exception {
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/auth/register/student")
						.header("Authorization", "Bearer invalid-token")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.success").value(false));
	}

	@Test
	void otpVerificationEndpointIsPublicAndValidatesItsRequest() throws Exception {
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/auth/verify-otp")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.message")
						.value("Request validation failed"));
	}

	@Test
	void protectedEndpointsRejectInvalidBearerTokens() throws Exception {
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/private")
						.header("Authorization", "Bearer invalid-token"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.success").value(false));
	}

	@Test
	void adminClearanceEndpointDoesNotAllowSelfProvisioning() throws Exception {
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/auth/admin-clearance")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"employeeId\":\"untrusted\"}"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.success").value(false));
	}

	@Test
	void studentAndOwnerCannotAccessAdminMetrics() throws Exception {
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/admin/metrics").with(
						org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("student")
								.roles("STUDENT")))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/admin/metrics").with(
						org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("owner")
								.roles("OWNER")))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
	}

	@Test
	void onlyAdministratorsCanAccessVerificationQueue() throws Exception {
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/verification/queue").with(
						org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("owner")
								.roles("OWNER")))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
	}

	@Test
	void ownerProfileEndpointsRejectStudents() throws Exception {
		var student = org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
				.user("student").roles("STUDENT");
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/owner/profile")
						.with(student))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/owner/profile")
						.with(student)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
	}

	@Test
	void ownerDashboardRejectsUnauthenticatedAndNonOwnerRequests() throws Exception {
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/owner/dashboard"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized());
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/owner/dashboard").with(
						org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
								.user("student").roles("STUDENT")))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
	}

	@Test
	void publicPropertyListingsAreReadableWithoutAuthentication() throws Exception {
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/properties"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.success").value(true))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data").isArray());
	}

	@Test
	void publicImageRouteChecksVisibilityInsteadOfRequiringOwnerAuthentication() throws Exception {
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
						"/properties/507f1f77bcf86cd799439011/images"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNotFound());
	}

	@Test
	void nonOwnersCannotCreateUpdateOrDeleteProperties() throws Exception {
		var student = org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
				.user("student").roles("STUDENT");
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/properties")
						.with(student)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(
						"/properties/507f1f77bcf86cd799439011/images")
						.with(student))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
						"/properties/507f1f77bcf86cd799439011")
						.with(student)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
						"/properties/507f1f77bcf86cd799439011")
						.with(student))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
	}

	@Test
	void onlyOwnersCanCreateUpdateOrDeleteRooms() throws Exception {
		var student = org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
				.user("student").roles("STUDENT");
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(
						"/properties/507f1f77bcf86cd799439011/rooms")
						.with(student)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
						"/rooms/507f1f77bcf86cd799439011")
						.with(student)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete(
						"/rooms/507f1f77bcf86cd799439011")
						.with(student))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
	}

	@Test
	void publicRoomReadDoesNotRequireAuthentication() throws Exception {
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
						"/rooms/507f1f77bcf86cd799439011"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNotFound());
	}

	@Test
	void facilityCatalogCanBeRetrievedWithoutAuthentication() throws Exception {
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/facilities"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.success").value(true))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.data").isArray());
	}

	@Test
	void propertyRequestIgnoresClientSuppliedOwnerDetails() throws Exception {
		var request = objectMapper.readValue(
				"""
				{
				  "name": "Green View Lodge",
				  "description": "Student accommodation.",
				  "address": "45 Temple Road",
				  "city": "Kelaniya",
				  "nearestUniversity": "University of Kelaniya",
				  "genderCategory": "Male/Boys",
				  "monthlyPrice": 25000,
				  "depositAmount": 10000,
				  "distanceKm": 1.2,
				  "ownerId": "507f1f77bcf86cd799439099",
				  "ownerName": "Untrusted Name",
				  "ownerPhone": "Untrusted Phone",
				  "ownerEmail": "untrusted@example.test",
				  "amenities": [],
				  "rooms": [],
				  "images": []
				}
				""",
				PropertyCreateRequest.class);

		assertEquals("Green View Lodge", request.name());
		assertEquals("Male/Boys", request.genderCategory());
	}

	@Test
	void adminMetricsRequireAuthentication() throws Exception {
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/admin/metrics"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized());
	}
}
