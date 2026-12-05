package com.example.smartboarding.storage;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Service
public class SupabaseStorageService {
	private static final long MAXIMUM_IMAGE_BYTES = 5 * 1024 * 1024;
	private static final String STORAGE_PATH = "/storage/v1/object/";
	private static final String PUBLIC_STORAGE_PATH = "/storage/v1/object/public/";
	private static final String BUCKET_PATH = "/storage/v1/bucket";

	private final RestClient restClient;
	private final String supabaseUrl;
	private final String serviceRoleKey;
	private final String bucket;
	private final Set<String> verifiedPublicBuckets = ConcurrentHashMap.newKeySet();
	private final Set<String> verifiedPrivateBuckets = ConcurrentHashMap.newKeySet();

	public SupabaseStorageService(
			RestClient.Builder restClientBuilder,
			@Value("${app.supabase.url:}") String supabaseUrl,
			@Value("${app.supabase.service-role-key:}") String serviceRoleKey,
			@Value("${app.supabase.bucket:property-images}") String bucket) {
		this.restClient = restClientBuilder.build();
		this.supabaseUrl = supabaseUrl;
		this.serviceRoleKey = serviceRoleKey;
		this.bucket = bucket;
	}

	public String upload(String objectPath, byte[] content, String declaredContentType) {
		validateObjectPath(objectPath);
		validateImage(content, declaredContentType);
		ensurePublicBucket(bucket);
		return uploadObject(bucket, objectPath, content, declaredContentType);
	}

	public String upload(
			String targetBucket,
			String objectPath,
			byte[] content,
			String declaredContentType) {
		ensurePrivateBucket(targetBucket);
		return uploadObject(targetBucket, objectPath, content, declaredContentType);
	}

