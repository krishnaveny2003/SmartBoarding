package com.example.smartboarding.e2e.tests.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.WebDriverWait;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.pages.NotificationsPage;
import com.example.smartboarding.e2e.pages.OwnerDashboardPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;
import com.example.smartboarding.notification.NotificationType;

class NotificationLifecycleE2ETest extends BaseTest {
	private static final String API = "http://127.0.0.1:8082/api";
	private static final String STRIPE_MOCK = "http://127.0.0.1:8091";
	private static final ObjectMapper JSON = new ObjectMapper();
	private static final HttpClient HTTP = HttpClient.newBuilder().build();

	private static final String STUDENT_ID = "6b221a2dcb895e388a04c2a1";
	private static final String OTHER_STUDENT_ID = "6b221a2dcb895e388a04c2a2";
	private static final String OWNER_ID = "6b221b10854e0a3b17dadb55";
	private static final String PROPERTY_ID = "6b221309bebb44d694ffb301";
	private static final String ROOM_ID = "6b221409bebb44d694ffb311";

	private static final String STUDENT_EMAIL = "notifqa-ec12345@stu.kln.ac.lk";
	private static final String OTHER_STUDENT_EMAIL = "notifqb-ec12345@stu.kln.ac.lk";
	private static final String OWNER_EMAIL = "notify-owner@smartboarding.test";
	private static final String PROPERTY_NAME = "E2E Notification Boarding";
	private static final String ROOM_NUMBER = "E2E-NOTIF-101";
	private static final String BOOKING_PREFIX = "E2E-NOTIF-BOOK-";

	@BeforeAll
	static void createDisposableNotificationFixtures() {
		if (!isSeleniumEnabled()) return;
		assertFixtureIdsUnused();
		runMongo(
				"const sourceStudent=db.users.findOne({email:'testusr-qa12021733@stu.kln.ac.lk'});"
				+ "const sourceOwner=db.users.findOne({email:'selenium-owner@smartboarding.test'});"
				+ "const studentId=ObjectId('" + STUDENT_ID + "'), otherStudentId=ObjectId('" + OTHER_STUDENT_ID + "'),"
				+ "ownerId=ObjectId('" + OWNER_ID + "');"
				+ "function clone(source,id,email,name,role,gender,studentIdValue){"
				+ "const user=Object.assign({},source,{_id:id,email:email,fullName:name,username:email.split('@')[0],"
				+ "phone:'+94 77 '+id.toHexString().slice(-8),role:role,status:'ACTIVE',emailVerified:true,emailVerifiedAt:new Date(),"
				+ "paymentStatus:role==='OWNER'?'PAID':null,paymentHistory:[],gender:gender,studentId:studentIdValue,"
				+ "createdAt:new Date(),updatedAt:new Date()});delete user.refreshTokens;return user;}"
				+ "db.users.insertMany(["
				+ "clone(sourceStudent,studentId,'" + STUDENT_EMAIL + "','E2E Notification Student','STUDENT','MALE','E2E-NOTIF-STUDENT-A'),"
				+ "clone(sourceStudent,otherStudentId,'" + OTHER_STUDENT_EMAIL + "','E2E Notification Other Student','STUDENT','MALE','E2E-NOTIF-STUDENT-B'),"
				+ "clone(sourceOwner,ownerId,'" + OWNER_EMAIL + "','E2E Notification Owner','OWNER',null,null)]);"
				+ "db.owners.insertOne({_id:new ObjectId(),userId:ownerId,email:'" + OWNER_EMAIL + "',"
				+ "fullName:'E2E Notification Owner',phone:'+94 77 900 0001',nicNumber:'E2E-NOTIF-OWNER',"
				+ "verificationStatus:'APPROVED',address:'E2E Notification Address',createdAt:new Date(),updatedAt:new Date()});"
				+ "const now=new Date();"
				+ "db.properties.insertOne({_id:ObjectId('" + PROPERTY_ID + "'),ownerId:ownerId,"
				+ "propertyName:'" + PROPERTY_NAME + "',propertyType:'BOARDING_HOUSE',"
				+ "description:'Disposable notification E2E property.',address:'E2E Notification Address',"
				+ "city:'Kelaniya',nearestUniversity:'University of Kelaniya',genderType:'MALE',"
				+ "monthlyRent:NumberDecimal('25000'),depositAmount:NumberDecimal('25000'),"
				+ "latitude:6.9271,longitude:79.8612,status:'ACTIVE',amenities:[],createdAt:now,updatedAt:now});"
				+ "db.rooms.insertOne({_id:ObjectId('" + ROOM_ID + "'),propertyId:ObjectId('" + PROPERTY_ID + "'),"
				+ "ownerId:ownerId,roomNumber:'" + ROOM_NUMBER + "',type:'Single',totalBeds:2,"
				+ "pricePerBed:NumberDecimal('25000'),hasAttachedBath:true,facilities:[],"
				+ "description:'Disposable notification E2E room.',floorNumber:1,status:'ACTIVE',"
				+ "images:[],bedReservations:[],createdAt:now,updatedAt:now});");
	}

