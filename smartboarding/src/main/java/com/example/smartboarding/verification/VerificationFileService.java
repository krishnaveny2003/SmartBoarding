package com.example.smartboarding.verification;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.storage.SupabaseStorageService;
import com.example.smartboarding.user.UserRole;

@Service
public class VerificationFileService {
	private static final Logger logger = LoggerFactory.getLogger(VerificationFileService.class);
	private static final List<String> ALLOWED_PURPOSES = List.of("utility-bills", "nic", "house-deeds");
	private static final Duration TEMPORARY_UPLOAD_TTL = Duration.ofHours(24);

	private final GridFsTemplate gridFsTemplate;
	private final VerificationUploadRepository uploadRepository;
	private final SupabaseStorageService storageService;
	private final String verificationBucket;
	private final long maximumBytes;

	public VerificationFileService(
			GridFsTemplate gridFsTemplate,
			VerificationUploadRepository uploadRepository,
			SupabaseStorageService storageService,
			@Value("${app.supabase.verification-bucket:verification-evidence}") String verificationBucket,
			@Value("${app.verification.upload-max-bytes:5242880}") long maximumBytes) {
		if (maximumBytes <= 0 || maximumBytes > 5 * 1024 * 1024) {
			throw new IllegalArgumentException("Verification upload limit must be between 1 and 5 MB.");
		}
		this.gridFsTemplate = gridFsTemplate;
		this.uploadRepository = uploadRepository;
		this.storageService = storageService;
		this.verificationBucket = verificationBucket;
		this.maximumBytes = maximumBytes;
	}

	public String upload(String ownerId, String purpose, MultipartFile file) {
		if (!ALLOWED_PURPOSES.contains(purpose)) {
			throw new IllegalArgumentException("Unsupported verification document category.");
		}
		if (file == null || file.isEmpty() || file.getSize() > maximumBytes) {
			throw new IllegalArgumentException("Select a non-empty image no larger than 5 MB.");
		}
		var ownerObjectId = parseObjectId(ownerId);
		var bytes = readBytes(file);
		if (bytes.length == 0 || bytes.length > maximumBytes) {
			throw new IllegalArgumentException("Select a non-empty image no larger than 5 MB.");
		}
		var contentType = detectImageType(bytes);
		var declaredType = file.getContentType();
		if (declaredType != null && !declaredType.isBlank()
				&& !declaredType.equalsIgnoreCase(contentType)) {
			throw new IllegalArgumentException("The selected file type does not match its contents.");
		}

		var storedId = new ObjectId();
		var objectPath = objectPathFor(ownerObjectId, purpose, storedId.toHexString(), contentType);
		storageService.upload(verificationBucket, objectPath, bytes, contentType);
		var upload = new VerificationUpload();
		upload.setId(storedId.toHexString());
		upload.setOwnerId(ownerObjectId);
		upload.setPurpose(purpose);
		upload.setStoragePath(objectPath);
		upload.setContentType(contentType);
		upload.setUploadedAt(Instant.now());
		upload.setExpiresAt(Instant.now().plus(TEMPORARY_UPLOAD_TTL));
		try {
			uploadRepository.save(upload);
		} catch (RuntimeException exception) {
			try {
				storageService.delete(verificationBucket, objectPath);
			} catch (RuntimeException cleanupException) {
				exception.addSuppressed(cleanupException);
			}
			throw exception;
		}
		return upload.getId();
	}

	@EventListener(ApplicationReadyEvent.class)
	public void migrateLegacyUploadsToSupabase() {
		var legacyUploads = uploadRepository.findByStoragePathIsNull();
		for (var upload : legacyUploads) {
			if (upload.getExpiresAt() != null && !upload.getExpiresAt().isAfter(Instant.now())) {
				continue;
			}
			try {
				migrateLegacyUpload(upload);
			} catch (RuntimeException exception) {
				logger.warn("Could not migrate verification upload {} to Supabase: {}",
						upload.getId(), exception.getMessage());
			}
		}
	}

	public void validateSubmissionFile(String ownerId, String fileId, String purpose) {
		var ownerObjectId = parseObjectId(ownerId);
		var upload = ownedUpload(fileId, ownerObjectId);
		if (!purpose.equals(upload.getPurpose())) {
			throw new AccessDeniedException("The uploaded file is not valid for this document category.");
		}
		if (upload.getExpiresAt() != null && !upload.getExpiresAt().isAfter(Instant.now())) {
			throw new VerificationNotFoundException();
		}
	}

