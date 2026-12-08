package com.example.smartboarding.e2e.tests.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.AdminPropertyPage;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

class AdminPropertyApprovalE2ETest extends BaseTest {
	private static final String API = "http://127.0.0.1:8082/api";
	private static final String DATABASE = "mongodb://127.0.0.1:27017/smartboarding_selenium_test";
	private static final ObjectMapper JSON = new ObjectMapper();
	private static final HttpClient HTTP = HttpClient.newHttpClient();

	private static final String ADMIN_ID = "6b2300000000000000000001";
	private static final String MALE_STUDENT_ID = "6b2300000000000000000002";
	private static final String FEMALE_STUDENT_ID = "6b2300000000000000000003";
	private static final String APPROVAL_OWNER_ID = "6b2300000000000000000010";
	private static final String REJECTION_OWNER_ID = "6b2300000000000000000011";
	private static final String PENDING_ACTIVE_OWNER_ID = "6b2300000000000000000012";
	private static final String REJECTED_ACTIVE_OWNER_ID = "6b2300000000000000000013";
	private static final String PUBLIC_OWNER_ID = "6b2300000000000000000014";
	private static final String UI_APPROVAL_OWNER_ID = "6b2300000000000000000015";
	private static final String UI_REJECTION_OWNER_ID = "6b2300000000000000000016";
	private static final String DETAILS_OWNER_ID = "6b2300000000000000000017";

	private static final String APPROVAL_PROPERTY_ID = "6b2300000000000000000101";
	private static final String REJECTION_PROPERTY_ID = "6b2300000000000000000102";
	private static final String PENDING_ACTIVE_PROPERTY_ID = "6b2300000000000000000103";
	private static final String REJECTED_ACTIVE_PROPERTY_ID = "6b2300000000000000000104";
	private static final String PUBLIC_PROPERTY_ID = "6b2300000000000000000105";
	private static final String UI_APPROVAL_PROPERTY_ID = "6b2300000000000000000106";
	private static final String UI_REJECTION_PROPERTY_ID = "6b2300000000000000000107";
	private static final String DETAILS_PROPERTY_ID = "6b2300000000000000000108";
	private static final String VERIFICATION_ID = "6b2300000000000000000301";
	private static final String PROPERTY_IMAGE_ID = "6b2300000000000000000401";
	private static final String BILL_FILE_ID = "6b2300000000000000000411";
	private static final String NIC_FILE_ID = "6b2300000000000000000412";
	private static final String DEED_FILE_ID = "6b2300000000000000000413";
	private static final String ROOM_ID = "6b2300000000000000000201";

	private static final String ADMIN_EMAIL = "e2e-property-moderation-admin@smartboarding.test";
	private static final String MALE_STUDENT_EMAIL = "e2e-property-moderation-male@smartboarding.test";
	private static final String FEMALE_STUDENT_EMAIL = "e2e-property-moderation-female@smartboarding.test";
	private static final List<String> OWNER_IDS = List.of(
			APPROVAL_OWNER_ID, REJECTION_OWNER_ID, PENDING_ACTIVE_OWNER_ID, REJECTED_ACTIVE_OWNER_ID,
			PUBLIC_OWNER_ID, UI_APPROVAL_OWNER_ID, UI_REJECTION_OWNER_ID, DETAILS_OWNER_ID);
	private static boolean fixtureIdsReserved;

