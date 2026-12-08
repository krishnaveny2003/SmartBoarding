package com.example.smartboarding.e2e.tests.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.support.ui.WebDriverWait;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.AiAssistantPage;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class AiAssistantLifecycleE2ETest extends BaseTest {
	private static final String API = "http://127.0.0.1:8082/api";
	private static final String MOCK = "http://127.0.0.1:8090";
	private static final ObjectMapper JSON = new ObjectMapper();
	private static final HttpClient HTTP = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(5))
			.build();

	private static final String MALE_STUDENT_ID = "6b223a2dcb895e388a04c2a1";
	private static final String FEMALE_STUDENT_ID = "6b223a2dcb895e388a04c2a2";
	private static final String MALE_OWNER_ID = "6b223b10854e0a3b17dadb55";
	private static final String FEMALE_OWNER_ID = "6b223b10854e0a3b17dadb56";
	private static final String HIDDEN_OWNER_ID = "6b223b10854e0a3b17dadb57";
	private static final String PENDING_OWNER_ID = "6b223b10854e0a3b17dadb58";
	private static final String MALE_PROPERTY_ID = "6b223c09bebb44d694ffb301";
	private static final String FEMALE_PROPERTY_ID = "6b223c09bebb44d694ffb302";
	private static final String HIDDEN_PROPERTY_ID = "6b223c09bebb44d694ffb303";
	private static final String PENDING_PROPERTY_ID = "6b223c09bebb44d694ffb304";
	private static final String MALE_ROOM_ID = "6b223d09bebb44d694ffb401";
	private static final String FEMALE_ROOM_ID = "6b223d09bebb44d694ffb402";
	private static final String HIDDEN_ROOM_ID = "6b223d09bebb44d694ffb403";
	private static final String PENDING_ROOM_ID = "6b223d09bebb44d694ffb404";
	private static final String BUDGET_300_ROOM_ID = "6b223d09bebb44d694ffb405";
	private static final String BUDGET_500_ROOM_ID = "6b223d09bebb44d694ffb406";

	private static final String MALE_STUDENT_EMAIL = "e2e-ai-male-ec12345@stu.kln.ac.lk";
	private static final String FEMALE_STUDENT_EMAIL = "e2e-ai-female-ec12345@stu.kln.ac.lk";
	private static final String MALE_OWNER_EMAIL = "e2e-ai-owner-male@smartboarding.test";
	private static final String FEMALE_OWNER_EMAIL = "e2e-ai-owner-female@smartboarding.test";
	private static final String HIDDEN_OWNER_EMAIL = "e2e-ai-owner-hidden@smartboarding.test";
	private static final String PENDING_OWNER_EMAIL = "e2e-ai-owner-pending@smartboarding.test";
	private static final String CITY = "E2E AI Test City";
	private static final String MALE_PROPERTY_NAME = "Reehan Boarding";
	private static final String FEMALE_PROPERTY_NAME = "Karthi House";
	private static final String HIDDEN_PROPERTY_NAME = "E2E AI Hidden House";
	private static final String PENDING_PROPERTY_NAME = "E2E AI Unverified Owner House";
	private static final String FIXTURE_MARKER = "ai-assistant-lifecycle";

	private static boolean fixturesCreated;

	@BeforeAll
	static void createDisposableAiFixtures() throws Exception {
		if (!isSeleniumEnabled()) return;
		requireLocalGroqMock();
		cleanupAbandonedAiFixtures();
		assertFixtureIdsUnused();
		fixturesCreated = true;
		runMongo(
				"const sourceStudent=db.users.findOne({email:'" + TestDataFactory.studentEmail() + "'});"
				+ "const sourceOwner=db.users.findOne({email:'" + TestDataFactory.ownerEmail() + "'});"
				+ "const sourceProfile=db.owners.findOne({userId:sourceOwner._id});"
				+ "const maleStudentId=ObjectId('" + MALE_STUDENT_ID + "');"
				+ "const femaleStudentId=ObjectId('" + FEMALE_STUDENT_ID + "');"
				+ "const maleOwnerId=ObjectId('" + MALE_OWNER_ID + "');"
				+ "const femaleOwnerId=ObjectId('" + FEMALE_OWNER_ID + "');"
				+ "const hiddenOwnerId=ObjectId('" + HIDDEN_OWNER_ID + "');"
				+ "const pendingOwnerId=ObjectId('" + PENDING_OWNER_ID + "');"
				+ "const now=new Date();"
				+ "function cloneUser(source,id,email,name,role,gender,studentId){"
				+ "const user=Object.assign({},source,{_id:id,email:email,fullName:name,"
				+ "username:email.split('@')[0],phone:'+94 77 '+id.toHexString().slice(-8),"
				+ "role:role,status:'ACTIVE',emailVerified:true,emailVerifiedAt:now,"
				+ "paymentStatus:role==='OWNER'?'PAID':null,paymentHistory:[],gender:gender,"
				+ "studentId:studentId,universityName:role==='STUDENT'?'University of Kelaniya':source.universityName,"
				+ "e2eFixture:'" + FIXTURE_MARKER + "',createdAt:now,updatedAt:now});"
				+ "delete user.refreshTokens;return user;}"
				+ "db.users.insertMany(["
				+ "cloneUser(sourceStudent,maleStudentId,'" + MALE_STUDENT_EMAIL
				+ "','E2E AI Male Student','STUDENT','MALE','E2E-AI-MALE'),"
				+ "cloneUser(sourceStudent,femaleStudentId,'" + FEMALE_STUDENT_EMAIL
				+ "','E2E AI Female Student','STUDENT','FEMALE','E2E-AI-FEMALE'),"
				+ "cloneUser(sourceOwner,maleOwnerId,'" + MALE_OWNER_EMAIL
				+ "','E2E AI Male Property Owner','OWNER',null,null),"
				+ "cloneUser(sourceOwner,femaleOwnerId,'" + FEMALE_OWNER_EMAIL
				+ "','E2E AI Female Property Owner','OWNER',null,null),"
				+ "cloneUser(sourceOwner,hiddenOwnerId,'" + HIDDEN_OWNER_EMAIL
				+ "','E2E AI Hidden Property Owner','OWNER',null,null),"
				+ "cloneUser(sourceOwner,pendingOwnerId,'" + PENDING_OWNER_EMAIL
				+ "','E2E AI Pending Property Owner','OWNER',null,null)]);"
				+ "function cloneProfile(userId,email,name,status,nic){"
				+ "const profile=Object.assign({},sourceProfile,{_id:new ObjectId(),userId:userId,"
				+ "email:email,fullName:name,phone:'+94 77 '+userId.toHexString().slice(-8),"
				+ "nicNumber:nic,verificationStatus:status,address:'Synthetic E2E AI address',"
				+ "propertyId:null,e2eFixture:'" + FIXTURE_MARKER + "',createdAt:now,updatedAt:now});return profile;}"
				+ "db.owners.insertMany(["
				+ "cloneProfile(maleOwnerId,'" + MALE_OWNER_EMAIL
				+ "','E2E AI Male Property Owner','APPROVED','E2E-AI-MALE-OWNER'),"
				+ "cloneProfile(femaleOwnerId,'" + FEMALE_OWNER_EMAIL
				+ "','E2E AI Female Property Owner','APPROVED','E2E-AI-FEMALE-OWNER'),"
				+ "cloneProfile(hiddenOwnerId,'" + HIDDEN_OWNER_EMAIL
				+ "','E2E AI Hidden Property Owner','APPROVED','E2E-AI-HIDDEN-OWNER'),"
				+ "cloneProfile(pendingOwnerId,'" + PENDING_OWNER_EMAIL
				+ "','E2E AI Pending Property Owner','PENDING','E2E-AI-PENDING-OWNER')]);"
				+ "function property(id,ownerId,name,gender,status){return {_id:ObjectId(id),ownerId:ownerId,"
				+ "propertyName:name,propertyType:'BOARDING_HOUSE',description:'Synthetic E2E AI listing.',"
				+ "address:'Synthetic AI District',city:'" + CITY + "',nearestUniversity:'University of Kelaniya',"
				+ "genderType:gender,monthlyRent:NumberDecimal('25000'),depositAmount:NumberDecimal('25000'),"
				+ "distanceKm:2,distanceDisplay:'2 km',latitude:6.9271,longitude:79.8612,amenities:['Wi-Fi'],"
				+ "rating:4.5,reviewCount:1,status:status,e2eFixture:'" + FIXTURE_MARKER
				+ "',createdAt:now,updatedAt:now};}"
				+ "db.properties.insertMany(["
				+ "property('" + MALE_PROPERTY_ID + "',maleOwnerId,'" + MALE_PROPERTY_NAME + "','MALE','ACTIVE'),"
				+ "property('" + FEMALE_PROPERTY_ID + "',femaleOwnerId,'" + FEMALE_PROPERTY_NAME + "','FEMALE','ACTIVE'),"
				+ "property('" + HIDDEN_PROPERTY_ID + "',hiddenOwnerId,'" + HIDDEN_PROPERTY_NAME + "','MALE','HIDDEN'),"
				+ "property('" + PENDING_PROPERTY_ID + "',pendingOwnerId,'" + PENDING_PROPERTY_NAME + "','FEMALE','ACTIVE')]);"
				+ "function room(id,propertyId,ownerId,number){return {_id:ObjectId(id),"
				+ "propertyId:ObjectId(propertyId),ownerId:ownerId,roomNumber:number,type:'Single',"
				+ "totalBeds:2,pricePerBed:NumberDecimal('18000'),hasAttachedBath:false,"
				+ "genderRestriction:null,facilities:['Wi-Fi'],description:'Synthetic available room.',"
				+ "floorNumber:1,status:'ACTIVE',images:[],reservedBeds:0,occupiedBeds:0,"
				+ "bedReservations:[],e2eFixture:'" + FIXTURE_MARKER + "',createdAt:now,updatedAt:now};}"
				+ "db.rooms.insertMany(["
				+ "room('" + MALE_ROOM_ID + "','" + MALE_PROPERTY_ID + "',maleOwnerId,'AI-M-101'),"
				+ "room('" + FEMALE_ROOM_ID + "','" + FEMALE_PROPERTY_ID + "',femaleOwnerId,'AI-F-101'),"
				+ "room('" + HIDDEN_ROOM_ID + "','" + HIDDEN_PROPERTY_ID + "',hiddenOwnerId,'AI-H-101'),"
				+ "room('" + PENDING_ROOM_ID + "','" + PENDING_PROPERTY_ID + "',pendingOwnerId,'AI-P-101')]);"
				+ "db.rooms.insertMany(["
				+ "Object.assign(room('" + BUDGET_300_ROOM_ID + "','" + MALE_PROPERTY_ID
				+ "',maleOwnerId,'AI-M-102'),{pricePerBed:NumberDecimal('300'),"
				+ "bedReservations:[{bedId:'" + BUDGET_300_ROOM_ID + "-bed-1',bookingId:'e2e-budget-booking'}]}),"
				+ "Object.assign(room('" + BUDGET_500_ROOM_ID + "','" + MALE_PROPERTY_ID
				+ "',maleOwnerId,'AI-M-103'),{pricePerBed:NumberDecimal('500')})]);");
	}

	@BeforeEach
	void clearDisposableConversations() {
		if (!isSeleniumEnabled()) return;
		if (!fixturesCreated) return;
		var studentIds = "ObjectId('" + MALE_STUDENT_ID + "'),ObjectId('" + FEMALE_STUDENT_ID + "')";
		runMongo("const studentIds=[" + studentIds + "];"
				+ "const conversationIds=db.chat_sessions.find({studentId:{$in:studentIds}},{_id:1})"
				+ ".toArray().map(item=>item._id.toHexString());"
				+ "db.chat_messages.deleteMany({$or:[{studentId:{$in:studentIds}},"
				+ "{conversationId:{$in:conversationIds}}]});"
				+ "db.chat_sessions.deleteMany({studentId:{$in:studentIds}});");
	}

	@AfterAll
	static void cleanupDisposableAiFixtures() {
		if (!isSeleniumEnabled()) return;
		if (!fixturesCreated) return;
		var studentIds = "ObjectId('" + MALE_STUDENT_ID + "'),ObjectId('" + FEMALE_STUDENT_ID + "')";
		var ownerIds = "ObjectId('" + MALE_OWNER_ID + "'),ObjectId('" + FEMALE_OWNER_ID + "'),"
				+ "ObjectId('" + HIDDEN_OWNER_ID + "'),ObjectId('" + PENDING_OWNER_ID + "')";
		var propertyIds = "ObjectId('" + MALE_PROPERTY_ID + "'),ObjectId('" + FEMALE_PROPERTY_ID + "'),"
				+ "ObjectId('" + HIDDEN_PROPERTY_ID + "'),ObjectId('" + PENDING_PROPERTY_ID + "')";
		runMongo("const fixture='" + FIXTURE_MARKER + "';"
				+ "const studentIds=[" + studentIds + "];"
				+ "const ownerIds=[" + ownerIds + "];"
				+ "const propertyIds=[" + propertyIds + "];"
				+ "const ownedStudentIds=db.users.find({_id:{$in:studentIds},e2eFixture:fixture},{_id:1})"
				+ ".toArray().map(item=>item._id);"
				+ "const conversationIds=db.chat_sessions.find({studentId:{$in:ownedStudentIds}},{_id:1})"
				+ ".toArray().map(item=>item._id.toHexString());"
				+ "db.chat_messages.deleteMany({$or:[{studentId:{$in:ownedStudentIds}},"
				+ "{conversationId:{$in:conversationIds}}]});"
				+ "db.chat_sessions.deleteMany({studentId:{$in:ownedStudentIds}});"
				+ "db.rooms.deleteMany({_id:{$in:[ObjectId('" + MALE_ROOM_ID + "'),ObjectId('"
				+ FEMALE_ROOM_ID + "'),ObjectId('" + HIDDEN_ROOM_ID + "'),ObjectId('" + PENDING_ROOM_ID
				+ "'),ObjectId('" + BUDGET_300_ROOM_ID + "'),ObjectId('" + BUDGET_500_ROOM_ID
				+ "')]},e2eFixture:fixture});"
				+ "db.properties.deleteMany({_id:{$in:propertyIds},e2eFixture:fixture});"
				+ "db.owners.deleteMany({userId:{$in:ownerIds},e2eFixture:fixture});"
				+ "db.users.deleteMany({_id:{$in:studentIds.concat(ownerIds)},e2eFixture:fixture});");
	}

	@Test
	void authenticatedStudentGetsResponseAndConversationIsStored() throws Exception {
		var token = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		var response = postChat(token, "E2E assistant response check", null);

		assertEquals(200, response.statusCode());
		var data = responseData(response);
		var conversationId = data.path("conversationId").asText();
		assertTrue(org.bson.types.ObjectId.isValid(conversationId));
		assertTrue(data.path("replyText").asText().contains("E2E assistant response check"),
				() -> "Unexpected AI reply: " + data.path("replyText").asText());
		assertTrue(data.path("recommendedProperties").isArray());
		assertEquals("2", runMongoValue("db.chat_messages.countDocuments({conversationId:'"
				+ conversationId + "',studentId:ObjectId('" + MALE_STUDENT_ID + "')})"));
		assertEquals("1", runMongoValue("db.chat_sessions.countDocuments({_id:ObjectId('"
				+ conversationId + "'),studentId:ObjectId('" + MALE_STUDENT_ID + "')})"));
	}

	@Test
	void chatHistoryUsesNinetyDayTtlIndexesWithoutExpiringSessionsByOldMessages() throws Exception {
		var indexes = JSON.readTree(runMongoValue(
				"JSON.stringify({conversationTtl:db.chat_sessions.getIndexes()"
				+ ".find(index=>index.key.updatedAt===1)?.expireAfterSeconds||null,"
				+ "messageTtl:db.chat_messages.getIndexes()"
				+ ".find(index=>index.key.timestamp===1)?.expireAfterSeconds||null,"
				+ "embeddedMessageTtl:db.chat_sessions.getIndexes()"
				+ ".some(index=>index.key['messages.timestamp']===1&&index.expireAfterSeconds===7776000)})"));

		assertEquals(7776000, indexes.path("conversationTtl").asInt());
		assertEquals(7776000, indexes.path("messageTtl").asInt());
		assertFalse(indexes.path("embeddedMessageTtl").asBoolean());
	}

	@Test
	void rejectsEmptyMissingAndMalformedRequests() throws Exception {
		var token = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());

		assertEquals(400, postChat(token, "   ", null).statusCode());
		assertEquals(400, apiPostRaw("/ai/chat", "{\"conversationId\":\"0123456789abcdef01234567\"}", token)
				.statusCode());
		assertEquals(400, apiPostRaw("/ai/chat", "{invalid-json", token).statusCode());
		assertEquals("0", runMongoValue("db.chat_sessions.countDocuments({studentId:ObjectId('"
				+ MALE_STUDENT_ID + "')})"));
	}

	@Test
	void acceptsMaximumMessageLengthAndRejectsOversize() throws Exception {
		var token = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		var maximumMessage = "x".repeat(2000);
		var accepted = postChat(token, maximumMessage, null);
		assertEquals(200, accepted.statusCode());
		var acceptedId = responseData(accepted).path("conversationId").asText();
		var history = responseData(apiGet("/ai/conversations/" + acceptedId, token));
		assertTrue(history.path("messages").toString().contains(maximumMessage));

		assertEquals(400, postChat(token, "x".repeat(2001), null).statusCode());
	}

	@Test
	void rejectsInvalidConversationIds() throws Exception {
		var token = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());

		assertEquals(404, postChat(token, "new message", "z".repeat(24)).statusCode());
		assertEquals(400, postChat(token, "new message", "0".repeat(25)).statusCode());
	}

	@Test
	void providerHttpFailureReturnsSafeFallback() throws Exception {
		var token = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		var response = postChat(token, "E2E_MOCK_HTTP_ERROR", null);

		assertEquals(200, response.statusCode());
		var reply = responseData(response).path("replyText").asText();
		assertTrue(reply.contains("AI response service is temporarily unavailable."),
				() -> "Unexpected provider fallback: " + reply);
	}

	@Test
	void malformedProviderResponseReturnsSafeFallback() throws Exception {
		var token = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		var response = postChat(token, "E2E_MOCK_MALFORMED_RESPONSE", null);

		assertEquals(200, response.statusCode());
		var reply = responseData(response).path("replyText").asText();
		assertTrue(reply.contains("AI response service is temporarily unavailable."),
				() -> "Unexpected provider fallback: " + reply);
	}

	@Test
	void providerTimeoutReturnsSafeFallback() throws Exception {
		var token = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		var response = postChat(token, "E2E_MOCK_TIMEOUT", null);

		assertEquals(200, response.statusCode());
		var reply = responseData(response).path("replyText").asText();
		assertTrue(reply.contains("AI response service is temporarily unavailable."),
				() -> "Unexpected provider fallback: " + reply);
	}

	@Test
	void repeatedMessagesShareHistoryAndRemainPrivate() throws Exception {
		var token = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		var first = responseData(postChat(token, "First E2E history message", null));
		var conversationId = first.path("conversationId").asText();
		var secondResponse = postChat(token, "Second E2E history message", conversationId);

		assertEquals(200, secondResponse.statusCode());
		assertEquals(conversationId, responseData(secondResponse).path("conversationId").asText());
		var history = responseData(apiGet("/ai/conversations/" + conversationId, token));
		assertEquals(4, history.path("messages").size());
		assertEquals("USER", history.path("messages").get(0).path("role").asText());
		assertEquals("First E2E history message", history.path("messages").get(0).path("content").asText());
		assertEquals("USER", history.path("messages").get(2).path("role").asText());
		assertEquals("Second E2E history message", history.path("messages").get(2).path("content").asText());
		assertEquals(1, responseData(apiGet("/ai/conversations", token)).size());

		var otherStudent = login(FEMALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		assertEquals(0, responseData(apiGet("/ai/conversations", otherStudent)).size());
		assertEquals(404, apiGet("/ai/conversations/" + conversationId, otherStudent).statusCode());
		assertEquals(401, apiGet("/ai/conversations/" + conversationId, null).statusCode());
	}

	@Test
	void recommendationsUseVerifiedActiveListingsAndRequestedGender() throws Exception {
		var maleToken = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		var maleResponse = responseData(postChat(
				maleToken, "Show boys' boarding houses in " + CITY, null));
		var maleProperty = findRecommendation(maleResponse.path("recommendedProperties"), MALE_PROPERTY_NAME);
		assertNotNull(maleProperty);
		assertEquals("Male/Boys", maleProperty.path("genderCategory").asText());
		assertEquals("18000", maleProperty.path("rooms").get(0).path("pricePerBed").asText());
		assertEquals(2, maleProperty.path("rooms").get(0).path("availableBeds").asInt());
		assertFalse(containsRecommendation(maleResponse.path("recommendedProperties"), FEMALE_PROPERTY_NAME));

		var femaleToken = login(FEMALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		var femaleResponse = responseData(postChat(
				femaleToken, "Show girls' boarding houses in " + CITY, null));
		var femaleProperty = findRecommendation(femaleResponse.path("recommendedProperties"), FEMALE_PROPERTY_NAME);
		assertNotNull(femaleProperty);
		assertEquals("Female/Girls", femaleProperty.path("genderCategory").asText());
		assertFalse(containsRecommendation(femaleResponse.path("recommendedProperties"), MALE_PROPERTY_NAME));

		var allPublic = responseData(postChat(
				maleToken, "Show boarding houses in " + CITY, null)).path("recommendedProperties");
		assertTrue(containsRecommendation(allPublic, MALE_PROPERTY_NAME));
		assertTrue(containsRecommendation(allPublic, FEMALE_PROPERTY_NAME));
		assertFalse(containsRecommendation(allPublic, HIDDEN_PROPERTY_NAME));
		assertFalse(containsRecommendation(allPublic, PENDING_PROPERTY_NAME));
	}

	@Test
	void namedBoardingSearchReturnsOnlyTheRequestedProperty() throws Exception {
		var token = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());

		var response = responseData(postChat(
				token, "show reehan boarding available rooms", null));
		var recommendations = response.path("recommendedProperties");

		assertEquals(1, recommendations.size());
		assertNotNull(findRecommendation(recommendations, MALE_PROPERTY_NAME));
		assertFalse(containsRecommendation(recommendations, FEMALE_PROPERTY_NAME));
		assertTrue(response.path("replyText").asText().contains(MALE_PROPERTY_NAME));
	}

	@Test
	void comparisonSearchReturnsBothRequestedProperties() throws Exception {
		var token = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());

		var response = responseData(postChat(
				token, "compare Reehan's boarding and Karthi's House", null));
		var recommendations = response.path("recommendedProperties");
		var comparison = response.path("comparison");

		assertEquals(2, recommendations.size());
		assertNotNull(findRecommendation(recommendations, MALE_PROPERTY_NAME));
		assertNotNull(findRecommendation(recommendations, FEMALE_PROPERTY_NAME));
		assertEquals("COMPLETE", comparison.path("status").asText());
		assertEquals(MALE_PROPERTY_NAME, comparison.path("propertyA").path("name").asText());
		assertEquals(FEMALE_PROPERTY_NAME, comparison.path("propertyB").path("name").asText());
		assertEquals(3, comparison.path("propertyA").path("rooms").size());
		assertEquals(1, comparison.path("propertyB").path("rooms").size());
		assertEquals("AI-M-101",
				comparison.path("propertyA").path("rooms").get(0).path("roomNumber").asText());
		assertEquals("AI-F-101",
				comparison.path("propertyB").path("rooms").get(0).path("roomNumber").asText());
		assertEquals("18000",
				comparison.path("propertyA").path("rooms").get(0).path("pricePerBed").asText());
		assertEquals(5, comparison.path("factors").get(4).path("propertyAValue").asInt());
		assertEquals(2, comparison.path("factors").get(4).path("propertyBValue").asInt());
		assertTrue(response.path("replyText").asText().contains("### Property A — " + MALE_PROPERTY_NAME));
		assertTrue(response.path("replyText").asText().contains("### Property B — " + FEMALE_PROPERTY_NAME));
		assertTrue(response.path("replyText").asText().contains("| Available beds | 5 | 2 |"));
		assertFalse(response.path("replyText").asText().contains(HIDDEN_PROPERTY_NAME));

		var followUp = responseData(postChat(
				token,
				"Show the differences between these two properties",
				response.path("conversationId").asText()));
		assertEquals("COMPLETE", followUp.path("comparison").path("status").asText());
		assertEquals(MALE_PROPERTY_NAME,
				followUp.path("comparison").path("propertyA").path("name").asText());
		assertEquals(FEMALE_PROPERTY_NAME,
				followUp.path("comparison").path("propertyB").path("name").asText());

		var reversed = responseData(postChat(
				token, "Compare Karthi's House with Reehan's boarding", null));
		assertEquals(FEMALE_PROPERTY_NAME,
				reversed.path("comparison").path("propertyA").path("name").asText());
		assertEquals(MALE_PROPERTY_NAME,
				reversed.path("comparison").path("propertyB").path("name").asText());
	}

	@Test
	void comparisonReportsMissingPropertyWithoutProducingPartialComparison() throws Exception {
		var token = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		var response = responseData(postChat(
				token, "Compare Missing Boarding and Karthi's House", null));
		var comparison = response.path("comparison");

		assertEquals("INCOMPLETE", comparison.path("status").asText());
		assertEquals(1, comparison.path("missingProperties").size());
		assertEquals("Missing Boarding", comparison.path("missingProperties").get(0).asText());
		assertEquals(FEMALE_PROPERTY_NAME, comparison.path("propertyB").path("name").asText());
		assertEquals(0, comparison.path("factors").size());
		assertTrue(response.path("replyText").asText().contains("No active, verified listing matched"));
		assertTrue(response.path("replyText").asText().contains("I won't generate a comparison"));
		assertFalse(response.path("replyText").asText().contains("### Comparison"));
	}

	@Test
	void comparisonCanResolveOwnerNameOnlyThroughItsVerifiedListing() throws Exception {
		var token = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		var response = responseData(postChat(
				token, "Compare E2E AI Male Property Owner's boarding and Karthi's House", null));

		assertEquals("COMPLETE", response.path("comparison").path("status").asText());
		assertEquals(MALE_PROPERTY_NAME, response.path("comparison").path("propertyA").path("name").asText());
		assertEquals(FEMALE_PROPERTY_NAME, response.path("comparison").path("propertyB").path("name").asText());
	}

	@Test
	void uiShowsBothComparisonPropertiesAndTheirOwnRoomDetails() throws Exception {
		new LoginPage(driver).open().signIn(
				MALE_STUDENT_EMAIL, TestDataFactory.studentPassword(), "/student/dashboard");
		var page = new AiAssistantPage(driver).open();
		page.ask("Compare Reehan's boarding and Karthi's House");

		assertTrue(page.waitForResponse("Property A — " + MALE_PROPERTY_NAME));
		assertTrue(page.waitForResponse("Property B — " + FEMALE_PROPERTY_NAME));
		assertTrue(page.waitForResponse("Room AI-M-101"));
		assertTrue(page.waitForResponse("Room AI-F-101"));
		assertFalse(page.bodyText().contains(HIDDEN_PROPERTY_NAME));
	}

	@Test
	void searchesUsingSlashPerBedBudgetAndStudentUniversity() throws Exception {
		var token = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());

		var affordable = responseData(postChat(token, "LKR 18,000 / bed", null));
		assertTrue(affordable.path("criteria").toString().contains("maxPricePerBed: 18000"));
		assertNotNull(findRecommendation(affordable.path("recommendedProperties"), MALE_PROPERTY_NAME));

		var overBudget = responseData(postChat(token, "LKR 200 / bed", null));
		assertTrue(overBudget.path("criteria").toString().contains("maxPricePerBed: 200"));
		assertEquals(0, overBudget.path("recommendedProperties").size());
		assertTrue(overBudget.path("replyText").asText().contains("LKR 200 per bed"));

		var nearUniversity = responseData(postChat(
				token, "Find student accommodation near my university", null));
		assertTrue(nearUniversity.path("criteria").toString()
				.contains("university: University of Kelaniya"));
		assertNotNull(findRecommendation(nearUniversity.path("recommendedProperties"), MALE_PROPERTY_NAME));
		assertNotNull(findRecommendation(nearUniversity.path("recommendedProperties"), FEMALE_PROPERTY_NAME));
		assertTrue(nearUniversity.path("replyText").asText().contains(MALE_PROPERTY_NAME));
		assertTrue(nearUniversity.path("replyText").asText().contains(FEMALE_PROPERTY_NAME));
		assertFalse(nearUniversity.path("replyText").asText().contains("keep you posted"));
	}

	@Test
	void budgetSearchReturnsOnlyMatchingRoomsAndActualAvailableBeds() throws Exception {
		var token = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());

		var budget300 = responseData(postChat(token, "Show available rooms under LKR 300 per bed", null));
		var property300 = findRecommendation(
				budget300.path("recommendedProperties"), MALE_PROPERTY_NAME);
		assertNotNull(property300);
		assertEquals(1, property300.path("rooms").size());
		var room300 = property300.path("rooms").get(0);
		assertEquals("AI-M-102", room300.path("roomNumber").asText());
		assertEquals("300", room300.path("pricePerBed").asText());
		assertEquals(2, room300.path("totalBeds").asInt());
		assertEquals(1, room300.path("availableBeds").asInt());
		assertFalse(room300.path("beds").get(0).path("available").asBoolean());
		assertTrue(room300.path("beds").get(1).path("available").asBoolean());
		assertTrue(budget300.path("replyText").asText().contains("LKR 300 per bed"));

		var budget299 = responseData(postChat(token, "Show available rooms under LKR 299 per bed", null));
		assertEquals(0, budget299.path("recommendedProperties").size());
		assertEquals("No currently available rooms match your budget of LKR 299 per bed.",
				budget299.path("replyText").asText());

		var budget500 = responseData(postChat(token, "Show available rooms under LKR 500 per bed", null));
		var property500 = findRecommendation(
				budget500.path("recommendedProperties"), MALE_PROPERTY_NAME);
		assertNotNull(property500);
		assertEquals(2, property500.path("rooms").size());

		var budgetRange = responseData(postChat(
				token, "Find rooms between LKR 300 and LKR 500 per bed", null));
		assertTrue(budgetRange.path("criteria").toString().contains("minPricePerBed: 300"));
		assertTrue(budgetRange.path("criteria").toString().contains("maxPricePerBed: 500"));
		var rangedProperty = findRecommendation(
				budgetRange.path("recommendedProperties"), MALE_PROPERTY_NAME);
		assertNotNull(rangedProperty);
		assertEquals(2, rangedProperty.path("rooms").size());
	}

	@Test
	void budgetChangesReuseCurrentConversationSearchContext() throws Exception {
		var token = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		var first = responseData(postChat(token, "Show available rooms in " + CITY, null));
		var conversationId = first.path("conversationId").asText();

		var budget300 = responseData(postChat(token, "LKR 300 / bed", conversationId));
		assertTrue(budget300.path("criteria").toString().contains("maxPricePerBed: 300"));
		assertTrue(budget300.path("criteria").toString().contains(CITY));
		var budget500 = responseData(postChat(token, "Increase it to LKR 500 per bed", conversationId));
		assertTrue(budget500.path("criteria").toString().contains("maxPricePerBed: 500"));
		assertTrue(budget500.path("criteria").toString().contains(CITY));
		assertNotNull(findRecommendation(budget500.path("recommendedProperties"), MALE_PROPERTY_NAME));
	}

	@Test
	void assistantCannotCreateBookingsAndRequiresStudentAuthorization() throws Exception {
		var studentToken = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		assertEquals("0", runMongoValue("db.bookings.countDocuments({studentId:ObjectId('"
				+ MALE_STUDENT_ID + "')})"));
		var chat = postChat(studentToken, "Please book bed AI-M-101 for me", null);
		assertEquals(200, chat.statusCode());
		assertEquals("0", runMongoValue("db.bookings.countDocuments({studentId:ObjectId('"
				+ MALE_STUDENT_ID + "')})"));

		var ownerToken = login(MALE_OWNER_EMAIL, TestDataFactory.ownerPassword());
		assertEquals(403, apiGet("/ai/conversations", ownerToken).statusCode());
		assertEquals(403, postChat(ownerToken, "Hello", null).statusCode());
		assertEquals(401, apiGet("/ai/conversations", null).statusCode());
		assertEquals(401, postChat(null, "Hello", null).statusCode());
	}

	@Test
	void emptyChatStartsWithWelcomeAndPreventsEmptySubmission() throws Exception {
		var token = login(MALE_STUDENT_EMAIL, TestDataFactory.studentPassword());
		assertEquals(0, responseData(apiGet("/ai/conversations", token)).size());

		new LoginPage(driver).open().signIn(
				MALE_STUDENT_EMAIL, TestDataFactory.studentPassword(), "/student/dashboard");
		var page = new AiAssistantPage(driver).open();
		assertTrue(page.bodyText().contains("StayHuB's Boarding Assistant"));
		assertTrue(page.sendDisabledWhenEmpty());
		assertFalse(page.hasConversationHistorySelector());
		assertEquals("0", runMongoValue("db.chat_sessions.countDocuments({studentId:ObjectId('"
				+ MALE_STUDENT_ID + "')})"));
	}

	@Test
	void uiShowsLoadingResponseAndRestoresHistoryAfterRefresh() throws Exception {
		new LoginPage(driver).open().signIn(
				MALE_STUDENT_EMAIL, TestDataFactory.studentPassword(), "/student/dashboard");
		var page = new AiAssistantPage(driver).open();
		var question = "E2E_MOCK_DELAY: keep this conversation";
		page.ask(question);
		assertTrue(page.waitForLoadingIndicator());
		assertTrue(page.waitForResponse("E2E mock assistant response"));
		var conversationId = page.currentConversationId();
		assertTrue(org.bson.types.ObjectId.isValid(conversationId));

		driver.navigate().refresh();
		page.loadConversation(conversationId);
		new WebDriverWait(driver, Duration.ofSeconds(10))
				.until(d -> page.bodyText().contains(question)
						&& page.bodyText().contains("E2E mock assistant response"));
	}

	@Test
	void uiDisplaysProviderFailureFallbackWithoutLeakingProviderDetails() throws Exception {
		new LoginPage(driver).open().signIn(
				MALE_STUDENT_EMAIL, TestDataFactory.studentPassword(), "/student/dashboard");
		var page = new AiAssistantPage(driver).open();
		page.ask("E2E_MOCK_HTTP_ERROR");

		assertTrue(page.waitForResponse("AI response service is temporarily unavailable."));
		assertFalse(page.bodyText().contains("Synthetic local provider failure"));
	}

	private static HttpResponse<String> postChat(String token, String message, String conversationId)
			throws Exception {
		var payload = new LinkedHashMap<String, Object>();
		payload.put("message", message);
		if (conversationId != null) payload.put("conversationId", conversationId);
		return apiPostRaw("/ai/chat", JSON.writeValueAsString(payload), token);
	}

	private static HttpResponse<String> apiPostRaw(String path, String payload, String token) throws Exception {
		var request = HttpRequest.newBuilder()
				.uri(URI.create(API + path))
				.header("Content-Type", "application/json");
		if (token != null) request.header("Authorization", "Bearer " + token);
		return HTTP.send(request.POST(HttpRequest.BodyPublishers.ofString(payload)).build(),
				HttpResponse.BodyHandlers.ofString());
	}

	private static HttpResponse<String> apiGet(String path, String token) throws Exception {
		var request = HttpRequest.newBuilder().uri(URI.create(API + path));
		if (token != null) request.header("Authorization", "Bearer " + token);
		return HTTP.send(request.GET().build(), HttpResponse.BodyHandlers.ofString());
	}

	private static String login(String email, String password) throws Exception {
		var response = apiPostRaw("/auth/login",
				JSON.writeValueAsString(Map.of("email", email, "password", password)), null);
		assertEquals(200, response.statusCode(), "Synthetic AI E2E account login failed.");
		return JSON.readTree(response.body()).path("data").path("token").asText();
	}

	private static JsonNode responseData(HttpResponse<String> response) throws Exception {
		assertTrue(response.statusCode() >= 200 && response.statusCode() < 300,
				"Expected success response; received HTTP " + response.statusCode());
		return JSON.readTree(response.body()).path("data");
	}

	private static JsonNode findRecommendation(JsonNode recommendations, String propertyName) {
		for (JsonNode recommendation : recommendations) {
			if (propertyName.equals(recommendation.path("name").asText())) return recommendation;
		}
		return null;
	}

	private static boolean containsRecommendation(JsonNode recommendations, String propertyName) {
		return findRecommendation(recommendations, propertyName) != null;
	}

	private static void cleanupAbandonedAiFixtures() {
		runMongo(
				"const marker='" + FIXTURE_MARKER + "';"
				+ "const users=["
				+ "{id:ObjectId('" + MALE_STUDENT_ID + "'),email:'" + MALE_STUDENT_EMAIL
				+ "',name:'E2E AI Male Student',role:'STUDENT'},"
				+ "{id:ObjectId('" + FEMALE_STUDENT_ID + "'),email:'" + FEMALE_STUDENT_EMAIL
				+ "',name:'E2E AI Female Student',role:'STUDENT'},"
				+ "{id:ObjectId('" + MALE_OWNER_ID + "'),email:'" + MALE_OWNER_EMAIL
				+ "',name:'E2E AI Male Property Owner',role:'OWNER'},"
				+ "{id:ObjectId('" + FEMALE_OWNER_ID + "'),email:'" + FEMALE_OWNER_EMAIL
				+ "',name:'E2E AI Female Property Owner',role:'OWNER'},"
				+ "{id:ObjectId('" + HIDDEN_OWNER_ID + "'),email:'" + HIDDEN_OWNER_EMAIL
				+ "',name:'E2E AI Hidden Property Owner',role:'OWNER'},"
				+ "{id:ObjectId('" + PENDING_OWNER_ID + "'),email:'" + PENDING_OWNER_EMAIL
				+ "',name:'E2E AI Pending Property Owner',role:'OWNER'}];"
				+ "const ownedUsers=users.filter(user=>db.users.countDocuments({_id:user.id,email:user.email,"
				+ "fullName:user.name,role:user.role,$or:[{e2eFixture:marker},{e2eFixture:{$exists:false}}]})===1);"
				+ "const ownedUserIds=ownedUsers.map(user=>user.id);"
				+ "const studentIds=ownedUsers.filter(user=>user.role==='STUDENT').map(user=>user.id);"
				+ "const ownerProfiles=["
				+ "{userId:ObjectId('" + MALE_OWNER_ID + "'),email:'" + MALE_OWNER_EMAIL
				+ "',nicNumber:'E2E-AI-MALE-OWNER'},"
				+ "{userId:ObjectId('" + FEMALE_OWNER_ID + "'),email:'" + FEMALE_OWNER_EMAIL
				+ "',nicNumber:'E2E-AI-FEMALE-OWNER'},"
				+ "{userId:ObjectId('" + HIDDEN_OWNER_ID + "'),email:'" + HIDDEN_OWNER_EMAIL
				+ "',nicNumber:'E2E-AI-HIDDEN-OWNER'},"
				+ "{userId:ObjectId('" + PENDING_OWNER_ID + "'),email:'" + PENDING_OWNER_EMAIL
				+ "',nicNumber:'E2E-AI-PENDING-OWNER'}];"
				+ "const ownedOwnerIds=ownerProfiles.filter(profile=>ownedUsers.some(user=>"
				+ "user.id.equals(profile.userId))&&db.owners.countDocuments({userId:profile.userId,"
				+ "email:profile.email,nicNumber:profile.nicNumber,"
				+ "$or:[{e2eFixture:marker},{e2eFixture:{$exists:false}}]})===1)"
				+ ".map(profile=>profile.userId);"
				+ "const properties=["
				+ "{id:ObjectId('" + MALE_PROPERTY_ID + "'),ownerId:ObjectId('" + MALE_OWNER_ID
				+ "'),name:'" + MALE_PROPERTY_NAME + "',genderType:'MALE',status:'ACTIVE'},"
				+ "{id:ObjectId('" + FEMALE_PROPERTY_ID + "'),ownerId:ObjectId('" + FEMALE_OWNER_ID
				+ "'),name:'" + FEMALE_PROPERTY_NAME + "',genderType:'FEMALE',status:'ACTIVE'},"
				+ "{id:ObjectId('" + HIDDEN_PROPERTY_ID + "'),ownerId:ObjectId('" + HIDDEN_OWNER_ID
				+ "'),name:'" + HIDDEN_PROPERTY_NAME + "',genderType:'MALE',status:'HIDDEN'},"
				+ "{id:ObjectId('" + PENDING_PROPERTY_ID + "'),ownerId:ObjectId('" + PENDING_OWNER_ID
				+ "'),name:'" + PENDING_PROPERTY_NAME + "',genderType:'FEMALE',status:'ACTIVE'}];"
				+ "const ownedPropertyIds=properties.filter(property=>ownedOwnerIds.some(id=>"
				+ "id.equals(property.ownerId))&&db.properties.countDocuments({_id:property.id,"
				+ "ownerId:property.ownerId,propertyName:property.name,genderType:property.genderType,"
				+ "status:property.status,city:'" + CITY + "',description:'Synthetic E2E AI listing.',"
				+ "$or:[{e2eFixture:marker},{e2eFixture:{$exists:false}}]})===1)"
				+ ".map(property=>property.id);"
				+ "const rooms=["
				+ "{id:ObjectId('" + MALE_ROOM_ID + "'),propertyId:ObjectId('" + MALE_PROPERTY_ID
				+ "'),roomNumber:'AI-M-101'},"
				+ "{id:ObjectId('" + FEMALE_ROOM_ID + "'),propertyId:ObjectId('" + FEMALE_PROPERTY_ID
				+ "'),roomNumber:'AI-F-101'},"
				+ "{id:ObjectId('" + HIDDEN_ROOM_ID + "'),propertyId:ObjectId('" + HIDDEN_PROPERTY_ID
				+ "'),roomNumber:'AI-H-101'},"
				+ "{id:ObjectId('" + PENDING_ROOM_ID + "'),propertyId:ObjectId('" + PENDING_PROPERTY_ID
				+ "'),roomNumber:'AI-P-101'},"
				+ "{id:ObjectId('" + BUDGET_300_ROOM_ID + "'),propertyId:ObjectId('" + MALE_PROPERTY_ID
				+ "'),roomNumber:'AI-M-102'},"
				+ "{id:ObjectId('" + BUDGET_500_ROOM_ID + "'),propertyId:ObjectId('" + MALE_PROPERTY_ID
				+ "'),roomNumber:'AI-M-103'}];"
				+ "const ownedRoomIds=rooms.filter(room=>ownedPropertyIds.some(id=>"
				+ "id.equals(room.propertyId))&&db.rooms.countDocuments({_id:room.id,"
				+ "propertyId:room.propertyId,roomNumber:room.roomNumber,"
				+ "$or:[{e2eFixture:marker},{e2eFixture:{$exists:false}}]})===1)"
				+ ".map(room=>room.id);"
				+ "const conversationIds=db.chat_sessions.find({studentId:{$in:studentIds}},{_id:1})"
				+ ".toArray().map(item=>item._id.toHexString());"
				+ "db.chat_messages.deleteMany({$or:[{studentId:{$in:studentIds}},"
				+ "{conversationId:{$in:conversationIds}}]});"
				+ "db.chat_sessions.deleteMany({studentId:{$in:studentIds}});"
				+ "db.rooms.deleteMany({_id:{$in:ownedRoomIds}});"
				+ "db.properties.deleteMany({_id:{$in:ownedPropertyIds}});"
				+ "db.owners.deleteMany({userId:{$in:ownedOwnerIds}});"
				+ "db.users.deleteMany({_id:{$in:ownedUserIds}});");
	}

	private static void assertFixtureIdsUnused() {
		var userIds = List.of(MALE_STUDENT_ID, FEMALE_STUDENT_ID, MALE_OWNER_ID, FEMALE_OWNER_ID,
				HIDDEN_OWNER_ID, PENDING_OWNER_ID);
		var ownerIds = List.of(MALE_OWNER_ID, FEMALE_OWNER_ID, HIDDEN_OWNER_ID, PENDING_OWNER_ID);
		var propertyIds = List.of(MALE_PROPERTY_ID, FEMALE_PROPERTY_ID, HIDDEN_PROPERTY_ID, PENDING_PROPERTY_ID);
		var roomIds = List.of(MALE_ROOM_ID, FEMALE_ROOM_ID, HIDDEN_ROOM_ID, PENDING_ROOM_ID,
				BUDGET_300_ROOM_ID, BUDGET_500_ROOM_ID);
		var emails = List.of(MALE_STUDENT_EMAIL, FEMALE_STUDENT_EMAIL, MALE_OWNER_EMAIL, FEMALE_OWNER_EMAIL,
				HIDDEN_OWNER_EMAIL, PENDING_OWNER_EMAIL);
		var userObjectIds = userIds.stream().map(id -> "ObjectId('" + id + "')")
				.collect(java.util.stream.Collectors.joining(","));
		var ownerObjectIds = ownerIds.stream().map(id -> "ObjectId('" + id + "')")
				.collect(java.util.stream.Collectors.joining(","));
		var propertyObjectIds = propertyIds.stream().map(id -> "ObjectId('" + id + "')")
				.collect(java.util.stream.Collectors.joining(","));
		var roomObjectIds = roomIds.stream().map(id -> "ObjectId('" + id + "')")
				.collect(java.util.stream.Collectors.joining(","));
		var emailValues = emails.stream().map(email -> "'" + email + "'")
				.collect(java.util.stream.Collectors.joining(","));
		var result = runMongoValue(
				"db.users.countDocuments({_id:{$in:[" + userObjectIds + "]}})"
				+ "+db.users.countDocuments({email:{$in:[" + emailValues + "]}})"
				+ "+db.owners.countDocuments({userId:{$in:[" + ownerObjectIds + "]}})"
				+ "+db.properties.countDocuments({_id:{$in:[" + propertyObjectIds + "]}})"
				+ "+db.rooms.countDocuments({_id:{$in:[" + roomObjectIds + "]}})");
		if (!"0".equals(result)) {
			throw new IllegalStateException("AI E2E fixture identifiers already exist.");
		}
	}

	private static void requireLocalGroqMock() throws Exception {
		var response = HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(MOCK + "/healthz"))
				.timeout(Duration.ofSeconds(5))
				.GET()
				.build(), HttpResponse.BodyHandlers.ofString());
		assertEquals(200, response.statusCode());
		assertEquals("127.0.0.1", JSON.readTree(response.body()).path("bind").asText());
	}

	private static String runMongoValue(String expression) {
		try {
			var process = new ProcessBuilder(
					"mongosh.exe",
					"mongodb://127.0.0.1:27017/smartboarding_selenium_test",
					"--quiet",
					"--eval",
					"print(" + expression + ");")
					.redirectErrorStream(true)
					.start();
			var output = new String(process.getInputStream().readAllBytes()).trim();
			if (process.waitFor() != 0) {
				throw new IllegalStateException("AI E2E MongoDB verification failed.");
			}
			return output;
		} catch (Exception exception) {
			throw new IllegalStateException("AI E2E MongoDB verification failed.", exception);
		}
	}

	private static void runMongo(String javascript) {
		try {
			var process = new ProcessBuilder(
					"mongosh.exe",
					"mongodb://127.0.0.1:27017/smartboarding_selenium_test",
					"--quiet",
					"--eval",
					javascript)
					.redirectErrorStream(true)
					.redirectOutput(ProcessBuilder.Redirect.DISCARD)
					.start();
			if (process.waitFor() != 0) {
				throw new IllegalStateException("AI E2E fixture operation failed.");
			}
		} catch (Exception exception) {
			throw new IllegalStateException("AI E2E fixture operation failed.", exception);
		}
	}
}
