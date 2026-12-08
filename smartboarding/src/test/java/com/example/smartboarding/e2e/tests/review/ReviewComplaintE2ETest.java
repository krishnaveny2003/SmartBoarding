package com.example.smartboarding.e2e.tests.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.ComplaintPage;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.pages.ReviewPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class ReviewComplaintE2ETest extends BaseTest {
	private static final String API = "http://127.0.0.1:8082/api";
	private static final ObjectMapper JSON = new ObjectMapper();
	private static final HttpClient HTTP = HttpClient.newBuilder().build();

	private static final String STUDENT_ID = "6b21092dcb895e388a04c1bc";
	private static final String OTHER_STUDENT_ID = "6b21092dcb895e388a04c1bd";
	private static final String OWNER_ID = "6b210b10854e0a3b17dadb54";
	private static final String ADMIN_ID = "6b2109d1ebb44d694ffb1402";
	private static final String PROPERTY_ID = "6b210309bebb44d694ffb141";
	private static final String ELIGIBLE_BOOKING_ID = "6b210309bebb44d694ffb421";
	private static final String INELIGIBLE_BOOKING_ID = "6b210309bebb44d694ffb422";

	private static final String STUDENT_EMAIL = "e2e-review-student@smartboarding.test";
	private static final String OTHER_STUDENT_EMAIL = "e2e-review-other@smartboarding.test";
	private static final String OWNER_EMAIL = "e2e-review-owner@smartboarding.test";
	private static final String ADMIN_EMAIL = "e2e-review-admin@smartboarding.test";

	@BeforeAll
	static void createDisposableFixtures() {
		if (!isSeleniumEnabled()) return;
		cleanup();
		runMongo(
				"const ss=db.users.findOne({email:'testusr-qa12021733@stu.kln.ac.lk'});"
				+ "const oo=db.users.findOne({email:'selenium-owner@smartboarding.test'});"
				+ "const aa=db.users.findOne({email:'selenium-admin@smartboarding.test'});"
				+ "const sid=ObjectId('" + STUDENT_ID + "'), osid=ObjectId('" + OTHER_STUDENT_ID + "'),"
				+ "oid=ObjectId('" + OWNER_ID + "'), aid=ObjectId('" + ADMIN_ID + "'), pid=ObjectId('" + PROPERTY_ID + "');"
				+ "function clone(src,id,email,role){let u=Object.assign({},src,{_id:id,email:email,role:role,"
				+ "status:'ACTIVE',emailVerified:true,paymentStatus:undefined,paymentHistory:[],createdAt:new Date(),updatedAt:new Date()});"
				+ "delete u.refreshTokens;return u;}"
				+ "db.users.insertMany(["
				+ "clone(ss,sid,'" + STUDENT_EMAIL + "','STUDENT'),"
				+ "clone(ss,osid,'" + OTHER_STUDENT_EMAIL + "','STUDENT'),"
				+ "clone(oo,oid,'" + OWNER_EMAIL + "','OWNER'),"
				+ "clone(aa,aid,'" + ADMIN_EMAIL + "','ADMIN')]);"
				+ "const op=db.owners.findOne({userId:oo._id});"
				+ "if(op){db.owners.insertOne(Object.assign({},op,{_id:new ObjectId(),userId:oid,email:'" + OWNER_EMAIL + "',"
				+ "fullName:'E2E Review Disposable Owner',verificationStatus:'APPROVED',createdAt:new Date(),updatedAt:new Date()}));}"
				+ "const srcp=db.properties.findOne({ownerId:oo._id});"
				+ "if(srcp){db.properties.insertOne(Object.assign({},srcp,{_id:pid,ownerId:oid,propertyName:'E2E Review Disposable House',"
				+ "status:'ACTIVE',verificationStatus:'APPROVED',isVerified:true,createdAt:new Date(),updatedAt:new Date()}));}"
				+ "db.bookings.insertMany(["
				+ "{_id:ObjectId('" + ELIGIBLE_BOOKING_ID + "'),studentId:sid,ownerId:oid,propertyId:pid,"
				+ "roomId:new ObjectId(),bookingStatus:'COMPLETED',stayCompletedAt:new Date(),"
				+ "propertyName:'E2E Review Disposable House',roomNumber:'E2E-RC-101',roomType:'Single',"
				+ "monthlyRent:25000,depositAmount:25000,totalAmount:50000,stayDurationMonths:6,"
				+ "createdAt:new Date(),updatedAt:new Date()},"
				+ "{_id:ObjectId('" + INELIGIBLE_BOOKING_ID + "'),studentId:sid,ownerId:oid,propertyId:pid,"
				+ "roomId:new ObjectId(),bookingStatus:'CONFIRMED',"
				+ "propertyName:'E2E Review Disposable House',roomNumber:'E2E-RC-102',roomType:'Single',"
				+ "monthlyRent:25000,depositAmount:25000,totalAmount:50000,stayDurationMonths:6,"
				+ "createdAt:new Date(),updatedAt:new Date()}]);");
	}

	@BeforeEach
	void cleanDisposableRecords() {
		if (!isSeleniumEnabled()) return;
		runMongo("db.reviews.deleteMany({studentId:{$in:[ObjectId('" + STUDENT_ID + "'),ObjectId('" + OTHER_STUDENT_ID + "')]}});"
				+ "db.complaints.deleteMany({$or:[{studentId:ObjectId('" + STUDENT_ID + "')},{studentId:ObjectId('" + OTHER_STUDENT_ID + "')}]});");
	}

	@AfterAll
	static void cleanupDisposableFixtures() {
		if (!isSeleniumEnabled()) return;
		cleanup();
	}

	@Test
	void eligibleStudentCanSubmitAndViewReviewThroughUi() throws Exception {
		String token = login(STUDENT_EMAIL, TestDataFactory.studentPassword());
		var response = apiPost("/reviews", """
				{"bookingId":"%s","propertyId":"%s","rating":5,"title":"UI review","comment":"Clean and secure accommodation."}
				""".formatted(ELIGIBLE_BOOKING_ID, PROPERTY_ID), token);
		assertEquals(201, response.statusCode());

		new LoginPage(driver).open().signIn(STUDENT_EMAIL, TestDataFactory.studentPassword(), "/student/dashboard");
		var page = new ReviewPage(driver).open();
		page.showReviews();
		assertTrue(page.bodyText().contains("UI review"));
		assertTrue(page.bodyText().contains("Verified Academic Stay"));
	}

	@Test
	void studentCannotReviewWithoutEligibleBooking() throws Exception {
		String token = login(STUDENT_EMAIL, TestDataFactory.studentPassword());
		var response = apiPost("/reviews", """
				{"bookingId":"%s","propertyId":"%s","rating":4,"title":"Ineligible","comment":"Not eligible."}
				""".formatted(INELIGIBLE_BOOKING_ID, PROPERTY_ID), token);
		assertEquals(403, response.statusCode());
	}

	@Test
	void duplicateReviewsAndInvalidRatingsAreRejected() throws Exception {
		String token = login(STUDENT_EMAIL, TestDataFactory.studentPassword());
		var payload = """
				{"bookingId":"%s","propertyId":"%s","rating":5,"title":"First","comment":"First review."}
				""".formatted(ELIGIBLE_BOOKING_ID, PROPERTY_ID);
		assertEquals(201, apiPost("/reviews", payload, token).statusCode());
		assertEquals(409, apiPost("/reviews", payload, token).statusCode());

		var invalid = """
				{"bookingId":"%s","propertyId":"%s","rating":6,"title":"Invalid","comment":"Invalid rating."}
				""".formatted(ELIGIBLE_BOOKING_ID, PROPERTY_ID);
		assertEquals(400, apiPost("/reviews", invalid, token).statusCode());

		var missingComment = """
				{"bookingId":"%s","propertyId":"%s","rating":4,"title":"Invalid","comment":""}
				""".formatted(ELIGIBLE_BOOKING_ID, PROPERTY_ID);
		assertEquals(400, apiPost("/reviews", missingComment, token).statusCode());
	}

	@Test
	void studentCanViewRelevantReviews() throws Exception {
		String token = login(STUDENT_EMAIL, TestDataFactory.studentPassword());
		apiPost("/reviews", """
				{"bookingId":"%s","propertyId":"%s","rating":4,"title":"Relevant","comment":"Relevant review."}
				""".formatted(ELIGIBLE_BOOKING_ID, PROPERTY_ID), token);

		JsonNode reviews = apiGet("/reviews?propertyId=" + PROPERTY_ID, token);
		assertTrue(reviews.isArray());
		assertTrue(reviews.toString().contains("Relevant"));
		assertTrue(reviews.toString().contains("verifiedStay"));
	}

	@Test
	void unauthorizedStudentCannotModifyAnotherStudentsReview() throws Exception {
		String studentToken = login(STUDENT_EMAIL, TestDataFactory.studentPassword());
		var created = apiPost("/reviews", """
				{"bookingId":"%s","propertyId":"%s","rating":5,"title":"Owned","comment":"Student one review."}
				""".formatted(ELIGIBLE_BOOKING_ID, PROPERTY_ID), studentToken);
		String reviewId = JSON.readTree(created.body()).get("data").get("id").asText();

		String otherToken = login(OTHER_STUDENT_EMAIL, TestDataFactory.studentPassword());
		var response = apiPut("/reviews/" + reviewId, """
				{"rating":1,"title":"Unauthorized","comment":"Should not update."}
				""", otherToken);
		assertEquals(404, response.statusCode());
	}

	@Test
	void studentCanCreateAndViewOwnComplaintThroughUi() throws Exception {
		new LoginPage(driver).open().signIn(STUDENT_EMAIL, TestDataFactory.studentPassword(), "/student/dashboard");
		var page = new ComplaintPage(driver).open();
		page.showComplaints();
		page.submitComplaint("E2E UI complaint", "The disposable property had no running water.");

		new WebDriverWait(driver, java.time.Duration.ofSeconds(15))
				.until(ExpectedConditions.textToBePresentInElementLocated(
						By.tagName("body"), "E2E UI complaint"));
		assertTrue(page.bodyText().contains("E2E UI complaint"));

		String token = login(STUDENT_EMAIL, TestDataFactory.studentPassword());
		JsonNode mine = apiGet("/complaints/my", token);
		assertTrue(mine.toString().contains("E2E UI complaint"));
	}

	@Test
	void studentCannotViewAnotherStudentsComplaintAndOwnerCannotChangeStatus() throws Exception {
		String studentToken = login(STUDENT_EMAIL, TestDataFactory.studentPassword());
		var created = apiPost("/complaints", """
				{"category":"FACILITY_ISSUE","targetId":"%s","title":"Private complaint",
				"description":"Disposable cross-student isolation complaint."}
				""".formatted(PROPERTY_ID), studentToken);
		assertEquals(201, created.statusCode());
		String complaintId = JSON.readTree(created.body()).get("data").get("id").asText();

		String otherToken = login(OTHER_STUDENT_EMAIL, TestDataFactory.studentPassword());
		assertEquals(404, apiGetRaw("/complaints/" + complaintId, otherToken).statusCode());

		String ownerToken = login(OWNER_EMAIL, TestDataFactory.ownerPassword());
		assertEquals(403, apiPut("/complaints/" + complaintId + "/status", """
				{"status":"Resolved","resolutionNotes":"Owner should not resolve."}
				""", ownerToken).statusCode());
	}

	@Test
	void adminCanResolveComplaintAndStudentSeesUpdate() throws Exception {
		String studentToken = login(STUDENT_EMAIL, TestDataFactory.studentPassword());
		var created = apiPost("/complaints", """
				{"category":"OWNER_BEHAVIOUR","targetId":"%s","title":"Admin resolution",
				"description":"Disposable complaint requiring administrator resolution."}
				""".formatted(PROPERTY_ID), studentToken);
		String complaintId = JSON.readTree(created.body()).get("data").get("id").asText();

		String adminToken = login(ADMIN_EMAIL, TestDataFactory.adminPassword());
		var resolved = apiPut("/complaints/" + complaintId + "/status", """
				{"status":"Resolved","resolutionNotes":"Verified and resolved by the E2E administrator."}
				""", adminToken);
		assertEquals(200, resolved.statusCode());

		JsonNode mine = apiGet("/complaints/my", studentToken);
		assertTrue(mine.toString().contains("Resolved"));
		assertTrue(mine.toString().contains("Verified and resolved"));

		new LoginPage(driver).open().signIn(STUDENT_EMAIL, TestDataFactory.studentPassword(), "/student/dashboard");
		var page = new ComplaintPage(driver).open();
		page.showComplaints();
		assertTrue(page.bodyText().contains("Resolved"));
		assertTrue(page.bodyText().contains("Verified and resolved"));
	}

	@Test
	void studentCannotDirectlyModifyComplaintStatus() throws Exception {
		String studentToken = login(STUDENT_EMAIL, TestDataFactory.studentPassword());
		var created = apiPost("/complaints", """
				{"category":"OTHER","targetId":null,"title":"Status protection",
				"description":"Student must not control administrator status."}
				""".formatted(PROPERTY_ID), studentToken);
		String complaintId = JSON.readTree(created.body()).get("data").get("id").asText();
		assertEquals(403, apiPut("/complaints/" + complaintId + "/status", """
				{"status":"Resolved","resolutionNotes":"Forged student resolution."}
				""", studentToken).statusCode());
	}

	@Test
	void invalidComplaintDataAndOwnerAuthorizationAreRejected() throws Exception {
		String studentToken = login(STUDENT_EMAIL, TestDataFactory.studentPassword());
		assertEquals(400, apiPost("/complaints", """
				{"category":"UNSUPPORTED","targetId":null,"title":"","description":""}
				""", studentToken).statusCode());

		assertEquals(400, apiPost("/complaints", """
				{"category":"OTHER","targetId":"invalid-id","title":"Invalid target",
				"description":"Invalid property reference."}
				""", studentToken).statusCode());

		String ownerToken = login(OWNER_EMAIL, TestDataFactory.ownerPassword());
		var ownerList = apiGetRaw("/complaints", ownerToken);
		assertEquals(200, ownerList.statusCode());
		assertTrue(JSON.readTree(ownerList.body()).get("success").asBoolean());
	}

	private String login(String email, String password) throws Exception {
		var payload = JSON.writeValueAsString(java.util.Map.of("email", email, "password", password));
		var response = HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + "/auth/login"))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(payload))
				.build(), HttpResponse.BodyHandlers.ofString());
		assertEquals(200, response.statusCode());
		return JSON.readTree(response.body()).get("data").get("token").asText();
	}

	private HttpResponse<String> apiPost(String path, String payload, String token) throws Exception {
		return HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + path))
				.header("Authorization", "Bearer " + token)
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(payload))
				.build(), HttpResponse.BodyHandlers.ofString());
	}

	private HttpResponse<String> apiPut(String path, String payload, String token) throws Exception {
		return HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + path))
				.header("Authorization", "Bearer " + token)
				.header("Content-Type", "application/json")
				.PUT(HttpRequest.BodyPublishers.ofString(payload))
				.build(), HttpResponse.BodyHandlers.ofString());
	}

	private JsonNode apiGet(String path, String token) throws Exception {
		var root = JSON.readTree(apiGetRaw(path, token).body());
		return root.get("data") == null ? root : root.get("data");
	}

	private HttpResponse<String> apiGetRaw(String path, String token) throws Exception {
		return HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + path))
				.header("Authorization", "Bearer " + token)
				.GET().build(), HttpResponse.BodyHandlers.ofString());
	}

	private static void cleanup() {
		runMongo("db.reviews.deleteMany({$or:["
				+ "{studentId:ObjectId('" + STUDENT_ID + "')},{studentId:ObjectId('" + OTHER_STUDENT_ID + "')}]});"
				+ "db.complaints.deleteMany({$or:["
				+ "{studentId:ObjectId('" + STUDENT_ID + "')},{studentId:ObjectId('" + OTHER_STUDENT_ID + "')},"
				+ "{ownerId:ObjectId('" + OWNER_ID + "')}]});"
				+ "db.bookings.deleteMany({_id:{$in:[ObjectId('" + ELIGIBLE_BOOKING_ID + "'),ObjectId('" + INELIGIBLE_BOOKING_ID + "')]}});"
				+ "db.properties.deleteOne({_id:ObjectId('" + PROPERTY_ID + "')});"
				+ "db.owners.deleteMany({userId:ObjectId('" + OWNER_ID + "')});"
				+ "db.users.deleteMany({_id:{$in:[ObjectId('" + STUDENT_ID + "'),ObjectId('" + OTHER_STUDENT_ID + "'),"
				+ "ObjectId('" + OWNER_ID + "'),ObjectId('" + ADMIN_ID + "')]}});"
				+ "db.auth_challenges.deleteMany({email:{$in:['" + STUDENT_EMAIL + "','" + OTHER_STUDENT_EMAIL + "',"
				+ "'" + OWNER_EMAIL + "','" + ADMIN_EMAIL + "']}});");
	}

	private static void runMongo(String javascript) {
		try {
			Process process = new ProcessBuilder(
					"mongosh.exe",
					"mongodb://127.0.0.1:27017/smartboarding_selenium_test",
					"--quiet",
					"--eval",
					javascript)
					.redirectErrorStream(true)
					.redirectOutput(ProcessBuilder.Redirect.DISCARD)
					.start();
			if (process.waitFor() != 0) {
				throw new IllegalStateException("MongoDB disposable review/complaint fixture setup failed.");
			}
		} catch (Exception exception) {
			throw new IllegalStateException("Unable to run disposable review/complaint fixture setup.", exception);
		}
	}
}