	@BeforeAll
	static void createDisposableFixtures() {
		if (!isSeleniumEnabled()) return;
		assertFixtureIdsAreUnused();
		fixtureIdsReserved = true;
		runMongo("""
				const adminSource=db.users.findOne({email:'selenium-admin@smartboarding.test'});
				const studentSource=db.users.findOne({email:'testusr-qa12021733@stu.kln.ac.lk'});
				const ownerSource=db.users.findOne({email:'selenium-owner@smartboarding.test'});
				if(!adminSource||!studentSource||!ownerSource) throw new Error('Required prepared source fixtures are missing');
				const adminId=ObjectId('%s'), maleId=ObjectId('%s'), femaleId=ObjectId('%s');
				const ownerIds=%s.map(id=>ObjectId(id));
				function clone(src,id,email,name,role,gender){
				  const u=Object.assign({},src,{_id:id,email,fullName:name,role,status:'ACTIVE',
				    emailVerified:true,gender,createdAt:new Date(),updatedAt:new Date()});
				  delete u.refreshTokens;
				  return u;
				}
				db.users.insertMany([
				  clone(adminSource,adminId,'%s','E2E Property Moderation Admin','ADMIN',null),
				  clone(studentSource,maleId,'%s','E2E Property Moderation Male Student','STUDENT','MALE'),
				  clone(studentSource,femaleId,'%s','E2E Property Moderation Female Student','STUDENT','FEMALE'),
				  ...ownerIds.map((id,index)=>clone(ownerSource,id,
				    'e2e-property-moderation-owner-'+index+'@smartboarding.test',
				    'E2E Property Moderation Owner '+index,'OWNER',null))
				]);
				const now=new Date();
				const propertyIds=%s.map(id=>ObjectId(id));
				const verificationStates=['PENDING','APPROVED','APPROVED','APPROVED','APPROVED','APPROVED','APPROVED','PENDING'];
				db.owners.insertMany(ownerIds.map((id,index)=>({
				  _id:new ObjectId(),userId:id,email:'e2e-property-moderation-owner-'+index+'@smartboarding.test',
				  fullName:'E2E Property Moderation Owner '+index,phone:'+94 77 900 000'+index,
				  nicNumber:'E2E-PROP-MOD-'+index,verificationStatus:verificationStates[index],
				  propertyId:propertyIds[index],createdAt:now,updatedAt:now
				})));
				const propertySpecs=[
				  ['%s',0,'E2E Property Moderation Approval House','HIDDEN','PENDING','MALE'],
				  ['%s',1,'E2E Property Moderation Rejection House','ACTIVE','PENDING','FEMALE'],
				  ['%s',2,'E2E Property Moderation Pending Active House','ACTIVE','PENDING','MALE'],
				  ['%s',3,'E2E Property Moderation Rejected Active House','ACTIVE','REJECTED','FEMALE'],
				  ['%s',4,'E2E Property Moderation Public House','ACTIVE','APPROVED','MALE'],
				  ['%s',5,'E2E Property Moderation UI Approval House','HIDDEN','PENDING','MALE'],
				  ['%s',6,'E2E Property Moderation UI Rejection House','HIDDEN','PENDING','FEMALE'],
				  ['%s',7,'E2E Property Moderation Details House','HIDDEN','PENDING','MALE']
				];
				db.properties.insertMany(propertySpecs.map(([id,index,name,status,moderationStatus,gender])=>({
				  _id:ObjectId(id),ownerId:ownerIds[index],propertyName:name,propertyType:'BOARDING_HOUSE',
				  description:'Synthetic property used only for property moderation E2E tests.',
				  address:'E2E Property Moderation Address '+index,city:'Kelaniya',
				  nearestUniversity:'University of Kelaniya',genderType:gender,
				  monthlyRent:NumberDecimal('25000'),depositAmount:NumberDecimal('25000'),
				  latitude:6.9271,longitude:79.8612,status,moderationStatus,
				  moderationReason:moderationStatus==='REJECTED'?'Synthetic pre-rejected property':null,
				  amenities:[],createdAt:now,updatedAt:now
				})));
				db.property_images.insertOne({
				  _id:ObjectId('%s'),propertyId:ObjectId('%s'),ownerId:ownerIds[7],
				  objectPath:'e2e-property-moderation/details/front.png',
				  originalFileName:'front.png',contentType:'image/png',uploadedAt:now,primary:true,displayOrder:0
				});
				const evidenceIds=['%s','%s','%s'].map(id=>ObjectId(id));
				db.verification_requests.insertOne({
				  _id:ObjectId('%s'),ownerId:ownerIds[7],propertyId:ObjectId('%s'),
				  electricityBillNumber:'E2E-PROP-MOD-BILL',
				  electricityBillImageUrl:evidenceIds[0].toHexString(),
				  nicImageUrl:evidenceIds[1].toHexString(),
				  houseDeedImageUrl:evidenceIds[2].toHexString(),
				  submittedAddress:'E2E evidence address',status:'PENDING',submittedAt:now
				});
				db.verification_uploads.insertMany(evidenceIds.map((id,index)=>({
				  _id:id,ownerId:ownerIds[7],purpose:['utility-bills','nic','house-deeds'][index],
				  storagePath:null,contentType:'image/png',verificationId:ObjectId('%s'),
				  uploadedAt:now,expiresAt:null
				})));
				const png='iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+a0u8AAAAASUVORK5CYII=';
				db.fs.files.insertMany(evidenceIds.map((id,index)=>({
				  _id:id,length:68,chunkSize:261120,uploadDate:now,
				  filename:'e2e-property-moderation-'+index+'.png',metadata:{contentType:'image/png'}
				})));
				db.fs.chunks.insertMany(evidenceIds.map(id=>({files_id:id,n:0,data:BinData(0,png)})));
				""".formatted(
				ADMIN_ID, MALE_STUDENT_ID, FEMALE_STUDENT_ID,
				toObjectIdArray(OWNER_IDS),
				ADMIN_EMAIL, MALE_STUDENT_EMAIL, FEMALE_STUDENT_EMAIL,
				toObjectIdArray(List.of(APPROVAL_PROPERTY_ID, REJECTION_PROPERTY_ID, PENDING_ACTIVE_PROPERTY_ID,
						REJECTED_ACTIVE_PROPERTY_ID, PUBLIC_PROPERTY_ID, UI_APPROVAL_PROPERTY_ID,
						UI_REJECTION_PROPERTY_ID, DETAILS_PROPERTY_ID)),
				APPROVAL_PROPERTY_ID, REJECTION_PROPERTY_ID, PENDING_ACTIVE_PROPERTY_ID,
				REJECTED_ACTIVE_PROPERTY_ID, PUBLIC_PROPERTY_ID, UI_APPROVAL_PROPERTY_ID,
				UI_REJECTION_PROPERTY_ID, DETAILS_PROPERTY_ID,
				PROPERTY_IMAGE_ID, DETAILS_PROPERTY_ID,
				BILL_FILE_ID, NIC_FILE_ID, DEED_FILE_ID,
				VERIFICATION_ID, DETAILS_PROPERTY_ID, VERIFICATION_ID));
	}

