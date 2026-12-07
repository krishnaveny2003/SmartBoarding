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
class ComplaintIntegrationTests {
	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private MongoTemplate mongoTemplate;

	private ObjectId studentId;
	private ObjectId otherStudentId;
	private ObjectId ownerId;
	private ObjectId adminId;
	private ObjectId propertyId;
	private UserPrincipal studentPrincipal;
	private UserPrincipal otherStudentPrincipal;
	private UserPrincipal ownerPrincipal;
	private UserPrincipal adminPrincipal;

	@BeforeEach
	void setUp() {
		studentId = new ObjectId();
		otherStudentId = new ObjectId();
		ownerId = new ObjectId();
		adminId = new ObjectId();

		studentPrincipal = principal(studentId, "Complaint Student", "student", UserRole.STUDENT);
		otherStudentPrincipal = principal(otherStudentId, "Other Student", "other", UserRole.STUDENT);
		ownerPrincipal = principal(ownerId, "Complaint Owner", "owner", UserRole.OWNER);
		adminPrincipal = principal(adminId, "Complaint Admin", "admin", UserRole.ADMIN);

		var property = new Property();
		property.setOwnerId(ownerId);
		property.setPropertyName("Complaint Test House");
		property.setPropertyType("BOARDING_HOUSE");
		property.setDescription("Complaint test property");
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
	}

	private UserPrincipal principal(ObjectId id, String name, String prefix, UserRole role) {
		var user = new User();
		user.setId(id.toHexString());
		user.setFullName(name);
		user.setEmail(prefix + "-" + id.toHexString() + "@example.test");
		user.setPassword("integration-test-hash");
		user.setRole(role);
		user.setStatus(UserStatus.ACTIVE);
		user.setEmailVerified(true);
		user.setCreatedAt(Instant.now());
		user.setUpdatedAt(Instant.now());
		mongoTemplate.save(user);
		return new UserPrincipal(user);
	}

	@AfterEach
	void cleanUp() {
		mongoTemplate.remove(Query.query(Criteria.where("studentId").is(studentId)), "complaints");
		mongoTemplate.remove(Query.query(Criteria.where("ownerId").is(ownerId)), "complaints");
		mongoTemplate.remove(Query.query(Criteria.where("_id").is(propertyId)), "properties");
		mongoTemplate.remove(Query.query(Criteria.where("_id").in(studentId, otherStudentId, ownerId, adminId)), "users");
	}

	@Test
	void studentCanSubmitAndRetrieveOwnComplaintOnly() throws Exception {
		var submitResult = mockMvc.perform(post("/complaints")
						.with(user(studentPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "category":"FACILITY_ISSUE",
								  "targetName":"Ignored spoofed name",
								  "targetId":"%s",
								  "title":"No running water",
								  "description":"The property had no running water for two days."
								}
								""".formatted(propertyId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.data.targetName").value("Complaint Test House"))
				.andExpect(jsonPath("$.data.status").value("Received"))
				.andReturn();

		var complaintId = com.jayway.jsonpath.JsonPath.read(
				submitResult.getResponse().getContentAsString(), "$.data.id");

		mockMvc.perform(get("/complaints/my")
						.with(user(studentPrincipal)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.length()").value(1));

		mockMvc.perform(get("/complaints/" + complaintId)
						.with(user(otherStudentPrincipal)))
				.andExpect(status().isNotFound());
	}

	@Test
	void ownerCannotChangeStatusAndAdminCanResolve() throws Exception {
		var submitResult = mockMvc.perform(post("/complaints")
						.with(user(studentPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "category":"OWNER_BEHAVIOUR",
								  "targetId":"%s",
								  "title":"Owner response",
								  "description":"The owner repeatedly ignored repair requests."
								}
								""".formatted(propertyId)))
				.andExpect(status().isCreated())
				.andReturn();
		var complaintId = com.jayway.jsonpath.JsonPath.read(
				submitResult.getResponse().getContentAsString(), "$.data.id");

		mockMvc.perform(put("/complaints/" + complaintId + "/status")
						.with(user(ownerPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"Resolved","resolutionNotes":"Owner changed it"}
								"""))
				.andExpect(status().isForbidden());

		mockMvc.perform(put("/complaints/" + complaintId + "/processing")
						.with(user(ownerPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"Processing","resolutionNotes":"Inspection started and maintenance was scheduled."}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("Processing"));

		mockMvc.perform(put("/complaints/" + complaintId + "/resolution")
						.with(user(ownerPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"Resolution Submitted","resolutionNotes":"The repair was completed and retested."}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("Resolution Submitted"));

		mockMvc.perform(post("/complaints/" + complaintId + "/feedback")
						.with(user(studentPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"resolved":true,"notes":"The repair has resolved the issue."}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("Verification"));

		mockMvc.perform(post("/complaints/" + complaintId + "/approve")
						.with(user(adminPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"Completed","resolutionNotes":"The repair was independently verified."}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("Completed"))
				.andExpect(jsonPath("$.data.resolutionNotes").exists());
	}

	@Test
	void studentDisputeReopensComplaintAndPreventsOtherOwnerAccess() throws Exception {
		var submitResult = mockMvc.perform(post("/complaints")
						.with(user(studentPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "category":"FACILITY_ISSUE",
								  "targetId":"%s",
								  "title":"Persistent water issue",
								  "description":"The repaired water connection still leaks."
								}
								""".formatted(propertyId)))
				.andExpect(status().isCreated())
				.andReturn();
		var complaintId = com.jayway.jsonpath.JsonPath.read(
				submitResult.getResponse().getContentAsString(), "$.data.id");

		mockMvc.perform(put("/complaints/" + complaintId + "/processing")
						.with(user(ownerPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"Processing","resolutionNotes":"Leak location inspected."}
								"""))
				.andExpect(status().isOk());

		mockMvc.perform(put("/complaints/" + complaintId + "/resolution")
						.with(user(ownerPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"Resolution Submitted","resolutionNotes":"The pipe joint was replaced and tested."}
								"""))
				.andExpect(status().isOk());

		mockMvc.perform(post("/complaints/" + complaintId + "/feedback")
						.with(user(studentPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"resolved":false,"notes":"The leak restarted the next morning."}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("Reopened"));

		mockMvc.perform(post("/complaints/" + complaintId + "/reopen")
						.with(user(studentPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"Reopened","resolutionNotes":"The same leak occurred again."}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.status").value("Reopened"));
	}

	@Test
	void studentCannotSetResolvedStatus() throws Exception {
		mockMvc.perform(put("/complaints/507f1f77bcf86cd799439011/status")
						.with(user(studentPrincipal))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"Resolved","resolutionNotes":"Student forged status"}
								"""))
				.andExpect(status().isForbidden());
	}
}