	@BeforeEach
	void resetDisposableNotificationRecords() {
		if (!isSeleniumEnabled()) return;
		runMongo("const ids=db.bookings.find({specialNotes:/^" + BOOKING_PREFIX + "/},{_id:1}).toArray().map(x=>x._id);"
				+ "if(ids.length){db.payments.deleteMany({bookingId:{$in:ids}});}"
				+ "db.bookings.deleteMany({specialNotes:/^" + BOOKING_PREFIX + "/});"
				+ "db.notifications.deleteMany({userId:{$in:[ObjectId('" + STUDENT_ID + "'),"
				+ "ObjectId('" + OTHER_STUDENT_ID + "'),ObjectId('" + OWNER_ID + "')]}});"
				+ "db.rooms.updateOne({_id:ObjectId('" + ROOM_ID + "')},{$set:{bedReservations:[]}});");
	}

	@AfterAll
	static void cleanupDisposableNotificationFixtures() {
		if (!isSeleniumEnabled()) return;
		cleanup();
	}

	@Test
	void paidBookingNotifiesOwnerAndStudentOnlyAfterPaymentAndDoesNotDuplicateOnRetry() throws Exception {
		var booking = createBooking("E2E-NOTIF-BOOK-payment");
		JsonNode ownerBeforePayment = notifications(login(OWNER_EMAIL, TestDataFactory.ownerPassword()));
		assertFalse(containsType(ownerBeforePayment, NotificationType.BOOKING_CREATED.name()));

		completeHoldingFee(booking);
		assertNotification(
				notifications(login(OWNER_EMAIL, TestDataFactory.ownerPassword())),
				NotificationType.BOOKING_CREATED.name(),
				"New booking request",
				"E2E Notification Student requested " + ROOM_NUMBER + " at " + PROPERTY_NAME);
		assertNotification(
				notifications(booking.studentToken()),
				NotificationType.PAYMENT_SUCCESS.name(),
				"Booking holding fee paid",
				"Your Rs. 200 holding fee for " + PROPERTY_NAME + " was confirmed.");

		assertTrue(apiGet("/payments/booking-holding-status/" + booking.sessionId(), booking.studentToken())
				.statusCode() < 300);
		assertEquals(1, countType(notifications(login(OWNER_EMAIL, TestDataFactory.ownerPassword())),
				NotificationType.BOOKING_CREATED.name()));
		assertEquals(1, countType(notifications(booking.studentToken()), NotificationType.PAYMENT_SUCCESS.name()));
	}

	@Test
	void ownerAcceptingPaidBookingNotifiesStudent() throws Exception {
		var booking = createPaidBooking("E2E-NOTIF-BOOK-accept");

		new LoginPage(driver).open().signIn(
				OWNER_EMAIL, TestDataFactory.ownerPassword(), "/owner/dashboard");
		var ownerPage = new OwnerDashboardPage(driver).openBookingRequests();
		assertTrue(ownerPage.containsBooking(PROPERTY_NAME, ROOM_NUMBER, "1"));
		ownerPage.acceptFirstDisplayedRequest();

		assertNotification(
				notifications(booking.studentToken()),
				NotificationType.BOOKING_CONFIRMED.name(),
				"Booking confirmed",
				"Your booking for " + PROPERTY_NAME + " was confirmed.");
	}