	public void attach(String ownerId, String fileId, String purpose, ObjectId verificationId) {
		validateSubmissionFile(ownerId, fileId, purpose);
		var upload = ownedUpload(fileId, parseObjectId(ownerId));
		if (upload.getVerificationId() != null && !upload.getVerificationId().equals(verificationId)) {
			throw new AccessDeniedException("The uploaded file is already attached to another verification request.");
		}
		upload.setVerificationId(verificationId);
		upload.setExpiresAt(null);
		uploadRepository.save(upload);
	}

	public void detach(String ownerId, String fileId, ObjectId verificationId) {
		var upload = ownedUpload(fileId, parseObjectId(ownerId));
		if (!verificationId.equals(upload.getVerificationId())) {
			throw new AccessDeniedException("The uploaded file is not attached to this verification request.");
		}
		upload.setVerificationId(null);
		upload.setExpiresAt(Instant.now().plus(TEMPORARY_UPLOAD_TTL));
		uploadRepository.save(upload);
	}

	public void deleteAttachedIfExists(String ownerId, String fileId, ObjectId verificationId) {
		if (!ObjectId.isValid(fileId)) {
			return;
		}
		var ownerObjectId = parseObjectId(ownerId);
		var upload = uploadRepository.findById(fileId).orElse(null);
		if (upload == null) {
			return;
		}
		if (!ownerObjectId.equals(upload.getOwnerId())
				|| !verificationId.equals(upload.getVerificationId())) {
			throw new AccessDeniedException("The uploaded file is not attached to this verification request.");
		}
		deleteStoredObject(upload);
		uploadRepository.delete(upload);
	}

	public VerificationFileContent read(String fileId, UserPrincipal principal) {
		if (!ObjectId.isValid(fileId)) {
			throw new VerificationNotFoundException();
		}
		var upload = uploadRepository.findById(fileId).orElseThrow(VerificationNotFoundException::new);
		var isAdministrator = principal.getRole() == UserRole.ADMIN;
		if (!isAdministrator && !upload.getOwnerId().toHexString().equals(principal.getUser().getId())) {
			throw new AccessDeniedException("You cannot access this verification document.");
		}
		if (!isAdministrator && upload.getExpiresAt() != null && !upload.getExpiresAt().isAfter(Instant.now())) {
			throw new VerificationNotFoundException();
		}
		if (upload.getStoragePath() != null && !upload.getStoragePath().isBlank()) {
			var contentType = upload.getContentType();
			if (contentType == null || !contentType.startsWith("image/")) {
				throw new VerificationNotFoundException();
			}
			return new VerificationFileContent(
					new ByteArrayResource(storageService.download(verificationBucket, upload.getStoragePath())),
					contentType);
		}
		var gridFsFile = gridFsTemplate.findOne(
				Query.query(Criteria.where("_id").is(parseObjectId(fileId))));
		if (gridFsFile == null) {
			throw new VerificationNotFoundException();
		}
		var metadata = gridFsFile.getMetadata();
		var contentType = metadata == null ? null : metadata.getString("contentType");
		if (contentType == null || !contentType.startsWith("image/")) {
			throw new VerificationNotFoundException();
		}
		return new VerificationFileContent(gridFsTemplate.getResource(gridFsFile), contentType);
	}

	@Scheduled(fixedDelayString = "${app.verification.upload-cleanup-interval-ms:3600000}")
	public void removeExpiredUploads() {
		var expiredUploads = uploadRepository.findByExpiresAtBefore(Instant.now());
		for (var upload : expiredUploads) {
			deleteStoredObject(upload);
			uploadRepository.delete(upload);
		}
	}

	private void deleteStoredObject(VerificationUpload upload) {
		if (upload.getStoragePath() != null && !upload.getStoragePath().isBlank()) {
			storageService.delete(verificationBucket, upload.getStoragePath());
		} else if (ObjectId.isValid(upload.getId())) {
			gridFsTemplate.delete(Query.query(Criteria.where("_id").is(new ObjectId(upload.getId()))));
		}
	}