	private String uploadObject(
			String targetBucket,
			String objectPath,
			byte[] content,
			String declaredContentType) {
		validateObjectPath(objectPath);
		var actualContentType = validateImage(content, declaredContentType);
		var uri = objectUri(targetBucket, objectPath);
		try {
			restClient.put()
					.uri(uri)
					.header("apikey", serviceRoleKey)
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + serviceRoleKey)
					.header("x-upsert", "false")
					.contentType(MediaType.parseMediaType(actualContentType))
					.body(content)
					.retrieve()
					.toBodilessEntity();
			return objectPath;
		} catch (RestClientException exception) {
			throw storageFailure("Supabase Storage upload failed", exception);
		}
	}

	public void delete(String objectPath) {
		deleteObject(bucket, objectPath);
	}

	public void delete(String targetBucket, String objectPath) {
		ensurePrivateBucket(targetBucket);
		deleteObject(targetBucket, objectPath);
	}

	private void deleteObject(String targetBucket, String objectPath) {
		validateObjectPath(objectPath);
		var uri = objectUri(targetBucket, objectPath);
		try {
			restClient.delete()
					.uri(uri)
					.header("apikey", serviceRoleKey)
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + serviceRoleKey)
					.retrieve()
					.toBodilessEntity();
		} catch (RestClientException exception) {
			throw storageFailure("Supabase Storage deletion failed", exception);
		}
	}

	public byte[] download(String targetBucket, String objectPath) {
		ensurePrivateBucket(targetBucket);
		validateObjectPath(objectPath);
		var uri = objectUri(targetBucket, objectPath);
		try {
			var content = restClient.get()
					.uri(uri)
					.header("apikey", serviceRoleKey)
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + serviceRoleKey)
					.retrieve()
					.body(byte[].class);
			if (content == null || content.length == 0) {
				throw new SupabaseStorageException("Supabase Storage returned an empty object.");
			}
			return content;
		} catch (RestClientException exception) {
			throw storageFailure("Supabase Storage download failed", exception);
		}
	}

	public String publicUrl(String objectPath) {
		validateObjectPath(objectPath);
		validateBucket(bucket);
		ensurePublicBucket(bucket);
		return configuredBaseUrl() + PUBLIC_STORAGE_PATH + bucket + "/" + objectPath;
	}

	public String validateImage(byte[] content, String declaredContentType) {
		if (content == null || content.length == 0 || content.length > MAXIMUM_IMAGE_BYTES) {
			throw new IllegalArgumentException("Images must be non-empty and no larger than 5 MB.");
		}
		var actualContentType = detectImageType(content);
		if (declaredContentType != null && !declaredContentType.isBlank()
				&& !actualContentType.equalsIgnoreCase(declaredContentType.trim())) {
			throw new IllegalArgumentException("The selected file type does not match its contents.");
		}
		return actualContentType;
	}

	public static String extensionFor(String contentType) {
		return switch (contentType.toLowerCase(java.util.Locale.ROOT)) {
			case MediaType.IMAGE_PNG_VALUE -> "png";
			case "image/webp" -> "webp";
			case MediaType.IMAGE_JPEG_VALUE -> "jpg";
			default -> throw new IllegalArgumentException("Unsupported image content type.");
		};
	}

	private URI objectUri(String targetBucket, String objectPath) {
		if (serviceRoleKey == null || serviceRoleKey.isBlank()) {
			throw new SupabaseStorageException("Supabase Storage is not configured.");
		}
		validateBucket(targetBucket);
		return URI.create(configuredBaseUrl() + STORAGE_PATH + targetBucket + "/" + objectPath);
	}

	private synchronized void ensurePrivateBucket(String targetBucket) {
		validateBucket(targetBucket);
		if (verifiedPrivateBuckets.contains(targetBucket)) {
			return;
		}
		var bucketUri = bucketUri(targetBucket);
		var bucketInfo = getBucketInfo(bucketUri);
		if (bucketInfo == null) {
			createPrivateBucket(targetBucket);
			bucketInfo = getBucketInfo(bucketUri);
		}
		if (bucketInfo == null || !(bucketInfo.get("public") instanceof Boolean isPublic)) {
			throw new SupabaseStorageException("Supabase verification bucket could not be verified.");
		}
		if (isPublic) {
			throw new SupabaseStorageException("The verification evidence bucket must be private.");
		}
		verifiedPrivateBuckets.add(targetBucket);
	}

	private synchronized void ensurePublicBucket(String targetBucket) {
		validateBucket(targetBucket);
		if (verifiedPublicBuckets.contains(targetBucket)) {
			return;
		}
		var bucketUri = bucketUri(targetBucket);
		var bucketInfo = getBucketInfo(bucketUri);
		if (bucketInfo == null) {
			createPublicBucket(targetBucket);
			bucketInfo = getBucketInfo(bucketUri);
		} else if (Boolean.FALSE.equals(bucketInfo.get("public"))) {
			updateBucketVisibility(bucketUri);
			bucketInfo = getBucketInfo(bucketUri);
		}
		if (bucketInfo == null || !Boolean.TRUE.equals(bucketInfo.get("public"))) {
			throw new SupabaseStorageException("The property image bucket could not be made public.");
		}
		verifiedPublicBuckets.add(targetBucket);
	}

	private Map<String, Object> getBucketInfo(URI bucketUri) {
		try {
			return restClient.get()
					.uri(bucketUri)
					.header("apikey", serviceRoleKey)
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + serviceRoleKey)
					.retrieve()
					.body(new ParameterizedTypeReference<>() {});
		} catch (HttpClientErrorException.NotFound exception) {
			return null;
		} catch (RestClientException exception) {
			throw storageFailure("Supabase verification bucket lookup failed", exception);
		}
	}

	private void createPrivateBucket(String targetBucket) {
		var request = Map.of(
				"id", targetBucket,
				"name", targetBucket,
				"public", false,
				"file_size_limit", MAXIMUM_IMAGE_BYTES,
				"allowed_mime_types", List.of("image/png", "image/jpeg", "image/webp"));
		try {
			restClient.post()
					.uri(configuredBaseUrl() + BUCKET_PATH)
					.header("apikey", serviceRoleKey)
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + serviceRoleKey)
					.contentType(MediaType.APPLICATION_JSON)
					.body(request)
					.retrieve()
					.toBodilessEntity();
		} catch (HttpClientErrorException.Conflict exception) {
			// A concurrent app instance may have created the bucket after our lookup.
		} catch (RestClientException exception) {
			throw storageFailure("Supabase verification bucket creation failed", exception);
		}
	}

	private void createPublicBucket(String targetBucket) {
		var request = Map.of(
				"id", targetBucket,
				"name", targetBucket,
				"public", true,
				"file_size_limit", MAXIMUM_IMAGE_BYTES,
				"allowed_mime_types", List.of("image/png", "image/jpeg", "image/webp"));
		try {
			restClient.post()
					.uri(configuredBaseUrl() + BUCKET_PATH)
					.header("apikey", serviceRoleKey)
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + serviceRoleKey)
					.contentType(MediaType.APPLICATION_JSON)
					.body(request)
					.retrieve()
					.toBodilessEntity();
		} catch (HttpClientErrorException.Conflict exception) {
			// A concurrent app instance may have created the bucket after our lookup.
		} catch (RestClientException exception) {
			throw storageFailure("Supabase property image bucket creation failed", exception);
		}
	}

	private void updateBucketVisibility(URI bucketUri) {
		try {
			restClient.put()
					.uri(bucketUri)
					.header("apikey", serviceRoleKey)
					.header(HttpHeaders.AUTHORIZATION, "Bearer " + serviceRoleKey)
					.contentType(MediaType.APPLICATION_JSON)
					.body(Map.of("public", true))
					.retrieve()
					.toBodilessEntity();
		} catch (RestClientException exception) {
			throw storageFailure("Supabase property image bucket visibility update failed", exception);
		}
	}

	private static SupabaseStorageException storageFailure(String operation, RestClientException exception) {
		var reason = exception instanceof RestClientResponseException responseException
				? "HTTP " + responseException.getStatusCode().value()
				: exception.getClass().getSimpleName();
		return new SupabaseStorageException(operation + " (" + reason + ").", exception);
	}

	private URI bucketUri(String targetBucket) {
		if (serviceRoleKey == null || serviceRoleKey.isBlank()) {
			throw new SupabaseStorageException("Supabase Storage is not configured.");
		}
		return URI.create(configuredBaseUrl() + BUCKET_PATH + "/" + targetBucket);
	}

	private String configuredBaseUrl() {
		if (supabaseUrl == null || supabaseUrl.isBlank()) {
			throw new SupabaseStorageException("Supabase Storage is not configured.");
		}
		try {
			var baseUri = URI.create(supabaseUrl.trim());
			var scheme = baseUri.getScheme();
			if (baseUri.getHost() == null
					|| !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
					|| (baseUri.getPath() != null && !baseUri.getPath().isEmpty() && !"/".equals(baseUri.getPath()))
					|| baseUri.getQuery() != null
					|| baseUri.getFragment() != null
					|| baseUri.getUserInfo() != null) {
				throw new IllegalArgumentException();
			}
			return supabaseUrl.trim().replaceAll("/+$", "");
		} catch (IllegalArgumentException exception) {
			throw new SupabaseStorageException("Supabase Storage URL is invalid.");
		}
	}

	private static void validateBucket(String bucket) {
		if (bucket == null || !bucket.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,62}")) {
			throw new SupabaseStorageException("Supabase Storage bucket is not configured.");
		}
	}

	private static void validateObjectPath(String objectPath) {
		if (objectPath == null || objectPath.isBlank() || objectPath.startsWith("/") || objectPath.endsWith("/")) {
			throw new IllegalArgumentException("A valid storage object path is required.");
		}
		for (var segment : objectPath.split("/", -1)) {
			if (segment.isEmpty() || ".".equals(segment) || "..".equals(segment)
					|| !segment.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,127}")) {
				throw new IllegalArgumentException("A valid storage object path is required.");
			}
		}
	}

	private static String detectImageType(byte[] content) {
		if (content.length >= 8
				&& (content[0] & 0xff) == 0x89 && content[1] == 0x50 && content[2] == 0x4e
				&& content[3] == 0x47 && content[4] == 0x0d && content[5] == 0x0a
				&& content[6] == 0x1a && content[7] == 0x0a) {
			return MediaType.IMAGE_PNG_VALUE;
		}
		if (content.length >= 3 && (content[0] & 0xff) == 0xff
				&& (content[1] & 0xff) == 0xd8 && (content[2] & 0xff) == 0xff) {
			return MediaType.IMAGE_JPEG_VALUE;
		}
		if (content.length >= 12
				&& new String(content, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")
				&& new String(content, 8, 4, StandardCharsets.US_ASCII).equals("WEBP")) {
			return "image/webp";
		}
		throw new IllegalArgumentException("Only JPEG, PNG, and WebP images are accepted.");
	}
}