	@Test
	void ownerRejectingPaidBookingNotifiesStudent() throws Exception {
		var booking = createPaidBooking("E2E-NOTIF-BOOK-reject");

		new LoginPage(driver).open().signIn(
				OWNER_EMAIL, TestDataFactory.ownerPassword(), "/owner/dashboard");
		var ownerPage = new OwnerDashboardPage(driver).openBookingRequests();
		assertTrue(ownerPage.containsBooking(PROPERTY_NAME, ROOM_NUMBER, "1"));
		ownerPage.rejectFirstDisplayedRequest();

		assertNotification(
				notifications(booking.studentToken()),
				NotificationType.BOOKING_REJECTED.name(),
				"Booking rejected",
				"Your booking for " + PROPERTY_NAME + " was rejected.");
	}

	@Test
	void studentCanViewHistoryAndMarkNotificationsReadInUiAndApi() throws Exception {
		var booking = createPaidBooking("E2E-NOTIF-BOOK-read-ui");

		new LoginPage(driver).open().signIn(
				STUDENT_EMAIL, TestDataFactory.studentPassword(), "/student/dashboard");
		var page = new NotificationsPage(driver).open();
		assertTrue(page.containsNotification("Booking holding fee paid"));
		assertEquals(1, page.unreadCount());
		assertTrue(page.bodyText().contains("All Notifications (1)"));

		page.markAllAsRead();
		new WebDriverWait(driver, Duration.ofSeconds(10))
				.until(d -> page.unreadCount() == 0);

		JsonNode current = notifications(booking.studentToken());
		assertEquals(1, countType(current, NotificationType.PAYMENT_SUCCESS.name()));
		assertTrue(readByType(current, NotificationType.PAYMENT_SUCCESS.name()));
		assertEquals(0, notificationsUnread(booking.studentToken()).size());
	}

	@Test
	void studentNotificationPageShowsEmptyState() {
		new LoginPage(driver).open().signIn(
				STUDENT_EMAIL, TestDataFactory.studentPassword(), "/student/dashboard");
		var page = new NotificationsPage(driver).open();
		new WebDriverWait(driver, Duration.ofSeconds(10))
				.until(d -> page.showsEmptyState());
		assertTrue(page.showsEmptyState());
		assertEquals(0, page.unreadCount());
	}

	@Test
	void notificationsArePrivateToTheirStudentAndRequireAuthentication() throws Exception {
		var booking = createPaidBooking("E2E-NOTIF-BOOK-private");
		JsonNode own = notifications(booking.studentToken());
		String paymentNotificationId = findByType(own, NotificationType.PAYMENT_SUCCESS.name())
				.get("id").asText();
		String otherToken = login(OTHER_STUDENT_EMAIL, TestDataFactory.studentPassword());

		assertEquals(200, apiPutRaw("/notifications/" + paymentNotificationId + "/read",
				booking.studentToken()).statusCode());
		assertEquals(0, notificationsUnread(booking.studentToken()).size());
		assertFalse(notifications(otherToken).toString().contains(paymentNotificationId));
		assertEquals(404, apiPutRaw("/notifications/" + paymentNotificationId + "/read", otherToken).statusCode());
		assertEquals(401, apiGet("/notifications", null).statusCode());
	}

	private BookingFlow createPaidBooking(String notes) throws Exception {
		var booking = createBooking(notes);
		completeHoldingFee(booking);
		return booking;
	}