	private void migrateLegacyUpload(VerificationUpload upload) {
		if (!ObjectId.isValid(upload.getId()) || upload.getOwnerId() == null
				|| !ALLOWED_PURPOSES.contains(upload.getPurpose())) {
			throw new IllegalArgumentException("The legacy verification upload metadata is invalid.");
		}
		var objectId = new ObjectId(upload.getId());
		var gridFsFile = gridFsTemplate.findOne(Query.query(Criteria.where("_id").is(objectId)));
		if (gridFsFile == null) {
			throw new VerificationNotFoundException();
		}
		var metadata = gridFsFile.getMetadata();
		var declaredContentType = metadata == null ? null : metadata.getString("contentType");
		var bytes = readGridFsBytes(gridFsTemplate.getResource(gridFsFile));
		var contentType = storageService.validateImage(bytes, declaredContentType);
		var objectPath = objectPathFor(upload.getOwnerId(), upload.getPurpose(), upload.getId(), contentType);
		storageService.upload(verificationBucket, objectPath, bytes, contentType);

		upload.setStoragePath(objectPath);
		upload.setContentType(contentType);
		try {
			uploadRepository.save(upload);
		} catch (RuntimeException exception) {
			try {
				storageService.delete(verificationBucket, objectPath);
			} catch (RuntimeException cleanupException) {
				exception.addSuppressed(cleanupException);
			}
			throw exception;
		}
		try {
			gridFsTemplate.delete(Query.query(Criteria.where("_id").is(objectId)));
		} catch (RuntimeException exception) {
			logger.warn("Supabase migration succeeded for verification upload {}, but GridFS cleanup failed: {}",
					upload.getId(), exception.getMessage());
		}
		logger.info("Migrated verification upload {} to Supabase Storage", upload.getId());
	}

	private VerificationUpload ownedUpload(String fileId, ObjectId ownerId) {
		if (!ObjectId.isValid(fileId)) {
			throw new VerificationNotFoundException();
		}
		var upload = uploadRepository.findById(fileId).orElseThrow(VerificationNotFoundException::new);
		if (!upload.getOwnerId().equals(ownerId)) {
			throw new AccessDeniedException("The uploaded file does not belong to this account.");
		}
		return upload;
	}

	private static ObjectId parseObjectId(String value) {
		if (!ObjectId.isValid(value)) {
			throw new VerificationNotFoundException();
		}
		return new ObjectId(value);
	}

	private static byte[] readBytes(MultipartFile file) {
		try {
			return file.getBytes();
		} catch (IOException exception) {
			throw new IllegalArgumentException("Unable to read the uploaded file.");
		}
	}

	private static byte[] readGridFsBytes(GridFsResource resource) {
		try (var inputStream = resource.getInputStream()) {
			return inputStream.readAllBytes();
		} catch (IOException exception) {
			throw new IllegalStateException("Unable to read a legacy verification image.", exception);
		}
	}

	private static String objectPathFor(ObjectId ownerId, String purpose, String fileId, String contentType) {
		return "verification/" + ownerId.toHexString() + "/" + purpose + "/"
				+ fileId + "." + extensionFor(contentType);
	}

	private static String detectImageType(byte[] bytes) {
		if (bytes.length >= 8
				&& (bytes[0] & 0xff) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4e
				&& bytes[3] == 0x47 && bytes[4] == 0x0d && bytes[5] == 0x0a
				&& bytes[6] == 0x1a && bytes[7] == 0x0a) {
			return "image/png";
		}
		if (bytes.length >= 3 && (bytes[0] & 0xff) == 0xff
				&& (bytes[1] & 0xff) == 0xd8 && (bytes[2] & 0xff) == 0xff) {
			return "image/jpeg";
		}
		if (bytes.length >= 12
				&& new String(bytes, 0, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("RIFF")
				&& new String(bytes, 8, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("WEBP")) {
			return "image/webp";
		}
		throw new IllegalArgumentException("Only JPEG, PNG, and WebP images are accepted.");
	}

	private static String extensionFor(String contentType) {
		return switch (contentType.toLowerCase(Locale.ROOT)) {
			case "image/png" -> "png";
			case "image/webp" -> "webp";
			default -> "jpg";
		};
	}
}
