package com.example.smartboarding.storage;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class SupabaseStorageServiceTests {
	private static final String BASE_URL = "https://project.supabase.co";
	private static final String SERVICE_ROLE_KEY = "server-only-test-key";
	private static final String OBJECT_PATH = "properties/property-1/abc123.png";
	private static final byte[] PNG_CONTENT = {
			(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a
	};

	@Test
	void uploadsImageUsingBackendCredentialsAndReturnsObjectPath() {
		var builder = RestClient.builder();
		var server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo(BASE_URL + "/storage/v1/bucket/property-images"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("{\"id\":\"property-images\",\"public\":true}",
						MediaType.APPLICATION_JSON));
		server.expect(requestTo(BASE_URL + "/storage/v1/object/property-images/" + OBJECT_PATH))
				.andExpect(method(HttpMethod.PUT))
				.andExpect(header("apikey", SERVICE_ROLE_KEY))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + SERVICE_ROLE_KEY))
				.andExpect(header("x-upsert", "false"))
				.andExpect(content().contentType(MediaType.IMAGE_PNG))
				.andExpect(content().bytes(PNG_CONTENT))
				.andRespond(withSuccess());

		var service = new SupabaseStorageService(builder, BASE_URL, SERVICE_ROLE_KEY, "property-images");

		assertEquals(OBJECT_PATH, service.upload(OBJECT_PATH, PNG_CONTENT, "image/png"));
		server.verify();
	}

	@Test
	void makesAnExistingPropertyImageBucketPublicBeforeUploading() {
		var builder = RestClient.builder();
		var server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo(BASE_URL + "/storage/v1/bucket/property-images"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("{\"id\":\"property-images\",\"public\":false}",
						MediaType.APPLICATION_JSON));
		server.expect(requestTo(BASE_URL + "/storage/v1/bucket/property-images"))
				.andExpect(method(HttpMethod.PUT))
				.andExpect(content().json("{\"public\":true}"))
				.andRespond(withSuccess());
		server.expect(requestTo(BASE_URL + "/storage/v1/bucket/property-images"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("{\"id\":\"property-images\",\"public\":true}",
						MediaType.APPLICATION_JSON));
		server.expect(requestTo(BASE_URL + "/storage/v1/object/property-images/" + OBJECT_PATH))
				.andExpect(method(HttpMethod.PUT))
				.andRespond(withSuccess());

		var service = new SupabaseStorageService(builder, BASE_URL, SERVICE_ROLE_KEY, "property-images");

		assertEquals(OBJECT_PATH, service.upload(OBJECT_PATH, PNG_CONTENT, "image/png"));
		server.verify();
	}

	@Test
	void createsMissingPropertyImageBucketAsPublic() {
		var builder = RestClient.builder();
		var server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo(BASE_URL + "/storage/v1/bucket/property-images"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withStatus(HttpStatus.NOT_FOUND));
		server.expect(requestTo(BASE_URL + "/storage/v1/bucket"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(content().json("""
						{
						  "id": "property-images",
						  "name": "property-images",
						  "public": true,
						  "file_size_limit": 5242880,
						  "allowed_mime_types": ["image/png", "image/jpeg", "image/webp"]
						}
						"""))
				.andRespond(withSuccess());
		server.expect(requestTo(BASE_URL + "/storage/v1/bucket/property-images"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("{\"id\":\"property-images\",\"public\":true}",
						MediaType.APPLICATION_JSON));
		server.expect(requestTo(BASE_URL + "/storage/v1/object/property-images/" + OBJECT_PATH))
				.andExpect(method(HttpMethod.PUT))
				.andRespond(withSuccess());

		var service = new SupabaseStorageService(builder, BASE_URL, SERVICE_ROLE_KEY, "property-images");

		service.upload(OBJECT_PATH, PNG_CONTENT, "image/png");
		server.verify();
	}

	@Test
	void deletesImageUsingBackendCredentials() {
		var builder = RestClient.builder();
		var server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo(BASE_URL + "/storage/v1/object/property-images/" + OBJECT_PATH))
				.andExpect(method(HttpMethod.DELETE))
				.andExpect(header("apikey", SERVICE_ROLE_KEY))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + SERVICE_ROLE_KEY))
				.andRespond(withSuccess());

		var service = new SupabaseStorageService(builder, BASE_URL, SERVICE_ROLE_KEY, "property-images");

		service.delete(OBJECT_PATH);
		server.verify();
	}

	@Test
	void uploadsToASeparatePrivateBucket() {
		var builder = RestClient.builder();
		var server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo(BASE_URL + "/storage/v1/bucket/verification-evidence"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("{\"id\":\"verification-evidence\",\"public\":false}",
						MediaType.APPLICATION_JSON));
		server.expect(requestTo(BASE_URL + "/storage/v1/object/verification-evidence/" + OBJECT_PATH))
				.andExpect(method(HttpMethod.PUT))
				.andExpect(header("apikey", SERVICE_ROLE_KEY))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + SERVICE_ROLE_KEY))
				.andRespond(withSuccess());

		var service = new SupabaseStorageService(builder, BASE_URL, SERVICE_ROLE_KEY, "property-images");

		assertEquals(OBJECT_PATH,
				service.upload("verification-evidence", OBJECT_PATH, PNG_CONTENT, "image/png"));
		server.verify();
	}

	@Test
	void downloadsPrivateEvidenceUsingBackendCredentials() {
		var builder = RestClient.builder();
		var server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo(BASE_URL + "/storage/v1/bucket/verification-evidence"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("{\"id\":\"verification-evidence\",\"public\":false}",
						MediaType.APPLICATION_JSON));
		server.expect(requestTo(BASE_URL + "/storage/v1/object/verification-evidence/" + OBJECT_PATH))
				.andExpect(method(HttpMethod.GET))
				.andExpect(header("apikey", SERVICE_ROLE_KEY))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer " + SERVICE_ROLE_KEY))
				.andRespond(withSuccess(PNG_CONTENT, MediaType.IMAGE_PNG));

		var service = new SupabaseStorageService(builder, BASE_URL, SERVICE_ROLE_KEY, "property-images");

		assertArrayEquals(PNG_CONTENT, service.download("verification-evidence", OBJECT_PATH));
		server.verify();
	}

	@Test
	void createsMissingVerificationBucketAsPrivate() {
		var builder = RestClient.builder();
		var server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo(BASE_URL + "/storage/v1/bucket/verification-evidence"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withStatus(HttpStatus.NOT_FOUND));
		server.expect(requestTo(BASE_URL + "/storage/v1/bucket"))
				.andExpect(method(HttpMethod.POST))
				.andExpect(content().json("""
						{
						  "id": "verification-evidence",
						  "name": "verification-evidence",
						  "public": false,
						  "file_size_limit": 5242880,
						  "allowed_mime_types": ["image/png", "image/jpeg", "image/webp"]
						}
						"""))
				.andRespond(withSuccess());
		server.expect(requestTo(BASE_URL + "/storage/v1/bucket/verification-evidence"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("{\"id\":\"verification-evidence\",\"public\":false}",
						MediaType.APPLICATION_JSON));
		server.expect(requestTo(BASE_URL + "/storage/v1/object/verification-evidence/" + OBJECT_PATH))
				.andExpect(method(HttpMethod.PUT))
				.andRespond(withSuccess());

		var service = new SupabaseStorageService(builder, BASE_URL, SERVICE_ROLE_KEY, "property-images");

		service.upload("verification-evidence", OBJECT_PATH, PNG_CONTENT, "image/png");
		server.verify();
	}

	@Test
	void refusesToStoreVerificationEvidenceInAPublicBucket() {
		var builder = RestClient.builder();
		var server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo(BASE_URL + "/storage/v1/bucket/verification-evidence"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("{\"id\":\"verification-evidence\",\"public\":true}",
						MediaType.APPLICATION_JSON));

		var service = new SupabaseStorageService(builder, BASE_URL, SERVICE_ROLE_KEY, "property-images");

		assertThrows(SupabaseStorageException.class,
				() -> service.upload("verification-evidence", OBJECT_PATH, PNG_CONTENT, "image/png"));
		server.verify();
	}

	@Test
	void rejectsInvalidImageAndUnsafePathBeforeMakingRequest() {
		var builder = RestClient.builder();
		var server = MockRestServiceServer.bindTo(builder).build();
		var service = new SupabaseStorageService(builder, BASE_URL, SERVICE_ROLE_KEY, "property-images");

		assertThrows(IllegalArgumentException.class,
				() -> service.upload("../private/image.png", PNG_CONTENT, "image/png"));
		assertThrows(IllegalArgumentException.class,
				() -> service.upload(OBJECT_PATH, "<svg/>".getBytes(java.nio.charset.StandardCharsets.UTF_8), "image/png"));
		assertThrows(IllegalArgumentException.class,
				() -> service.upload(OBJECT_PATH, PNG_CONTENT, "image/jpeg"));
		assertThrows(IllegalArgumentException.class, () -> service.delete("../private/image.png"));

		server.verify();
	}

	@Test
	void rejectsImagesLargerThanFiveMegabytesBeforeMakingRequest() {
		var builder = RestClient.builder();
		var server = MockRestServiceServer.bindTo(builder).build();
		var service = new SupabaseStorageService(builder, BASE_URL, SERVICE_ROLE_KEY, "property-images");

		assertThrows(IllegalArgumentException.class,
				() -> service.upload(OBJECT_PATH, new byte[5 * 1024 * 1024 + 1], "image/png"));

		server.verify();
	}

	@Test
	void reportsMissingConfigurationOnlyWhenStorageIsUsed() {
		var service = new SupabaseStorageService(RestClient.builder(), "", "", "property-images");

		assertThrows(SupabaseStorageException.class,
				() -> service.upload(OBJECT_PATH, PNG_CONTENT, "image/png"));
	}

	@Test
	void createsPublicImageReferenceWithoutIncludingBackendCredentials() {
		var builder = RestClient.builder();
		var server = MockRestServiceServer.bindTo(builder).build();
		server.expect(requestTo(BASE_URL + "/storage/v1/bucket/property-images"))
				.andExpect(method(HttpMethod.GET))
				.andRespond(withSuccess("{\"id\":\"property-images\",\"public\":true}",
						MediaType.APPLICATION_JSON));
		var service = new SupabaseStorageService(
				builder, BASE_URL, SERVICE_ROLE_KEY, "property-images");

		assertEquals(BASE_URL + "/storage/v1/object/public/property-images/" + OBJECT_PATH,
				service.publicUrl(OBJECT_PATH));
		server.verify();
	}
}