	private BookingFlow createBooking(String notes) throws Exception {
		String studentToken = login(STUDENT_EMAIL, TestDataFactory.studentPassword());
		String payload = """
				{"propertyId":"%s","roomId":"%s","bedId":"%s-bed-1",
				"moveInDate":"%s","stayDurationMonths":6,"paymentOption":"ONLINE","specialNotes":"%s"}
				""".formatted(PROPERTY_ID, ROOM_ID, ROOM_ID, LocalDate.now().plusDays(1), notes);
		var created = apiPostRaw("/bookings", payload, studentToken);
		assertTrue(created.statusCode() >= 200 && created.statusCode() < 300,
				"Booking creation returned HTTP " + created.statusCode());
		String bookingId = JSON.readTree(created.body()).get("data").get("id").asText();

		var checkout = apiPostRaw(
				"/payments/booking-holding-checkout",
				"{\"bookingId\":\"" + bookingId + "\"}",
				studentToken);
		assertTrue(checkout.statusCode() >= 200 && checkout.statusCode() < 300,
				"Holding-fee checkout returned HTTP " + checkout.statusCode());
		String checkoutUrl = JSON.readTree(checkout.body()).get("data").get("checkoutUrl").asText();
		String sessionId = checkoutUrl.substring(checkoutUrl.lastIndexOf('/') + 1);
		return new BookingFlow(bookingId, sessionId, studentToken);
	}

