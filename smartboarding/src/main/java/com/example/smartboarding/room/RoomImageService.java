package com.example.smartboarding.room;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.smartboarding.room.dto.RoomImageResponse;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.storage.SupabaseStorageService;
import com.example.smartboarding.user.UserRole;

@Service
public class RoomImageService {
	private static final Logger logger = LoggerFactory.getLogger(RoomImageService.class);

	private final RoomService roomService;
	private final MongoTemplate mongoTemplate;
	private final SupabaseStorageService storageService;
	private final int maximumFiles;

	public RoomImageService(
			RoomService roomService,
			MongoTemplate mongoTemplate,
			SupabaseStorageService storageService,
			@Value("${app.property.image.max-files:5}") int maximumFiles) {
		if (maximumFiles < 1 || maximumFiles > 5) {
			throw new IllegalArgumentException("Room image batch size must be between 1 and 5.");
		}
		this.roomService = roomService;
		this.mongoTemplate = mongoTemplate;
		this.storageService = storageService;
		this.maximumFiles = maximumFiles;
	}

	public List<RoomImageResponse> upload(
			String roomId,
			List<MultipartFile> files,
			UserPrincipal principal) {
		var room = roomService.getOwnedRoom(roomId, principal);
		if (files == null || files.isEmpty() || files.size() > maximumFiles) {
			throw new IllegalArgumentException("Upload between 1 and " + maximumFiles + " room photos at a time.");
		}

		var preparedFiles = files.stream().map(this::prepare).toList();
		var images = new ArrayList<RoomImage>();
		var uploadedPaths = new ArrayList<String>();
		var metadataUpdateAttempted = false;
		try {
			for (var prepared : preparedFiles) {
				var objectPath = "properties/" + room.getPropertyId().toHexString()
						+ "/rooms/" + room.getId() + "/" + UUID.randomUUID()
						+ "." + SupabaseStorageService.extensionFor(prepared.contentType());
				uploadedPaths.add(objectPath);
				storageService.upload(objectPath, prepared.content(), prepared.contentType());

				var image = new RoomImage();
				image.setImageId(UUID.randomUUID().toString());
				image.setStoragePath(objectPath);
				image.setOriginalFileName(prepared.originalFileName());
				image.setContentType(prepared.contentType());
				image.setUploadedAt(Instant.now());
				images.add(image);
			}

			var responses = images.stream()
					.map(image -> toResponse(room, image))
					.toList();
			metadataUpdateAttempted = true;
			var result = mongoTemplate.updateFirst(
					ownedRoomQuery(room, principal),
					new Update().push("images").each(images.toArray()),
					Room.class);
			if (result.getMatchedCount() != 1) {
				throw new RoomNotFoundException();
			}
			return responses;
		} catch (RuntimeException exception) {
			rollbackImages(room, principal, images, uploadedPaths, metadataUpdateAttempted);
			throw exception;
		}
	}

	public void delete(String roomId, String imageId, UserPrincipal principal) {
		var room = roomService.getOwnedRoom(roomId, principal);
		var image = room.getImages().stream()
				.filter(candidate -> candidate.getImageId().equals(imageId))
				.findFirst()
				.orElseThrow(RoomNotFoundException::new);

		storageService.delete(image.getStoragePath());
		var imageDocument = new Document("imageId", imageId)
				.append("storagePath", image.getStoragePath());
		var result = mongoTemplate.updateFirst(
				ownedRoomQuery(room, principal)
						.addCriteria(Criteria.where("images.imageId").is(imageId)),
				new Update().pull("images", imageDocument),
				Room.class);
		if (result.getMatchedCount() != 1) {
			throw new RoomNotFoundException();
		}
	}

	private RoomImageResponse toResponse(Room room, RoomImage image) {
		return new RoomImageResponse(
				image.getImageId(),
				room.getId(),
				room.getPropertyId().toHexString(),
				storageService.publicUrl(image.getStoragePath()),
				image.getOriginalFileName(),
				image.getContentType(),
				image.getUploadedAt());
	}

	private Query ownedRoomQuery(Room room, UserPrincipal principal) {
		if (principal == null || principal.getRole() != UserRole.OWNER) {
			throw new AccessDeniedException("Only owners can manage room photos.");
		}
		return Query.query(Criteria.where("_id").is(new ObjectId(room.getId()))
				.and("propertyId").is(room.getPropertyId())
				.and("ownerId").is(new ObjectId(principal.getUser().getId()))
				.and("status").ne(RoomStatus.DELETED));
	}

	private void rollbackImages(
			Room room,
			UserPrincipal principal,
			List<RoomImage> images,
			List<String> uploadedPaths,
			boolean metadataUpdateAttempted) {
		if (metadataUpdateAttempted && !images.isEmpty()) {
			try {
				mongoTemplate.updateFirst(
						ownedRoomQuery(room, principal),
						new Update().pull("images", new Document(
								"imageId",
								new Document("$in", images.stream()
										.map(RoomImage::getImageId)
										.toList()))),
						Room.class);
			} catch (RuntimeException rollbackException) {
				logger.error("Could not roll back room image metadata after upload failure: {}",
						rollbackException.getClass().getSimpleName());
			}
		}
		for (var path : uploadedPaths) {
			try {
				storageService.delete(path);
			} catch (RuntimeException cleanupException) {
				logger.error("Could not remove room image object after upload failure: {}",
						cleanupException.getClass().getSimpleName());
			}
		}
	}

	private PreparedFile prepare(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new IllegalArgumentException("Select a non-empty image file.");
		}
		try {
			var content = file.getBytes();
			var contentType = storageService.validateImage(content, file.getContentType());
			return new PreparedFile(content, contentType, sanitizeFilename(file.getOriginalFilename()));
		} catch (IOException exception) {
			throw new IllegalArgumentException("Unable to read one of the selected room photos.", exception);
		}
	}

	private static String sanitizeFilename(String filename) {
		if (filename == null || filename.isBlank()) {
			return "image";
		}
		var basename = filename.replace('\\', '/');
		basename = basename.substring(basename.lastIndexOf('/') + 1).trim();
		basename = basename.replaceAll("\\p{Cntrl}", "").trim();
		if (basename.isBlank()) {
			return "image";
		}
		return basename.length() <= 255 ? basename : basename.substring(basename.length() - 255);
	}

	private record PreparedFile(byte[] content, String contentType, String originalFileName) {
	}
}