	@AfterAll
	static void cleanupDisposableFixtures() {
		if (!fixtureIdsReserved) return;
		runMongo("""
				const userIds=[ObjectId('%s'),ObjectId('%s'),ObjectId('%s'),...%s.map(id=>ObjectId(id))];
				const propertyIds=%s.map(id=>ObjectId(id));
				const evidenceIds=['%s','%s','%s'].map(id=>ObjectId(id));
				db.bookings.deleteMany({propertyId:{$in:propertyIds}});
				db.audit_logs.deleteMany({actorId:ObjectId('%s'),targetId:{$in:%s.map(id=>ObjectId(id))}});
				db.property_images.deleteMany({propertyId:{$in:propertyIds}});
				db.verification_uploads.deleteMany({_id:{$in:evidenceIds}});
				db.fs.chunks.deleteMany({files_id:{$in:evidenceIds}});
				db.fs.files.deleteMany({_id:{$in:evidenceIds}});
				db.verification_requests.deleteMany({_id:ObjectId('%s')});
				db.properties.deleteMany({_id:{$in:propertyIds}});
				db.owners.deleteMany({userId:{$in:%s.map(id=>ObjectId(id))}});
				db.users.deleteMany({_id:{$in:userIds}});
				""".formatted(
				ADMIN_ID, MALE_STUDENT_ID, FEMALE_STUDENT_ID, toObjectIdArray(OWNER_IDS),
				toObjectIdArray(List.of(APPROVAL_PROPERTY_ID, REJECTION_PROPERTY_ID, PENDING_ACTIVE_PROPERTY_ID,
						REJECTED_ACTIVE_PROPERTY_ID, PUBLIC_PROPERTY_ID, UI_APPROVAL_PROPERTY_ID,
						UI_REJECTION_PROPERTY_ID, DETAILS_PROPERTY_ID)),
				BILL_FILE_ID, NIC_FILE_ID, DEED_FILE_ID,
				ADMIN_ID, toObjectIdArray(OWNER_IDS),
				VERIFICATION_ID, toObjectIdArray(OWNER_IDS)));
	}