	private void completeHoldingFee(BookingFlow booking) throws Exception {
		var completed = HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(STRIPE_MOCK + "/checkout/" + booking.sessionId() + "/complete"))
				.POST(HttpRequest.BodyPublishers.noBody())
				.build(), HttpResponse.BodyHandlers.ofString());
		assertEquals(303, completed.statusCode(),
				"Loopback checkout should redirect after completing the synthetic payment.");
		var status = apiGet("/payments/booking-holding-status/" + booking.sessionId(), booking.studentToken());
		assertTrue(status.statusCode() >= 200 && status.statusCode() < 300);
	}

	private static JsonNode notifications(String token) throws Exception {
		var response = apiGet("/notifications", token);
		assertTrue(response.statusCode() >= 200 && response.statusCode() < 300);
		JsonNode root = JSON.readTree(response.body());
		return root.get("data") == null ? root : root.get("data");
	}

	private static JsonNode notificationsUnread(String token) throws Exception {
		var response = apiGet("/notifications/unread", token);
		assertTrue(response.statusCode() >= 200 && response.statusCode() < 300);
		JsonNode root = JSON.readTree(response.body());
		return root.get("data") == null ? root : root.get("data");
	}

	private static void assertNotification(JsonNode records, String type, String title, String message) {
		JsonNode record = findByType(records, type);
		assertNotNull(record, () -> "Expected notification type " + type
				+ " in API records " + records
				+ "; persisted records "
				+ runMongoValue("JSON.stringify(db.notifications.find({userId:{$in:[ObjectId('"
						+ STUDENT_ID + "'),ObjectId('" + OWNER_ID + "')]}})"
						+ ".sort({createdAt:-1}).toArray().map(x=>({userId:String(x.userId),type:x.type,"
						+ "bookingId:x.relatedBookingId?String(x.relatedBookingId):null})))"));
		assertEquals(title, record.get("title").asText());
		assertEquals(message, record.get("message").asText());
		assertFalse(record.get("isRead").asBoolean());
	}

	private static JsonNode findByType(JsonNode records, String type) {
		for (JsonNode record : records) {
			if (type.equals(record.path("type").asText())) {
				return record;
			}
		}
		return null;
	}

	private static int countType(JsonNode records, String type) {
		int count = 0;
		for (JsonNode record : records) {
			if (type.equals(record.path("type").asText())) count++;
		}
		return count;
	}

	private static boolean containsType(JsonNode records, String type) {
		return findByType(records, type) != null;
	}

	private static boolean readByType(JsonNode records, String type) {
		return findByType(records, type).path("isRead").asBoolean();
	}

	private static HttpResponse<String> apiGet(String path, String token) throws Exception {
		var request = HttpRequest.newBuilder().uri(URI.create(API + path));
		if (token != null) request.header("Authorization", "Bearer " + token);
		return HTTP.send(request.GET().build(), HttpResponse.BodyHandlers.ofString());
	}

	private static HttpResponse<String> apiPostRaw(String path, String payload, String token) throws Exception {
		return HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + path))
				.header("Authorization", "Bearer " + token)
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(payload))
				.build(), HttpResponse.BodyHandlers.ofString());
	}

	private static HttpResponse<String> apiPutRaw(String path, String token) throws Exception {
		return HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + path))
				.header("Authorization", "Bearer " + token)
				.PUT(HttpRequest.BodyPublishers.noBody())
				.build(), HttpResponse.BodyHandlers.ofString());
	}

	private static String login(String email, String password) throws Exception {
		var response = HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + "/auth/login"))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(
						JSON.writeValueAsString(java.util.Map.of("email", email, "password", password))))
				.build(), HttpResponse.BodyHandlers.ofString());
		assertEquals(200, response.statusCode(), "Synthetic test-account login failed.");
		return JSON.readTree(response.body()).get("data").get("token").asText();
	}

	private record BookingFlow(String bookingId, String sessionId, String studentToken) {}

	private static void assertFixtureIdsUnused() {
		String result = runMongoValue(
				"db.users.countDocuments({_id:{$in:[ObjectId('" + STUDENT_ID + "'),"
				+ "ObjectId('" + OTHER_STUDENT_ID + "'),ObjectId('" + OWNER_ID + "')]}})"
				+ "+db.properties.countDocuments({_id:ObjectId('" + PROPERTY_ID + "')})"
				+ "+db.rooms.countDocuments({_id:ObjectId('" + ROOM_ID + "')})"
				+ "+db.users.countDocuments({email:{$in:['" + STUDENT_EMAIL + "','"
				+ OTHER_STUDENT_EMAIL + "','" + OWNER_EMAIL + "']}})");
		if (!"0".equals(result)) {
			throw new IllegalStateException("Notification E2E fixture identifiers already exist.");
		}
	}

	private static void cleanup() {
		runMongo("const userIds=[ObjectId('" + STUDENT_ID + "'),ObjectId('" + OTHER_STUDENT_ID + "'),"
				+ "ObjectId('" + OWNER_ID + "')];"
				+ "const bookingIds=db.bookings.find({specialNotes:/^" + BOOKING_PREFIX + "/},{_id:1}).toArray().map(x=>x._id);"
				+ "if(bookingIds.length){db.payments.deleteMany({bookingId:{$in:bookingIds}});}"
				+ "db.bookings.deleteMany({specialNotes:/^" + BOOKING_PREFIX + "/});"
				+ "db.notifications.deleteMany({userId:{$in:userIds}});"
				+ "db.audit_logs.deleteMany({actorId:{$in:userIds}});"
				+ "db.rooms.deleteMany({_id:ObjectId('" + ROOM_ID + "')});"
				+ "db.properties.deleteMany({_id:ObjectId('" + PROPERTY_ID + "')});"
				+ "db.owners.deleteMany({userId:ObjectId('" + OWNER_ID + "')});"
				+ "db.users.deleteMany({_id:{$in:userIds}});");
	}

	private static String runMongoValue(String expression) {
		try {
			Process process = new ProcessBuilder(
					"mongosh.exe",
					"mongodb://127.0.0.1:27017/smartboarding_selenium_test",
					"--quiet",
					"--eval",
					"print(" + expression + ");")
					.redirectErrorStream(true)
					.start();
			String output = new String(process.getInputStream().readAllBytes()).trim();
			if (process.waitFor() != 0) {
				throw new IllegalStateException("Unable to validate notification E2E fixture identifiers.");
			}
			return output;
		} catch (Exception exception) {
			throw new IllegalStateException("Unable to validate notification E2E fixture identifiers.", exception);
		}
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
				throw new IllegalStateException("MongoDB notification E2E fixture operation failed.");
			}
		} catch (Exception exception) {
			throw new IllegalStateException("Unable to run notification E2E fixture operation.", exception);
		}
	}
}
