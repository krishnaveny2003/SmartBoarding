package com.example.smartboarding.e2e.tests.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.AdminPropertyPage;
import com.example.smartboarding.e2e.pages.AdminVerificationPage;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class AdminModerationE2ETest extends BaseTest {
	private static final String API = "http://127.0.0.1:8082/api";
	private static final ObjectMapper JSON = new ObjectMapper();
	private static final HttpClient HTTP = HttpClient.newBuilder().build();

	private static final String MALE_STUDENT_ID = "6b22092dcb895e388a04c1bc";
	private static final String FEMALE_STUDENT_ID = "6b22092dcb895e388a04c1bd";
	private static final String APPROVED_OWNER_ID = "6b220b10854e0a3b17dadb54";
	private static final String PENDING_OWNER_ID = "6b220b10854e0a3b17dadb55";
	private static final String REJECTED_OWNER_ID = "6b220b10854e0a3b17dadb56";
	private static final String ADMIN_ID = "6b2209d1ebb44d694ffb1402";
	private static final String MALE_PROPERTY_ID = "6b220309bebb44d694ffb141";
	private static final String FEMALE_PROPERTY_ID = "6b220309bebb44d694ffb142";
	private static final String REJECTED_PROPERTY_ID = "6b220309bebb44d694ffb143";
	private static final String MALE_ROOM_ID = "6b220409bebb44d694ffb151";
	private static final String APPROVED_VERIFICATION_ID = "6b220509bebb44d694ffb161";
	private static final String REJECTED_VERIFICATION_ID = "6b220509bebb44d694ffb162";
	private static final String BILL_EVIDENCE_ID = "6b220509bebb44d694ffb171";
	private static final String NIC_EVIDENCE_ID = "6b220509bebb44d694ffb172";
	private static final String DEED_EVIDENCE_ID = "6b220509bebb44d694ffb173";

	private static final String MALE_STUDENT_EMAIL = "e2e-moderation-male@smartboarding.test";
	private static final String FEMALE_STUDENT_EMAIL = "e2e-moderation-female@smartboarding.test";
	private static final String APPROVED_OWNER_EMAIL = "e2e-moderation-approved@smartboarding.test";
	private static final String PENDING_OWNER_EMAIL = "e2e-moderation-pending@smartboarding.test";
	private static final String REJECTED_OWNER_EMAIL = "e2e-moderation-rejected@smartboarding.test";
	private static final String ADMIN_EMAIL = "e2e-moderation-admin@smartboarding.test";

	@BeforeAll
	static void createDisposableFixtures() {
		if (!isSeleniumEnabled()) return;
		cleanup();
		runMongo(
				"const ms=db.users.findOne({email:'testusr-qa12021733@stu.kln.ac.lk'});"
				+ "const aa=db.users.findOne({email:'selenium-admin@smartboarding.test'});"
				+ "const oo=db.users.findOne({email:'selenium-owner@smartboarding.test'});"
				+ "const maleId=ObjectId('" + MALE_STUDENT_ID + "'), femaleId=ObjectId('" + FEMALE_STUDENT_ID + "'),"
				+ "approvedId=ObjectId('" + APPROVED_OWNER_ID + "'), pendingId=ObjectId('" + PENDING_OWNER_ID + "'),"
				+ "rejectedId=ObjectId('" + REJECTED_OWNER_ID + "'), adminId=ObjectId('" + ADMIN_ID + "');"
				+ "function clone(src,id,email,fullName,role,status,gender){let u=Object.assign({},src,{_id:id,email:email,fullName:fullName,role:role,"
				+ "status:status,emailVerified:true,paymentStatus:undefined,paymentHistory:[],gender:gender,"
				+ "createdAt:new Date(),updatedAt:new Date()});delete u.refreshTokens;return u;}"
				+ "db.users.insertMany(["
				+ "clone(ms,maleId,'" + MALE_STUDENT_EMAIL + "','E2E Moderation Male Student','STUDENT','ACTIVE','MALE'),"
				+ "clone(ms,femaleId,'" + FEMALE_STUDENT_EMAIL + "','E2E Moderation Female Student','STUDENT','ACTIVE','FEMALE'),"
				+ "clone(oo,approvedId,'" + APPROVED_OWNER_EMAIL + "','E2E Moderation Approved Owner','OWNER','ACTIVE',null),"
				+ "clone(oo,pendingId,'" + PENDING_OWNER_EMAIL + "','E2E Moderation Pending Owner','OWNER','ACTIVE',null),"
				+ "clone(oo,rejectedId,'" + REJECTED_OWNER_EMAIL + "','E2E Moderation Rejected Owner','OWNER','ACTIVE',null),"
				+ "clone(aa,adminId,'" + ADMIN_EMAIL + "','E2E Moderation Admin','ADMIN','ACTIVE',null)]);"
				+ "db.owners.insertMany(["
				+ "{_id:new ObjectId(),userId:approvedId,email:'" + APPROVED_OWNER_EMAIL + "',fullName:'E2E Moderation Approved Owner',"
				+ "phone:'+94 77 111 1111',nicNumber:'E2E-MOD-APPROVED',verificationStatus:'APPROVED',"
				+ "address:'Approved address',createdAt:new Date(),updatedAt:new Date()},"
				+ "{_id:new ObjectId(),userId:pendingId,email:'" + PENDING_OWNER_EMAIL + "',fullName:'E2E Moderation Pending Owner',"
				+ "phone:'+94 77 222 2222',nicNumber:'E2E-MOD-PENDING',verificationStatus:'PENDING',"
				+ "address:'Pending address',createdAt:new Date(),updatedAt:new Date()},"
				+ "{_id:new ObjectId(),userId:rejectedId,email:'" + REJECTED_OWNER_EMAIL + "',fullName:'E2E Moderation Rejected Owner',"
				+ "phone:'+94 77 333 3333',nicNumber:'E2E-MOD-REJECTED',verificationStatus:'REJECTED',"
				+ "address:'Rejected address',createdAt:new Date(),updatedAt:new Date()}]);"
				+ "const now=new Date();"
				+ "db.verification_requests.insertMany(["
				+ "{_id:ObjectId('" + APPROVED_VERIFICATION_ID + "'),ownerId:pendingId,propertyId:ObjectId('" + MALE_PROPERTY_ID + "'),"
				+ "electricityBillNumber:'E2E-BILL-PENDING',electricityBillImageUrl:ObjectId('" + BILL_EVIDENCE_ID + "').toHexString(),"
				+ "nicImageUrl:ObjectId('" + NIC_EVIDENCE_ID + "').toHexString(),houseDeedImageUrl:ObjectId('" + DEED_EVIDENCE_ID + "').toHexString(),submittedAddress:'Pending address',"
				+ "status:'PENDING',submittedAt:now},"
				+ "{_id:ObjectId('" + REJECTED_VERIFICATION_ID + "'),ownerId:rejectedId,propertyId:ObjectId('" + REJECTED_PROPERTY_ID + "'),"
				+ "electricityBillNumber:'E2E-BILL-REJECTED',electricityBillImageUrl:'e2e-bill-rejected',"
				+ "nicImageUrl:'e2e-nic-rejected',houseDeedImageUrl:'e2e-deed-rejected',submittedAddress:'Rejected address',"
				+ "status:'PENDING',submittedAt:now}]);"
				+ "const evidence='iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+a0u8AAAAASUVORK5CYII=';"
				+ "const evidenceIds=['" + BILL_EVIDENCE_ID + "','" + NIC_EVIDENCE_ID + "','" + DEED_EVIDENCE_ID + "'];"
				+ "db.verification_uploads.insertMany(evidenceIds.map((id,index)=>({_id:ObjectId(id),ownerId:pendingId,"
				+ "purpose:['utility-bills','nic','house-deeds'][index],storagePath:null,contentType:'image/png',"
				+ "verificationId:ObjectId('" + APPROVED_VERIFICATION_ID + "'),uploadedAt:now,expiresAt:null})));"
				+ "db.fs.files.insertMany(evidenceIds.map((id,index)=>({_id:ObjectId(id),length:68,chunkSize:261120,"
				+ "uploadDate:now,filename:'e2e-evidence-'+index+'.png',metadata:{contentType:'image/png'}})));"
				+ "db.fs.chunks.insertMany(evidenceIds.map(id=>({files_id:ObjectId(id),n:0,data:BinData(0,evidence)})));"
				+ "db.properties.insertMany(["
				+ "{_id:ObjectId('" + MALE_PROPERTY_ID + "'),ownerId:approvedId,propertyName:'E2E Approved Male House',"
				+ "propertyType:'BOARDING_HOUSE',description:'E2E male-only approved property',address:'E2E Male Address',"
				+ "city:'Kelaniya',nearestUniversity:'University of Kelaniya',genderType:'MALE',monthlyRent:NumberDecimal('25000'),"
				+ "depositAmount:NumberDecimal('25000'),latitude:6.9271,longitude:79.8612,status:'ACTIVE',moderationStatus:'APPROVED',"
				+ "amenities:[],createdAt:now,updatedAt:now},"
				+ "{_id:ObjectId('" + FEMALE_PROPERTY_ID + "'),ownerId:approvedId,propertyName:'E2E Approved Female House',"
				+ "propertyType:'BOARDING_HOUSE',description:'E2E female-only approved property',address:'E2E Female Address',"
				+ "city:'Kelaniya',nearestUniversity:'University of Kelaniya',genderType:'FEMALE',monthlyRent:NumberDecimal('26000'),"
				+ "depositAmount:NumberDecimal('26000'),latitude:6.9271,longitude:79.8612,status:'ACTIVE',moderationStatus:'APPROVED',"
				+ "amenities:[],createdAt:now,updatedAt:now},"
				+ "{_id:ObjectId('" + REJECTED_PROPERTY_ID + "'),ownerId:rejectedId,propertyName:'E2E Rejected Owner House',"
				+ "propertyType:'BOARDING_HOUSE',description:'E2E rejected-owner property',address:'E2E Rejected Address',"
				+ "city:'Kelaniya',nearestUniversity:'University of Kelaniya',genderType:'FEMALE',monthlyRent:NumberDecimal('27000'),"
				+ "depositAmount:NumberDecimal('27000'),latitude:6.9271,longitude:79.8612,status:'ACTIVE',moderationStatus:'APPROVED',"
				+ "amenities:[],createdAt:now,updatedAt:now}]);"
				+ "db.rooms.insertOne({_id:ObjectId('" + MALE_ROOM_ID + "'),propertyId:ObjectId('" + MALE_PROPERTY_ID + "'),"
				+ "ownerId:approvedId,roomNumber:'E2E-MOD-101',type:'Single',totalBeds:2,pricePerBed:NumberDecimal('25000'),"
				+ "hasAttachedBath:true,facilities:[],description:'E2E moderation room',floorNumber:1,status:'ACTIVE',"
				+ "images:[],bedReservations:[],createdAt:now,updatedAt:now});");
	}

	@BeforeEach
	void resetDisposableModerationRecords() {
		if (!isSeleniumEnabled()) return;
		runMongo("db.bookings.deleteMany({specialNotes:/^E2E-MOD-/});"
				+ "db.audit_logs.deleteMany({target:/E2E Moderation/});"
				+ "db.properties.updateMany({_id:{$in:[ObjectId('" + MALE_PROPERTY_ID + "'),ObjectId('" + FEMALE_PROPERTY_ID + "')]}},"
				+ "{$set:{ownerId:ObjectId('" + APPROVED_OWNER_ID + "'),status:'ACTIVE',moderationStatus:'APPROVED',updatedAt:new Date()}});"
				+ "db.properties.updateOne({_id:ObjectId('" + REJECTED_PROPERTY_ID + "')},{$set:{status:'ACTIVE',moderationStatus:'APPROVED'}});"
				+ "db.owners.updateOne({userId:ObjectId('" + PENDING_OWNER_ID + "')},{$set:{verificationStatus:'PENDING',verifiedBy:null,verifiedAt:null}});"
				+ "db.owners.updateOne({userId:ObjectId('" + REJECTED_OWNER_ID + "')},{$set:{verificationStatus:'REJECTED'}});"
				+ "db.users.updateOne({_id:ObjectId('" + PENDING_OWNER_ID + "')},{$set:{status:'ACTIVE'}});"
				+ "db.users.updateOne({_id:ObjectId('" + REJECTED_OWNER_ID + "')},{$set:{status:'ACTIVE'}});"
				+ "db.verification_requests.updateOne({_id:ObjectId('" + APPROVED_VERIFICATION_ID + "')},"
				+ "{$set:{status:'PENDING',adminRemarks:null,reviewedBy:null,reviewedAt:null}});"
				+ "db.verification_requests.updateOne({_id:ObjectId('" + REJECTED_VERIFICATION_ID + "')},"
				+ "{$set:{status:'PENDING',adminRemarks:null,reviewedBy:null,reviewedAt:null}});");
	}

	@AfterAll
	static void cleanupDisposableFixtures() {
		if (!isSeleniumEnabled()) return;
		cleanup();
	}

	@Test
	void adminCanViewPendingVerificationQueueAndEvidenceThroughUi() throws Exception {
		String adminToken = login(ADMIN_EMAIL, TestDataFactory.adminPassword());
		JsonNode queue = apiGet("/verification/queue", adminToken);
		boolean found = false;
		for (JsonNode item : queue) {
			if (item.get("ownerId").asText().equals(PENDING_OWNER_ID)) {
				found = true;
				assertEquals("Pending", item.get("status").asText());
				assertEquals("E2E-BILL-PENDING", item.get("electricityAccount").asText());
				assertEquals(BILL_EVIDENCE_ID, item.get("documentUrl").asText());
			}
		}
		assertTrue(found);

		new LoginPage(driver).open().signIn(ADMIN_EMAIL, TestDataFactory.adminPassword(), "/admin/dashboard");
		var verificationPage = new AdminVerificationPage(driver).open();
		assertTrue(verificationPage.containsDisposableOwner());
		assertTrue(verificationPage.canInspectDisposableEvidence());
	}

	@Test
	void adminCanApprovePendingOwnerAndAuditPersists() throws Exception {
		String adminToken = login(ADMIN_EMAIL, TestDataFactory.adminPassword());
		var reviewed = apiPost("/verification/" + APPROVED_VERIFICATION_ID + "/review", """
				{"action":"Approved","reviewNotes":"Disposable evidence approved for E2E verification."}
				""", adminToken);
		assertEquals(200, reviewed.statusCode());
		assertEquals("Approved", JSON.readTree(reviewed.body()).get("data").get("status").asText());

		JsonNode audit = apiGet("/admin/audit-logs", adminToken);
		assertTrue(audit.toString().contains("OWNER_VERIFICATION_APPROVED"));
		assertEquals("APPROVED", runMongoValue(
				"db.owners.findOne({userId:ObjectId('" + PENDING_OWNER_ID + "')}).verificationStatus"));
		new LoginPage(driver).open().signIn(ADMIN_EMAIL, TestDataFactory.adminPassword(), "/admin/dashboard");
		assertTrue(new AdminVerificationPage(driver).open()
				.showsStatusForOwner("E2E Moderation Pending Owner", "Approved"));
	}

	@Test
	void adminCanRejectPendingOwnerAndStatusPersists() throws Exception {
		String adminToken = login(ADMIN_EMAIL, TestDataFactory.adminPassword());
		var reviewed = apiPost("/verification/" + REJECTED_VERIFICATION_ID + "/review", """
				{"action":"Rejected","reviewNotes":"Disposable evidence rejected for E2E verification."}
				""", adminToken);
		assertEquals(200, reviewed.statusCode());
		assertEquals("Rejected", JSON.readTree(reviewed.body()).get("data").get("status").asText());
		assertEquals("REJECTED", runMongoValue(
				"db.owners.findOne({userId:ObjectId('" + REJECTED_OWNER_ID + "')}).verificationStatus"));
		new LoginPage(driver).open().signIn(ADMIN_EMAIL, TestDataFactory.adminPassword(), "/admin/dashboard");
		assertTrue(new AdminVerificationPage(driver).open()
				.showsStatusForOwner("E2E Moderation Rejected Owner", "Rejected"));
	}

	@Test
	void unauthorizedUsersCannotAccessVerificationAdminActions() throws Exception {
		String studentToken = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		assertEquals(403, apiGetRaw("/verification/queue", studentToken).statusCode());
		assertEquals(403, apiPostRaw("/verification/" + APPROVED_VERIFICATION_ID + "/review", """
				{"action":"Approved","reviewNotes":"Unauthorized student action."}
				""", studentToken).statusCode());

		String ownerToken = login(APPROVED_OWNER_EMAIL, TestDataFactory.ownerPassword());
		assertEquals(403, apiGetRaw("/verification/queue", ownerToken).statusCode());
		assertEquals(403, apiGetRaw("/admin/owners", ownerToken).statusCode());
	}

	@Test
	void adminCanViewAllPropertyModerationListings() throws Exception {
		String adminToken = login(ADMIN_EMAIL, TestDataFactory.adminPassword());
		JsonNode properties = apiGet("/properties", adminToken);
		assertTrue(properties.isArray());
		String text = properties.toString();
		assertTrue(text.contains("E2E Approved Male House"));
		assertTrue(text.contains("E2E Rejected Owner House"));

		new LoginPage(driver).open().signIn(ADMIN_EMAIL, TestDataFactory.adminPassword(), "/admin/dashboard");
		assertTrue(new AdminPropertyPage(driver).open().isOpen());
	}

	@Test
	void adminCanChangeListingStatusWithoutChangingModerationOrOwnerVerification() throws Exception {
		String adminToken = login(ADMIN_EMAIL, TestDataFactory.adminPassword());
		var suspended = apiPut("/admin/properties/" + MALE_PROPERTY_ID + "/status", """
				{"status":"Suspended"}
				""", adminToken);
		assertEquals(200, suspended.statusCode());
		assertEquals("Suspended", JSON.readTree(suspended.body()).get("data").get("status").asText());
		assertEquals("APPROVED", runMongoValue(
				"db.properties.findOne({_id:ObjectId('" + MALE_PROPERTY_ID + "')}).moderationStatus"));

		var activated = apiPut("/admin/properties/" + MALE_PROPERTY_ID + "/status", """
				{"status":"Active"}
				""", adminToken);
		assertEquals(200, activated.statusCode());
		assertEquals("Active", JSON.readTree(activated.body()).get("data").get("status").asText());
		assertEquals("APPROVED", runMongoValue(
				"db.owners.findOne({userId:ObjectId('" + APPROVED_OWNER_ID + "')}).verificationStatus"));
	}

	@Test
	void approvedOwnerCanActivateAndDeactivateProperty() throws Exception {
		String ownerToken = login(APPROVED_OWNER_EMAIL, TestDataFactory.ownerPassword());
		runMongo("db.properties.updateOne({_id:ObjectId('" + MALE_PROPERTY_ID + "')},{$set:{status:'HIDDEN'}});");
		var activated = apiPatch("/properties/" + MALE_PROPERTY_ID + "/activate", ownerToken);
		assertEquals(200, activated.statusCode(), activated.body());
		assertEquals("ACTIVE", runMongoValue(
				"db.properties.findOne({_id:ObjectId('" + MALE_PROPERTY_ID + "')}).status"));

		var hidden = apiPatch("/properties/" + MALE_PROPERTY_ID + "/deactivate", ownerToken);
		assertEquals(200, hidden.statusCode());
		assertEquals("HIDDEN", runMongoValue(
				"db.properties.findOne({_id:ObjectId('" + MALE_PROPERTY_ID + "')}).status"));
	}

	@Test
	void unverifiedOwnerCannotActivateProperty() throws Exception {
		String pendingToken = login(PENDING_OWNER_EMAIL, TestDataFactory.ownerPassword());
		runMongo("db.properties.updateOne({_id:ObjectId('" + MALE_PROPERTY_ID
				+ "')},{$set:{ownerId:ObjectId('" + PENDING_OWNER_ID + "'),status:'HIDDEN'}});");
		var response = apiPatch("/properties/" + MALE_PROPERTY_ID + "/activate", pendingToken);
		assertTrue(response.statusCode() == 403 || response.statusCode() == 404, response.body());
	}

	@Test
	void verifiedActivePropertiesRemainVisibleToMaleAndFemaleStudents() throws Exception {
		String maleToken = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		String femaleToken = login(FEMALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		JsonNode maleView = apiGet("/properties", maleToken);
		JsonNode femaleView = apiGet("/properties", femaleToken);
		assertTrue(maleView.toString().contains("E2E Approved Male House"));
		assertTrue(maleView.toString().contains("E2E Approved Female House"));
		assertTrue(femaleView.toString().contains("E2E Approved Male House"));
		assertTrue(femaleView.toString().contains("E2E Approved Female House"));
		assertTrue(!femaleView.toString().contains("E2E Rejected Owner House"));
	}

	@Test
	void genderCompatibilityIsEnforcedAtBookingWithoutDiscoveryHiding() throws Exception {
		String femaleToken = login(FEMALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		JsonNode discovery = apiGet("/properties", femaleToken);
		assertTrue(discovery.toString().contains("E2E Approved Male House"));

		var booking = apiPost("/bookings", """
				{"propertyId":"%s","roomId":"%s","bedId":"%s-bed-1",
				"moveInDate":"%s","stayDurationMonths":6,"specialNotes":"E2E-MOD-gender"}
				""".formatted(MALE_PROPERTY_ID, MALE_ROOM_ID, MALE_ROOM_ID,
						LocalDate.now().plusDays(1)), femaleToken);
		assertTrue(booking.statusCode() == 400 || booking.statusCode() == 403);
	}

	@Test
	void hiddenPropertyDoesNotRemainPublic() throws Exception {
		runMongo("db.properties.updateOne({_id:ObjectId('" + MALE_PROPERTY_ID + "')},{$set:{status:'HIDDEN'}});");
		String maleToken = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		JsonNode properties = apiGet("/properties", maleToken);
		assertTrue(!properties.toString().contains("E2E Approved Male House"));
		assertTrue(properties.toString().contains("E2E Approved Female House"));
	}

	@Test
	void rejectedOwnerPropertyDoesNotAppearInPublicDiscovery() throws Exception {
		String maleToken = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		JsonNode properties = apiGet("/properties", maleToken);
		assertTrue(!properties.toString().contains("E2E Rejected Owner House"));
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

	private JsonNode apiGet(String path, String token) throws Exception {
		var response = apiGetRaw(path, token);
		assertTrue(response.statusCode() >= 200 && response.statusCode() < 300);
		var root = JSON.readTree(response.body());
		return root.get("data") == null ? root : root.get("data");
	}

	private HttpResponse<String> apiGetRaw(String path, String token) throws Exception {
		return HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + path))
				.header("Authorization", "Bearer " + token)
				.GET().build(), HttpResponse.BodyHandlers.ofString());
	}

	private HttpResponse<String> apiPost(String path, String payload, String token) throws Exception {
		return HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + path))
				.header("Authorization", "Bearer " + token)
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(payload))
				.build(), HttpResponse.BodyHandlers.ofString());
	}

	private HttpResponse<String> apiPostRaw(String path, String payload, String token) throws Exception {
		return apiPost(path, payload, token);
	}

	private HttpResponse<String> apiPut(String path, String payload, String token) throws Exception {
		return HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + path))
				.header("Authorization", "Bearer " + token)
				.header("Content-Type", "application/json")
				.PUT(HttpRequest.BodyPublishers.ofString(payload))
				.build(), HttpResponse.BodyHandlers.ofString());
	}

	private HttpResponse<String> apiPatch(String path, String token) throws Exception {
		return HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + path))
				.header("Authorization", "Bearer " + token)
				.method("PATCH", HttpRequest.BodyPublishers.noBody())
				.build(), HttpResponse.BodyHandlers.ofString());
	}

	private static String runMongoValue(String expression) {
		try {
			Process process = new ProcessBuilder(
					"mongosh.exe",
					"mongodb://127.0.0.1:27017/smartboarding_selenium_test",
					"--quiet",
					"--eval",
					"var v=" + expression + "; print(v==null?'null':v);")
					.redirectErrorStream(true)
					.start();
			var output = new String(process.getInputStream().readAllBytes());
			process.waitFor();
			return output.trim();
		} catch (Exception exception) {
			throw new IllegalStateException("Unable to inspect disposable moderation fixture.", exception);
		}
	}

	private static void cleanup() {
		runMongo("db.bookings.deleteMany({specialNotes:/^E2E-MOD-/});"
				+ "const evidenceIds=['" + BILL_EVIDENCE_ID + "','" + NIC_EVIDENCE_ID + "','" + DEED_EVIDENCE_ID + "'].map(id=>ObjectId(id));"
				+ "db.verification_uploads.deleteMany({_id:{$in:evidenceIds}});"
				+ "db.fs.chunks.deleteMany({files_id:{$in:evidenceIds}});"
				+ "db.fs.files.deleteMany({_id:{$in:evidenceIds}});"
				+ "db.rooms.deleteMany({_id:ObjectId('" + MALE_ROOM_ID + "')});"
				+ "db.verification_requests.deleteMany({_id:{$in:[ObjectId('" + APPROVED_VERIFICATION_ID + "'),ObjectId('" + REJECTED_VERIFICATION_ID + "')]}});"
				+ "db.properties.deleteMany({_id:{$in:[ObjectId('" + MALE_PROPERTY_ID + "'),ObjectId('" + FEMALE_PROPERTY_ID + "'),ObjectId('" + REJECTED_PROPERTY_ID + "')]}});"
				+ "db.owners.deleteMany({userId:{$in:[ObjectId('" + APPROVED_OWNER_ID + "'),ObjectId('" + PENDING_OWNER_ID + "'),ObjectId('" + REJECTED_OWNER_ID + "')]}});"
				+ "db.users.deleteMany({_id:{$in:[ObjectId('" + MALE_STUDENT_ID + "'),ObjectId('" + FEMALE_STUDENT_ID + "'),"
				+ "ObjectId('" + APPROVED_OWNER_ID + "'),ObjectId('" + PENDING_OWNER_ID + "'),"
				+ "ObjectId('" + REJECTED_OWNER_ID + "'),ObjectId('" + ADMIN_ID + "')]}});"
				+ "db.audit_logs.deleteMany({target:/E2E Moderation/});");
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
				throw new IllegalStateException("MongoDB disposable moderation fixture setup failed.");
			}
		} catch (Exception exception) {
			throw new IllegalStateException("Unable to run disposable moderation fixture setup.", exception);
		}
	}
}