	@Test
	void pendingOwnerPropertyCanBeApprovedWithoutActivatingItOrVerifyingTheOwner() throws Exception {
		var adminToken = login(ADMIN_EMAIL, TestDataFactory.adminPassword());
		var response = apiPost("/admin/properties/" + APPROVAL_PROPERTY_ID + "/approve", "", adminToken);

		assertEquals(200, response.statusCode());
		var property = data(response);
		assertEquals("APPROVED", property.get("moderationStatus").asText());
		assertEquals("Hidden", property.get("status").asText());
		assertFalse(property.get("moderationReviewedAt").isNull());
		assertEquals(APPROVAL_OWNER_ID, runMongoValue(
				"db.properties.findOne({_id:ObjectId('" + APPROVAL_PROPERTY_ID + "')}).ownerId.toHexString()"));
		assertEquals("PENDING", runMongoValue(
				"db.owners.findOne({userId:ObjectId('" + APPROVAL_OWNER_ID + "')}).verificationStatus"));
		assertEquals("1", runMongoValue(
				"db.audit_logs.countDocuments({action:'PROPERTY_APPROVED',actorId:ObjectId('" + ADMIN_ID
						+ "'),targetId:ObjectId('" + APPROVAL_OWNER_ID + "')})"));
		assertEquals(409, apiPost(
				"/admin/properties/" + APPROVAL_PROPERTY_ID + "/approve", "", adminToken).statusCode());
	}

	@Test
	void rejectionRequiresReasonAndPersistsReviewerAndAudit() throws Exception {
		var adminToken = login(ADMIN_EMAIL, TestDataFactory.adminPassword());
		assertEquals(400, apiPost(
				"/admin/properties/" + REJECTION_PROPERTY_ID + "/reject", "{\"reason\":\"  \"}", adminToken)
				.statusCode());

		var reason = "The submitted property details need correction.";
		var rejected = apiPost("/admin/properties/" + REJECTION_PROPERTY_ID + "/reject",
				JSON.writeValueAsString(java.util.Map.of("reason", reason)), adminToken);
		assertEquals(200, rejected.statusCode());
		var property = data(rejected);
		assertEquals("REJECTED", property.get("moderationStatus").asText());
		assertEquals(reason, property.get("moderationReason").asText());
		assertEquals("Active", property.get("status").asText());
		assertEquals(ADMIN_ID, property.get("moderationReviewedBy").asText());
		assertFalse(property.get("moderationReviewedAt").isNull());
		assertEquals("1", runMongoValue(
				"db.audit_logs.countDocuments({action:'PROPERTY_REJECTED',reason:'" + reason
						+ "',targetId:ObjectId('" + REJECTION_OWNER_ID + "')})"));
		assertEquals(409, apiPost(
				"/admin/properties/" + REJECTION_PROPERTY_ID + "/reject",
				"{\"reason\":\"A second decision is not allowed.\"}", adminToken).statusCode());
	}

	@Test
	void invalidAndMissingPropertyIdsReturnNotFound() throws Exception {
		var adminToken = login(ADMIN_EMAIL, TestDataFactory.adminPassword());
		assertEquals(404, apiGetRaw("/admin/properties/not-an-object-id", adminToken).statusCode());
		assertEquals(404, apiPost(
				"/admin/properties/not-an-object-id/approve", "", adminToken).statusCode());
		assertEquals(404, apiPost(
				"/admin/properties/6b2300000000000000000999/approve", "", adminToken).statusCode());
		assertEquals(400, apiPost(
				"/admin/properties/" + REJECTION_PROPERTY_ID + "/reject",
				"{\"reason\":\"" + "x".repeat(501) + "\"}", adminToken).statusCode());
	}

	@Test
	void onlyAdminsCanReadAndModerateProperties() throws Exception {
		var studentToken = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		var ownerToken = login("e2e-property-moderation-owner-0@smartboarding.test",
				TestDataFactory.ownerPassword());
		assertEquals(403, apiGetRaw("/admin/properties", studentToken).statusCode());
		assertEquals(403, apiGetRaw("/admin/properties/" + APPROVAL_PROPERTY_ID, ownerToken).statusCode());
		assertEquals(403, apiPost(
				"/admin/properties/" + APPROVAL_PROPERTY_ID + "/approve", "", studentToken).statusCode());
		assertEquals(403, apiPost(
				"/admin/properties/" + APPROVAL_PROPERTY_ID + "/approve", "", ownerToken).statusCode());
	}

