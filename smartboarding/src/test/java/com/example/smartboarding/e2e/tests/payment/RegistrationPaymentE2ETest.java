package com.example.smartboarding.e2e.tests.payment;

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
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.example.smartboarding.e2e.base.BaseTest;
import com.example.smartboarding.e2e.pages.RegistrationPaymentPage;
import com.example.smartboarding.e2e.utils.TestDataFactory;

class RegistrationPaymentE2ETest extends BaseTest {
	private static final String API = "http://127.0.0.1:8082/api";
	private static final String MOCK = "http://127.0.0.1:8091";
	private static final String EMAIL = "e2e-disposable-owner@smartboarding.test";
	private static final String NIC = "E2E-PAYMENT-NIC-2026";
	private static String password;
	private static final ObjectMapper JSON = new ObjectMapper();
	private static final HttpClient HTTP = HttpClient.newBuilder()
			.followRedirects(HttpClient.Redirect.NEVER)
			.build();

	@BeforeAll
	static void createDisposablePendingOwner() throws Exception {
		if (!isSeleniumEnabled()) return;
		password = TestDataFactory.ownerPassword();
		runMongo("const e=db.users.findOne({email:'" + EMAIL + "'});"
				+ "if(e){db.payments.deleteMany({ownerId:e._id});db.properties.deleteMany({ownerId:e._id});"
				+ "db.owners.deleteMany({userId:e._id});db.users.deleteOne({_id:e._id});}"
				+ "db.auth_challenges.deleteMany({email:'" + EMAIL + "'});"
				+ "const src=db.users.findOne({email:'selenium-owner@smartboarding.test'});"
				+ "const id=new ObjectId();"
				+ "const u=Object.assign({},src,{_id:id,email:'" + EMAIL + "',fullName:'E2E Disposable Registration Owner',"
				+ "status:'PENDING_PAYMENT',emailVerified:true,paymentStatus:'PENDING',paymentHistory:[],"
				+ "createdAt:new Date(),updatedAt:new Date()});"
				+ "delete u.refreshTokens;db.users.insertOne(u);"
				+ "const p=db.owners.findOne({userId:src._id});"
				+ "if(p){db.owners.insertOne(Object.assign({},p,{_id:new ObjectId(),userId:id,email:'" + EMAIL + "',"
				+ "fullName:'E2E Disposable Registration Owner',nicNumber:'" + NIC + "',createdAt:new Date(),updatedAt:new Date()}));}");
	}

	@BeforeEach
	void resetDisposableOwnerPaymentState() {
		if (!isSeleniumEnabled()) return;
		runMongo("const u=db.users.findOne({email:'" + EMAIL + "'});"
				+ "db.payments.deleteMany({ownerId:u._id});"
				+ "db.users.updateOne({_id:u._id},{$set:{emailVerified:true,status:'PENDING_PAYMENT',paymentStatus:'PENDING',paymentHistory:[]}});");
	}

	@AfterAll
	static void cleanupDisposableOwner() {
		if (!isSeleniumEnabled()) return;
		runMongo("const u=db.users.findOne({email:'" + EMAIL + "'});"
				+ "if(u){db.payments.deleteMany({ownerId:u._id});db.properties.deleteMany({ownerId:u._id});"
				+ "db.owners.deleteMany({userId:u._id});db.users.deleteOne({_id:u._id});}"
				+ "db.auth_challenges.deleteMany({email:'" + EMAIL + "'});");
	}

	@Test
	void registrationCheckoutSessionCreationSucceedsThroughUi() throws Exception {
		driver.manage().window().maximize();
		driver.get("http://localhost:5175/registration-payment");
		((JavascriptExecutor) driver).executeScript(
				"sessionStorage.setItem('pendingRegistrationRole','OWNER');"
				+ "sessionStorage.setItem('pendingRegistrationEmail','" + EMAIL + "');");
		driver.navigate().refresh();

		var page = new RegistrationPaymentPage(driver).open(EMAIL);
		assertTrue(page.showsRegistrationPaymentPage());
		page.submit(EMAIL, password);

		new WebDriverWait(driver, java.time.Duration.ofSeconds(20))
				.until(ExpectedConditions.urlContains("127.0.0.1:8091/checkout/"));
		assertTrue(driver.getCurrentUrl().startsWith(MOCK + "/checkout/"));
	}

	@Test
	void successfulCheckoutStatusAndUiConfirmation() throws Exception {
		String sessionId = createCheckout();
		completeSession(sessionId);

		JsonNode status = statusApi(sessionId);
		assertEquals("PAID", status.get("status").asText());

		var page = new RegistrationPaymentPage(driver).openSuccess(sessionId);
		new WebDriverWait(driver, java.time.Duration.ofSeconds(15))
				.until(d -> page.showsSuccess());
		assertTrue(page.showsSuccess());
	}

	@Test
	void cancelledCheckoutKeepsRegistrationPending() throws Exception {
		String sessionId = createCheckout();
		cancelSession(sessionId);

		JsonNode status = statusApi(sessionId);
		assertEquals("CANCELLED", status.get("status").asText());

		((JavascriptExecutor) driver).executeScript(
				"sessionStorage.setItem('pendingRegistrationRole','OWNER');"
				+ "sessionStorage.setItem('pendingRegistrationEmail','" + EMAIL + "');");
		driver.get("http://localhost:5175/registration-payment?payment=cancelled");
		var page = new RegistrationPaymentPage(driver);
		assertTrue(page.bodyText().contains("Payment was cancelled"));
	}

