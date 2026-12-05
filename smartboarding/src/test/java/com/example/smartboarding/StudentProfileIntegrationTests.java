package com.example.smartboarding;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserGender;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.user.UserStatus;

@SpringBootTest(properties = {
		"app.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"spring.mongodb.uri=mongodb://127.0.0.1:27017/smartboarding_selenium_test",
		"spring.data.mongodb.auto-index-creation=false"
})
@AutoConfigureMockMvc
class StudentProfileIntegrationTests {
	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private MongoTemplate mongoTemplate;

	private ObjectId studentObjectId;
	private User student;
	private UserPrincipal studentPrincipal;
	@BeforeEach
	void setUp() {
		studentObjectId = new ObjectId();
		student = new User();
		student.setId(studentObjectId.toHexString());
		student.setFullName("Profile Test Student");
		student.setEmail("student-" + studentObjectId.toHexString() + "@example.test");
		student.setPassword("integration-test-hash");
		student.setPhone("+94771234567");
		student.setRole(UserRole.STUDENT);
		student.setGender(UserGender.FEMALE);
		student.setStudentId("STUDENT-TEST");
		student.setUniversityName("Test University");
		student.setFaculty("Science");
		student.setDegreeProgram("Computer Science");
		student.setAcademicYear("Year 2");
		student.setCurrentAddress("Original address");
		student.setEmergencyContactName("Original Contact");
		student.setEmergencyContactPhone("+94770000000");
		student.setStatus(UserStatus.ACTIVE);
		student.setEmailVerified(true);
		student.setCreatedAt(Instant.now());
		student.setUpdatedAt(Instant.now());
		mongoTemplate.save(student);
		studentPrincipal = new UserPrincipal(student);

	}

	@AfterEach
	void cleanUp() {
		mongoTemplate.remove(Query.query(Criteria.where("_id").is(studentObjectId)), "users");
	}

	@Test
	void authenticatedStudentCanReadAndUpdateOnlyEditableOwnProfileFields() throws Exception {
		mockMvc.perform(get("/users/me")
						.with(user(studentPrincipal))
						.param("userId", new ObjectId().toHexString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.success").value(true))
				.andExpect(jsonPath("$.data.user.id").value(studentObjectId.toHexString()))
				.andExpect(jsonPath("$.data.user.password").doesNotExist())
				.andExpect(jsonPath("$.data.student.studentId").value("STUDENT-TEST"))
				.andExpect(jsonPath("$.data.student.universityName").value("Test University"))
				.andExpect(jsonPath("$.data.student.gender").value("FEMALE"));

		mockMvc.perform(patch("/users/me")
						.with(user(studentPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "fullName": "  Updated Student  ",
								  "phone": "+94779876543",
								  "currentAddress": "  Updated address  ",
								  "emergencyContactName": "  Updated Contact  ",
								  "emergencyContactPhone": "+94771112223"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.user.id").value(studentObjectId.toHexString()))
				.andExpect(jsonPath("$.data.user.fullName").value("Updated Student"))
				.andExpect(jsonPath("$.data.user.email").value(student.getEmail()))
				.andExpect(jsonPath("$.data.user.role").value("STUDENT"))
				.andExpect(jsonPath("$.data.student.studentId").value("STUDENT-TEST"))
				.andExpect(jsonPath("$.data.student.currentAddress").value("Updated address"))
				.andExpect(jsonPath("$.data.student.emergencyContactName").value("Updated Contact"))
				.andExpect(jsonPath("$.data.student.emergencyContactPhone").value("+94771112223"));
	}

	@Test
	void profileUpdateRejectsBlankNamesAndInvalidContactNumbers() throws Exception {
		mockMvc.perform(patch("/users/me")
						.with(user(studentPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"fullName\":\"   \"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false));

		mockMvc.perform(patch("/users/me")
						.with(user(studentPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"fullName\":\" A \"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false));

		mockMvc.perform(patch("/users/me")
						.with(user(studentPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"phone\":\"not-a-phone\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.success").value(false));
	}

	@Test
	void profileEndpointRequiresAuthentication() throws Exception {
		mockMvc.perform(get("/users/me"))
				.andExpect(status().isUnauthorized());
	}
}
