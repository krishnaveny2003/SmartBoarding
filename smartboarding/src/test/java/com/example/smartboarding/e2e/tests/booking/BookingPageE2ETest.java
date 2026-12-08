package com.example.smartboarding.e2e.tests.booking;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;

import org.bson.types.ObjectId;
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
import com.example.smartboarding.e2e.pages.BookingPage;
import com.example.smartboarding.e2e.pages.LoginPage;
import com.example.smartboarding.e2e.pages.OwnerDashboardPage;
import com.example.smartboarding.e2e.pages.PropertyDetailsPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class BookingPageE2ETest extends BaseTest {
	private static final String API = "http://127.0.0.1:8082/api";
	private static final String BOOKING_ROOM_ID = new ObjectId().toHexString();
	private static final String FEMALE_STUDENT_ID = new ObjectId().toHexString();
	private static final String BOOKING_ROOM_NUMBER = "E2E-BOOKING-ROOM-" + BOOKING_ROOM_ID.substring(18);
	private static final String FEMALE_STUDENT_EMAIL =
			"e2e-booking-female-" + FEMALE_STUDENT_ID + "@smartboarding.test";
	private static final ObjectMapper JSON = new ObjectMapper();
	private static final HttpClient HTTP = HttpClient.newBuilder()
			.followRedirects(HttpClient.Redirect.NEVER)
			.build();

	@BeforeAll
	static void prepareBookingFixtures() {
		if (!isSeleniumEnabled()) return;
		cleanupBookingRecords();
		runMongo("const oldRoomIds=db.rooms.find({roomNumber:/^E2E-BOOKING-ROOM-/},{_id:1})"
				+ ".toArray().map(x=>x._id);"
				+ "const oldStudentIds=db.users.find({email:/^e2e-booking-female-/},{_id:1})"
				+ ".toArray().map(x=>x._id);"
				+ "db.rooms.deleteMany({_id:{$in:oldRoomIds}});"
				+ "db.users.deleteMany({_id:{$in:oldStudentIds}});"
				+ "const sourceStudent=db.users.findOne({email:'" + TestDataFactory.studentEmail() + "'});"
				+ "const sourceRoom=db.rooms.findOne({roomNumber:'" + TestDataFactory.roomNumber() + "'});"
				+ "if(!sourceStudent||!sourceRoom)throw new Error('Prepared booking fixtures are unavailable.');"
				+ "const now=new Date();"
				+ "const female=Object.assign({},sourceStudent,{_id:ObjectId('" + FEMALE_STUDENT_ID + "'),"
				+ "email:'" + FEMALE_STUDENT_EMAIL + "',username:'e2e-booking-female-"
				+ FEMALE_STUDENT_ID + "',phone:'+94 77 " + FEMALE_STUDENT_ID.substring(16) + "',"
				+ "fullName:'E2E Booking Female Student',gender:'FEMALE',studentId:'E2E-BOOKING-FEMALE',"
				+ "status:'ACTIVE',emailVerified:true,emailVerifiedAt:now,createdAt:now,updatedAt:now});"
				+ "delete female.refreshTokens;"
				+ "const room=Object.assign({},sourceRoom,{_id:ObjectId('" + BOOKING_ROOM_ID + "'),"
				+ "roomNumber:'" + BOOKING_ROOM_NUMBER + "',totalBeds:2,bedReservations:[],"
				+ "createdAt:now,updatedAt:now});"
				+ "db.users.insertOne(female);db.rooms.insertOne(room);");
	}

	@AfterAll
	static void cleanBookingFixtures() {
		if (!isSeleniumEnabled()) return;
		cleanupBookingRecords();
		runMongo("db.rooms.deleteOne({_id:ObjectId('" + BOOKING_ROOM_ID + "')});"
				+ "db.users.deleteOne({_id:ObjectId('" + FEMALE_STUDENT_ID + "')});");
	}

	@BeforeEach
	void cleanCreatedBookings() {
		if (!isSeleniumEnabled()) return;
		cleanupBookingRecords();
		runMongo("db.rooms.updateOne({_id:ObjectId('" + BOOKING_ROOM_ID + "')},"
				+ "{$set:{bedReservations:[],totalBeds:2}});");
	}

	@Test
	void studentCanOpenBookingHistory() {
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(),
				TestDataFactory.studentPassword(),
				"/student/dashboard");

		assertTrue(new BookingPage(driver).open().currentUrl().contains("/student/bookings"));
	}

	@Test
	void studentCanViewAvailableBedsThroughApiAndUi() throws Exception {
		var token = login(TestDataFactory.studentEmail(), TestDataFactory.studentPassword());
		var rooms = apiGet("/properties/" + TestDataFactory.propertyId() + "/rooms"
				+ "?moveInDate=" + LocalDate.now().plusDays(1) + "&stayDurationMonths=6", token);
		var bookingRoom = findBookingRoom(rooms.get("data"));
		assertTrue(bookingRoom.get("beds").size() >= 2);
		assertTrue(bookingRoom.get("beds").toString().contains("\"available\":true"));

		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(), TestDataFactory.studentPassword(), "/student/dashboard");
		var details = new PropertyDetailsPage(driver).open(TestDataFactory.propertyId());
		assertTrue(details.containsRoomNumber(BOOKING_ROOM_NUMBER));
		assertTrue(details.bodyText().contains("Bed 1"));
		assertTrue(details.bodyText().contains("Bed 2"));
	}

	@Test
	void studentCanSubmitValidBooking() throws Exception {
		createBookingThroughUi("E2E-BOOKING-valid");
		assertTrue(driver.getCurrentUrl().contains("/checkout/")
				|| driver.getCurrentUrl().contains("127.0.0.1"));
	}

	@Test
	void bookingConfirmationIsDisplayedAfterMockHoldingFeePayment() throws Exception {
		completeBookingThroughUi("E2E-BOOKING-confirmation");
		new WebDriverWait(driver, java.time.Duration.ofSeconds(15))
				.until(ExpectedConditions.urlContains("/student/bookings"));
		assertTrue(new BookingPage(driver).bodyText().contains("Stripe confirmed")
				|| new BookingPage(driver).bodyText().contains("Holding fee:")
				|| new BookingPage(driver).bodyText().contains("holding fee"));
	}

	@Test
	void bookingAppearsInStudentHistory() throws Exception {
		completeBookingThroughUi("E2E-BOOKING-history");
		new WebDriverWait(driver, java.time.Duration.ofSeconds(15))
				.until(ExpectedConditions.urlContains("/student/bookings"));
		assertTrue(new BookingPage(driver).containsBooking(
				TestDataFactory.propertyName(), BOOKING_ROOM_NUMBER, "1"));
	}

	@Test
	void ownerCanViewAndAcceptBookingRequest() throws Exception {
		String bookingId = createPaidBooking("E2E-BOOKING-owner-accept");
		assertTrue(bookingId.length() >= 24);

		new LoginPage(driver).open().signIn(
				TestDataFactory.ownerEmail(), TestDataFactory.ownerPassword(), "/owner/dashboard");
		var owner = new OwnerDashboardPage(driver).openBookingRequests();
		assertTrue(owner.containsBooking(
				TestDataFactory.propertyName(), BOOKING_ROOM_NUMBER, "1"));
		owner.acceptFirstDisplayedRequest();

		new WebDriverWait(driver, java.time.Duration.ofSeconds(15))
				.until(d -> d.findElement(By.tagName("body")).getText().contains("Confirmed"));
		assertTrue(owner.bodyText().contains("Confirmed"));

		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(), TestDataFactory.studentPassword(), "/student/dashboard");
		new BookingPage(driver).open();
		assertTrue(new BookingPage(driver).bodyText().contains("Confirmed"));
	}

	@Test
	void ownerCanRejectBookingRequestAndStatusUpdates() throws Exception {
		createPaidBooking("E2E-BOOKING-owner-reject");

		new LoginPage(driver).open().signIn(
				TestDataFactory.ownerEmail(), TestDataFactory.ownerPassword(), "/owner/dashboard");
		var owner = new OwnerDashboardPage(driver).openBookingRequests();
		assertTrue(owner.containsBooking(
				TestDataFactory.propertyName(), BOOKING_ROOM_NUMBER, "1"));
		owner.rejectFirstDisplayedRequest();

		new WebDriverWait(driver, java.time.Duration.ofSeconds(15))
				.until(d -> d.findElement(By.tagName("body")).getText().contains("Rejected"));
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(), TestDataFactory.studentPassword(), "/student/dashboard");
		new BookingPage(driver).open();
		assertTrue(new BookingPage(driver).bodyText().contains("Rejected"));
	}

	@Test
	void studentCannotBookUnavailableBed() throws Exception {
		createPaidBooking("E2E-BOOKING-unavailable");

		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(), TestDataFactory.studentPassword(), "/student/dashboard");
		var details = new PropertyDetailsPage(driver).open(TestDataFactory.propertyId());
		assertTrue(details.bedIsUnavailable(BOOKING_ROOM_NUMBER, "1"));

		var token = login(TestDataFactory.studentEmail(), TestDataFactory.studentPassword());
		var roomId = findRoomId(token);
		var payload = "{\"propertyId\":\"" + TestDataFactory.propertyId()
				+ "\",\"roomId\":\"" + roomId + "\",\"bedId\":\"" + roomId + "-bed-1"
				+ "\",\"moveInDate\":\"" + LocalDate.now().plusDays(1)
				+ "\",\"stayDurationMonths\":6,\"specialNotes\":\"E2E-BOOKING-unavailable-api\"}";
		var response = apiPostRaw("/bookings", payload, token);
		assertTrue(response.statusCode() >= 400);
	}

	@Test
	void studentCannotBookGenderIncompatibleProperty() throws Exception {
		new LoginPage(driver).open().signIn(
				FEMALE_STUDENT_EMAIL, TestDataFactory.studentPassword(), "/student/dashboard");
		var details = new PropertyDetailsPage(driver).open(TestDataFactory.propertyId());
		assertTrue(details.showsGenderRestriction());
	}

	@Test
	void bookingOneBedDoesNotMarkEveryBedInRoomBooked() throws Exception {
		createPaidBooking("E2E-BOOKING-individual-availability");

		var token = login(TestDataFactory.studentEmail(), TestDataFactory.studentPassword());
		var rooms = apiGet("/properties/" + TestDataFactory.propertyId() + "/rooms"
				+ "?moveInDate=" + LocalDate.now().plusDays(1) + "&stayDurationMonths=6", token);
		var beds = findBookingRoom(rooms.get("data")).get("beds");
		assertFalse(beds.get(0).get("available").asBoolean());
		assertTrue(beds.get(1).get("available").asBoolean());

		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(), TestDataFactory.studentPassword(), "/student/dashboard");
		var details = new PropertyDetailsPage(driver).open(TestDataFactory.propertyId());
		assertTrue(details.bedIsUnavailable(BOOKING_ROOM_NUMBER, "1"));
		assertTrue(details.bedIsAvailable(BOOKING_ROOM_NUMBER, "2"));
	}

	@Test
	void otherAvailableBedsRemainAvailable() throws Exception {
		createPaidBooking("E2E-BOOKING-other-bed");
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(), TestDataFactory.studentPassword(), "/student/dashboard");
		var details = new PropertyDetailsPage(driver).open(TestDataFactory.propertyId());
		assertTrue(details.bedIsUnavailable(BOOKING_ROOM_NUMBER, "1"));
		assertTrue(details.bedIsAvailable(BOOKING_ROOM_NUMBER, "2"));
	}

	private void createBookingThroughUi(String notes) {
		new LoginPage(driver).open().signIn(
				TestDataFactory.studentEmail(), TestDataFactory.studentPassword(), "/student/dashboard");
		var details = new PropertyDetailsPage(driver).open(TestDataFactory.propertyId());
		details.selectAvailableBed(BOOKING_ROOM_NUMBER, "1");
		details.openBookingModal();
		details.submitBooking(notes);
		new WebDriverWait(driver, java.time.Duration.ofSeconds(20))
				.until(d -> d.getCurrentUrl().contains("/checkout/")
						|| d.getCurrentUrl().contains("/student/bookings"));
	}

	private void completeBookingThroughUi(String notes) throws Exception {
		createBookingThroughUi(notes);
		var url = driver.getCurrentUrl();
		var sessionId = url.substring(url.lastIndexOf('/') + 1);
		HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create("http://127.0.0.1:8091/checkout/" + sessionId + "/complete"))
				.POST(HttpRequest.BodyPublishers.noBody())
				.build(), HttpResponse.BodyHandlers.discarding());
		var token = login(TestDataFactory.studentEmail(), TestDataFactory.studentPassword());
		apiGet("/payments/booking-holding-status/" + sessionId, token);
		driver.get("http://localhost:5175/student/bookings");
	}

	private String createPaidBooking(String notes) throws Exception {
		var token = login(TestDataFactory.studentEmail(), TestDataFactory.studentPassword());
		var roomId = findRoomId(token);
		var payload = "{\"propertyId\":\"" + TestDataFactory.propertyId()
				+ "\",\"roomId\":\"" + roomId + "\",\"bedId\":\"" + roomId + "-bed-1"
				+ "\",\"moveInDate\":\"" + LocalDate.now().plusDays(1)
				+ "\",\"stayDurationMonths\":6,\"specialNotes\":\"" + notes + "\"}";
		var created = apiPostRaw("/bookings", payload, token);
		if (created.statusCode() < 200 || created.statusCode() >= 300) {
			throw new IllegalStateException("Test booking API returned HTTP " + created.statusCode());
		}
		var booking = JSON.readTree(created.body()).get("data");
		var bookingId = booking.get("id").asText();
		var checkoutPayload = "{\"bookingId\":\"" + bookingId + "\"}";
		var checkout = apiPostRaw("/payments/booking-holding-checkout", checkoutPayload, token);
		if (checkout.statusCode() < 200 || checkout.statusCode() >= 300) {
			throw new IllegalStateException("Checkout API returned HTTP " + checkout.statusCode());
		}
		var checkoutUrl = JSON.readTree(checkout.body()).get("data").get("checkoutUrl").asText();
		var sessionId = checkoutUrl.substring(checkoutUrl.lastIndexOf('/') + 1);
		HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create("http://127.0.0.1:8091/checkout/" + sessionId + "/complete"))
				.POST(HttpRequest.BodyPublishers.noBody())
				.build(), HttpResponse.BodyHandlers.discarding());
		apiGet("/payments/booking-holding-status/" + sessionId, token);
		return bookingId;
	}

	private String findRoomId(String token) throws Exception {
		var rooms = apiGet("/properties/" + TestDataFactory.propertyId() + "/rooms"
				+ "?moveInDate=" + LocalDate.now().plusDays(1) + "&stayDurationMonths=6", token);
		return findBookingRoom(rooms.get("data")).get("id").asText();
	}

	private static JsonNode findBookingRoom(JsonNode rooms) {
		for (JsonNode room : rooms) {
			if (BOOKING_ROOM_NUMBER.equals(room.path("roomNumber").asText())) {
				return room;
			}
		}
		throw new IllegalStateException("Disposable booking room was not returned by the room API.");
	}

	private static void cleanupBookingRecords() {
		runMongo("const ids=db.bookings.find({specialNotes:/^E2E-BOOKING-/},{_id:1})"
				+ ".toArray().map(x=>x._id);"
				+ "if(ids.length){db.payments.deleteMany({bookingId:{$in:ids}});"
				+ "db.notifications.deleteMany({relatedBookingId:{$in:ids}});}"
				+ "db.bookings.deleteMany({specialNotes:/^E2E-BOOKING-/});");
	}

	private String login(String email, String password) throws Exception {
		var payload = JSON.writeValueAsString(java.util.Map.of("email", email, "password", password));
		var response = HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + "/auth/login"))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(payload))
				.build(), HttpResponse.BodyHandlers.ofString());
		if (response.statusCode() != 200) {
			throw new IllegalStateException("Login API returned HTTP " + response.statusCode());
		}
		return JSON.readTree(response.body()).get("data").get("token").asText();
	}

	private JsonNode apiGet(String path, String token) throws Exception {
		var response = HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + path))
				.header("Authorization", "Bearer " + token)
				.GET().build(), HttpResponse.BodyHandlers.ofString());
		if (response.statusCode() >= 400) {
			throw new IllegalStateException("API GET " + path + " returned HTTP " + response.statusCode());
		}
		return JSON.readTree(response.body());
	}

	private HttpResponse<String> apiPostRaw(String path, String payload, String token) throws Exception {
		return HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + path))
				.header("Authorization", "Bearer " + token)
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(payload))
				.build(), HttpResponse.BodyHandlers.ofString());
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
				throw new IllegalStateException("MongoDB E2E fixture setup failed.");
			}
		} catch (Exception exception) {
			throw new IllegalStateException("Unable to run isolated MongoDB fixture setup.", exception);
		}
	}
}