	@Test
	void adminListingSupportsModerationFiltersAndPropertyDetails() throws Exception {
		var adminToken = login(ADMIN_EMAIL, TestDataFactory.adminPassword());
		var pending = apiGet("/admin/properties?moderationStatus=PENDING", adminToken);
		assertTrue(pending.toString().contains("E2E Property Moderation Pending Active House"),
				pending.toPrettyString());
		assertFalse(pending.toString().contains("E2E Property Moderation Public House"),
				pending.toPrettyString());

		var details = apiGet("/admin/properties/" + DETAILS_PROPERTY_ID, adminToken);
		assertEquals("E2E Property Moderation Details House", details.get("name").asText());
		assertEquals("E2E Property Moderation Owner 7", details.get("ownerName").asText());
		assertEquals("e2e-property-moderation-owner-7@smartboarding.test", details.get("ownerEmail").asText());
		assertEquals(1, details.get("images").size());
		assertEquals(DETAILS_OWNER_ID, runMongoValue(
				"db.verification_requests.findOne({_id:ObjectId('" + VERIFICATION_ID + "')}).ownerId.toHexString()"));
	}

	@Test
	void discoveryShowsApprovedActivePropertiesToBothGendersOnly() throws Exception {
		var maleToken = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		var femaleToken = login(FEMALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		var maleView = apiGet("/properties", maleToken).toString();
		var femaleView = apiGet("/properties", femaleToken).toString();
		assertTrue(maleView.contains("E2E Property Moderation Public House"));
		assertTrue(femaleView.contains("E2E Property Moderation Public House"));
		assertFalse(maleView.contains("E2E Property Moderation Pending Active House"));
		assertFalse(femaleView.contains("E2E Property Moderation Pending Active House"));
		assertFalse(maleView.contains("E2E Property Moderation Rejected Active House"));
		assertFalse(femaleView.contains("E2E Property Moderation Rejected Active House"));
	}

	@Test
	void pendingActivePropertyCannotBeBookedThroughDirectApi() throws Exception {
		var studentToken = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		var body = """
				{"propertyId":"%s","roomId":"%s","bedId":"%s-bed-1",
				"moveInDate":"%s","stayDurationMonths":6,"specialNotes":"E2E-PROP-MOD"}
				""".formatted(PENDING_ACTIVE_PROPERTY_ID, ROOM_ID, ROOM_ID,
						LocalDate.now().plusDays(1));
		var response = apiPost("/bookings", body, studentToken);
		assertEquals(400, response.statusCode());
		assertTrue(response.body().contains("not available for booking"));
		assertEquals("0", runMongoValue(
				"db.bookings.countDocuments({propertyId:ObjectId('" + PENDING_ACTIVE_PROPERTY_ID + "')})"));
	}

	@Test
	void adminCanInspectSubmittedPropertyAndOwnerEvidenceInUi() throws Exception {
		new LoginPage(driver).open().signIn(ADMIN_EMAIL, TestDataFactory.adminPassword(), "/admin/dashboard");
		var page = new AdminPropertyPage(driver).open();
		page.openDetails(DETAILS_PROPERTY_ID);
		assertTrue(page.imageVisible("E2E Property Moderation Details House image 1"));
		page.waitForEvidenceImage("Owner identity document");
		assertTrue(page.bodyText().contains("Owner verification evidence"));
		assertTrue(page.bodyText().contains("Owner identity document"));
	}

	@Test
	void adminCanApproveAndRejectPropertiesInTheUi() throws Exception {
		new LoginPage(driver).open().signIn(ADMIN_EMAIL, TestDataFactory.adminPassword(), "/admin/dashboard");
		var page = new AdminPropertyPage(driver).open();
		page.approveProperty(UI_APPROVAL_PROPERTY_ID);
		assertTrue(page.rowContains(UI_APPROVAL_PROPERTY_ID, "Hidden"));

		page.rejectProperty(UI_REJECTION_PROPERTY_ID, "Synthetic evidence did not match the listing.");
		assertTrue(page.rowContains(UI_REJECTION_PROPERTY_ID, "Synthetic evidence did not match the listing."));
	}

	private static void assertFixtureIdsAreUnused() {
		var ids = List.of(ADMIN_ID, MALE_STUDENT_ID, FEMALE_STUDENT_ID, VERIFICATION_ID, PROPERTY_IMAGE_ID,
				BILL_FILE_ID, NIC_FILE_ID, DEED_FILE_ID, ROOM_ID);
		ids = java.util.stream.Stream.concat(ids.stream(), OWNER_IDS.stream())
				.toList();
		ids = java.util.stream.Stream.concat(ids.stream(), List.of(
				APPROVAL_PROPERTY_ID, REJECTION_PROPERTY_ID, PENDING_ACTIVE_PROPERTY_ID,
				REJECTED_ACTIVE_PROPERTY_ID, PUBLIC_PROPERTY_ID, UI_APPROVAL_PROPERTY_ID,
				UI_REJECTION_PROPERTY_ID, DETAILS_PROPERTY_ID).stream()).toList();
		var output = runMongoValue(
				"const ids=" + toObjectIdArray(ids) + ".map(id=>ObjectId(id));"
				+ "print(db.users.countDocuments({_id:{$in:ids}})+db.owners.countDocuments({userId:{$in:ids}})"
				+ "+db.properties.countDocuments({_id:{$in:ids}})+db.verification_requests.countDocuments({_id:{$in:ids}})"
				+ "+db.property_images.countDocuments({_id:{$in:ids}})+db.verification_uploads.countDocuments({_id:{$in:ids}})"
				+ "+db.fs.files.countDocuments({_id:{$in:ids}}));");
		if (!"0".equals(output)) {
			throw new IllegalStateException("Disposable property moderation fixture IDs are already in use.");
		}
		var emailCount = runMongoValue(
				"print(db.users.countDocuments({email:/^e2e-property-moderation-/}));");
		if (!"0".equals(emailCount)) {
			throw new IllegalStateException("Disposable property moderation fixture emails are already in use.");
		}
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
		return data(response);
	}

	private HttpResponse<String> apiGetRaw(String path, String token) throws Exception {
		return HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + path))
				.header("Authorization", "Bearer " + token)
				.GET()
				.build(), HttpResponse.BodyHandlers.ofString());
	}

	private HttpResponse<String> apiPost(String path, String payload, String token) throws Exception {
		return HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + path))
				.header("Authorization", "Bearer " + token)
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(payload))
				.build(), HttpResponse.BodyHandlers.ofString());
	}

	private static JsonNode data(HttpResponse<String> response) throws Exception {
		return JSON.readTree(response.body()).get("data");
	}

	private static String toObjectIdArray(List<String> ids) {
		return "[" + ids.stream().map(id -> "'" + id + "'").collect(java.util.stream.Collectors.joining(",")) + "]";
	}

	private static String runMongoValue(String expression) {
		try {
			var process = new ProcessBuilder("mongosh.exe", DATABASE, "--quiet", "--eval", expression)
					.redirectErrorStream(true)
					.start();
			var output = new String(process.getInputStream().readAllBytes()).trim();
			if (process.waitFor() != 0) {
				throw new IllegalStateException(
						"Unable to inspect disposable property moderation fixture: " + output);
			}
			return output;
		} catch (Exception exception) {
			throw new IllegalStateException("Unable to inspect disposable property moderation fixture.", exception);
		}
	}

	private static void runMongo(String javascript) {
		try {
			var process = new ProcessBuilder("mongosh.exe", DATABASE, "--quiet", "--eval", javascript)
					.redirectErrorStream(true)
					.redirectOutput(ProcessBuilder.Redirect.DISCARD)
					.start();
			if (process.waitFor() != 0) {
				throw new IllegalStateException("Disposable property moderation fixture setup failed.");
			}
		} catch (Exception exception) {
			throw new IllegalStateException("Unable to create disposable property moderation fixtures.", exception);
		}
	}
}