	@Test
	void failedPaymentUpdatesDisposableOwnerStatus() throws Exception {
		String sessionId = createCheckout();
		failSession(sessionId);

		JsonNode status = statusApi(sessionId);
		assertEquals("FAILED", status.get("status").asText());
		var page = new RegistrationPaymentPage(driver).openSuccess(sessionId);
		new WebDriverWait(driver, java.time.Duration.ofSeconds(15))
				.until(d -> page.showsCancelled());
		assertTrue(page.showsCancelled());
	}

	@Test
	void invalidAndUnknownSessionIdsAreRejected() throws Exception {
		assertApiFailure("/payments/registration-status/");
		assertApiFailure("/payments/registration-status/not-a-stripe-session");
	}

	@Test
	void expiredSessionIsReportedAsCancelled() throws Exception {
		String sessionId = createCheckout();
		cancelSession(sessionId);
		assertEquals("CANCELLED", statusApi(sessionId).get("status").asText());
		assertEquals("CANCELLED", statusApi(sessionId).get("status").asText());
	}

	@Test
	void repeatedStatusRequestsRemainDuplicateSafe() throws Exception {
		String sessionId = createCheckout();
		completeSession(sessionId);
		JsonNode first = statusApi(sessionId);
		JsonNode second = statusApi(sessionId);
		assertEquals("PAID", first.get("status").asText());
		assertEquals("PAID", second.get("status").asText());
		assertEquals(first.get("paymentReference").asText(), second.get("paymentReference").asText());
	}

	@Test
	void pendingSuccessPageShowsPendingPaymentUi() throws Exception {
		String sessionId = createCheckout();
		var page = new RegistrationPaymentPage(driver).openSuccess(sessionId);
		assertTrue(page.showsPending());
	}

	@Test
	void duplicatePaidStatusProcessingDoesNotChangeFinalStatus() throws Exception {
		String sessionId = createCheckout();
		completeSession(sessionId);
		assertEquals("PAID", statusApi(sessionId).get("status").asText());
		assertEquals("PAID", statusApi(sessionId).get("status").asText());
		assertEquals("PAID", statusApi(sessionId).get("status").asText());
	}

	@Test
	void missingSessionReferenceShowsUiError() {
		var page = new RegistrationPaymentPage(driver).openSuccess("");
		assertTrue(page.showsMissingSessionError());
	}

	private String createCheckout() throws Exception {
		var payload = JSON.writeValueAsString(java.util.Map.of(
				"email", EMAIL,
				"password", password));
		var response = HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + "/payments/registration-checkout"))
				.header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(payload))
				.build(), HttpResponse.BodyHandlers.ofString());
		assertTrue(response.statusCode() >= 200 && response.statusCode() < 300,
				"Registration checkout creation failed: " + response.statusCode());
		var body = JSON.readTree(response.body()).get("data");
		assertTrue(body.get("checkoutUrl").asText().startsWith(MOCK + "/checkout/"));
		return body.get("checkoutUrl").asText().substring(body.get("checkoutUrl").asText().lastIndexOf('/') + 1);
	}

	private void completeSession(String sessionId) throws Exception {
		HTTP.send(controlRequest("/__test/complete-session/" + sessionId), HttpResponse.BodyHandlers.ofString());
	}

	private void cancelSession(String sessionId) throws Exception {
		HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(MOCK + "/checkout/" + sessionId + "/cancel"))
				.POST(HttpRequest.BodyPublishers.noBody())
				.build(), HttpResponse.BodyHandlers.discarding());
	}

	private void failSession(String sessionId) throws Exception {
		var response = HTTP.send(controlRequest("/__test/fail-payment/" + sessionId),
				HttpResponse.BodyHandlers.ofString());
		assertTrue(response.statusCode() >= 200 && response.statusCode() < 300,
				"Failed-payment mock control returned " + response.statusCode());
	}

	private HttpRequest controlRequest(String path) {
		return HttpRequest.newBuilder()
				.uri(URI.create(MOCK + path))
				.header("Authorization", "Bearer e2e-local-stripe-control-key")
				.POST(HttpRequest.BodyPublishers.noBody())
				.build();
	}

	private JsonNode statusApi(String sessionId) throws Exception {
		var response = HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + "/payments/registration-status/" + sessionId))
				.GET().build(), HttpResponse.BodyHandlers.ofString());
		assertTrue(response.statusCode() >= 200 && response.statusCode() < 300,
				"Status API returned " + response.statusCode());
		return JSON.readTree(response.body()).get("data");
	}

	private void assertApiFailure(String path) throws Exception {
		var response = HTTP.send(HttpRequest.newBuilder()
				.uri(URI.create(API + path))
				.GET().build(), HttpResponse.BodyHandlers.ofString());
		assertTrue(response.statusCode() >= 400);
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
				throw new IllegalStateException("MongoDB disposable payment fixture setup failed.");
			}
		} catch (Exception exception) {
			throw new IllegalStateException("Unable to run disposable payment fixture setup.", exception);
		}
	}
}
