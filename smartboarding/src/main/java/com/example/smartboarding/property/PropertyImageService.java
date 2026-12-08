package com.example.smartboarding.property;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.example.smartboarding.property.dto.PropertyImageOrderRequest;
import com.example.smartboarding.property.dto.PropertyImageResponse;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.storage.SupabaseStorageService;

@Service
public class PropertyImageService {
	private static final Logger logger = LoggerFactory.getLogger(PropertyImageService.class);

	private final PropertyService propertyService;
	private final PropertyImageRepository imageRepository;
	private final SupabaseStorageService storageService;
	private final int maximumFiles;

	public PropertyImageService(
			PropertyService propertyService,
			PropertyImageRepository imageRepository,
			SupabaseStorageService storageService,
			@Value("${app.property.image.max-files:5}") int maximumFiles) {
		if (maximumFiles < 1 || maximumFiles > 5) {
			throw new IllegalArgumentException("Property image batch size must be between 1 and 5.");
		}
		this.propertyService = propertyService;
		this.imageRepository = imageRepository;
		this.storageService = storageService;
		this.maximumFiles = maximumFiles;
	}

	public List<PropertyImageResponse> upload(
			String propertyId,
			List<MultipartFile> files,
			UserPrincipal principal) {
		var property = propertyService.findOwnedProperty(propertyId, principal);
		if (files == null || files.isEmpty() || files.size() > maximumFiles) {
			throw new PropertyImageValidationException(
					"Upload between 1 and " + maximumFiles + " images at a time.");
		}

		var preparedFiles = files.stream().map(this::prepare).toList();
		var ownerId = property.getOwnerId();
		var propertyObjectId = new ObjectId(property.getId());
		normalizeGallery(propertyObjectId);
		var existingImages = imageRepository.findByPropertyIdOrderByDisplayOrderAsc(propertyObjectId);
		var nextOrder = existingImages.size();
		var needsPrimary = existingImages.stream().noneMatch(PropertyImage::isPrimary);
		var uploadedPaths = new ArrayList<String>();
		var savedImages = new ArrayList<PropertyImage>();
		try {
			for (var index = 0; index < preparedFiles.size(); index++) {
				var prepared = preparedFiles.get(index);
				var objectPath = "properties/" + property.getId() + "/" + UUID.randomUUID()
						+ "." + SupabaseStorageService.extensionFor(prepared.contentType());
				storageService.upload(objectPath, prepared.content(), prepared.contentType());
				uploadedPaths.add(objectPath);

				var image = new PropertyImage();
				image.setPropertyId(propertyObjectId);
				image.setOwnerId(ownerId);
				image.setObjectPath(objectPath);
				image.setOriginalFileName(prepared.originalFileName());
				image.setContentType(prepared.contentType());
				image.setUploadedAt(Instant.now());
				image.setPrimary(needsPrimary && index == 0);
				image.setDisplayOrder(nextOrder + index);
				savedImages.add(imageRepository.save(image));
			}
		} catch (RuntimeException exception) {
			cleanupFailedBatch(uploadedPaths, savedImages);
			throw exception;
		}
		return savedImages.stream().map(this::toResponse).toList();
	}

	public List<PropertyImageResponse> getImages(String propertyId, UserPrincipal principal) {
		var property = propertyService.getProperty(propertyId, principal);
		var propertyObjectId = new ObjectId(property.id());
		return imageRepository.findByPropertyIdOrderByDisplayOrderAsc(propertyObjectId)
				.stream()
				.map(this::toResponse)
				.toList();
	}

	public void deleteImage(String propertyId, String imageId, UserPrincipal principal) {
		var property = propertyService.findOwnedProperty(propertyId, principal);
		var propertyObjectId = new ObjectId(property.getId());
		var image = imageRepository.findByIdAndPropertyId(imageId, propertyObjectId)
				.orElseThrow(PropertyNotFoundException::new);
		if (!image.getOwnerId().equals(property.getOwnerId())) {
			throw new AccessDeniedException("The image does not belong to this owner.");
		}

		storageService.delete(image.getObjectPath());
		imageRepository.delete(image);
		normalizeGallery(propertyObjectId);
	}

	public List<PropertyImageResponse> setPrimary(
			String propertyId,
			String imageId,
			UserPrincipal principal) {
		var property = propertyService.findOwnedProperty(propertyId, principal);
		var propertyObjectId = new ObjectId(property.getId());
		var images = new ArrayList<>(imageRepository.findByPropertyIdOrderByDisplayOrderAsc(propertyObjectId));
		var selected = images.stream()
				.filter(image -> image.getId().equals(imageId))
				.findFirst()
				.orElseThrow(PropertyNotFoundException::new);
		images.remove(selected);
		images.add(0, selected);
		for (var index = 0; index < images.size(); index++) {
			var image = images.get(index);
			image.setPrimary(index == 0);
			image.setDisplayOrder(index);
		}
		return imageRepository.saveAll(images).stream().map(this::toResponse).toList();
	}

	public List<PropertyImageResponse> updateOrder(
			String propertyId,
			PropertyImageOrderRequest request,
			UserPrincipal principal) {
		var property = propertyService.findOwnedProperty(propertyId, principal);
		var propertyObjectId = new ObjectId(property.getId());
		var images = imageRepository.findByPropertyIdOrderByDisplayOrderAsc(propertyObjectId);
		var requestedIds = request.imageIds();
		if (requestedIds == null || requestedIds.isEmpty()) {
			throw new PropertyImageValidationException("Select images before changing their order.");
		}
		var currentIds = images.stream().map(PropertyImage::getId).collect(java.util.stream.Collectors.toSet());
		if (requestedIds.size() != images.size()
				|| new HashSet<>(requestedIds).size() != requestedIds.size()
				|| !currentIds.equals(new HashSet<>(requestedIds))) {
			throw new PropertyImageValidationException(
					"Provide each property image exactly once when changing its order.");
		}

		Map<String, PropertyImage> imagesById = new HashMap<>();
		images.forEach(image -> imagesById.put(image.getId(), image));
		var orderedImages = new ArrayList<PropertyImage>();
		for (var index = 0; index < requestedIds.size(); index++) {
			var image = imagesById.get(requestedIds.get(index));
			image.setDisplayOrder(index);
			image.setPrimary(index == 0);
			orderedImages.add(image);
		}
		return imageRepository.saveAll(orderedImages).stream().map(this::toResponse).toList();
	}

	private PreparedImage prepare(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new PropertyImageValidationException("Select a non-empty image file.");
		}
		try {
			var content = file.getBytes();
			String contentType;
			try {
				contentType = storageService.validateImage(content, file.getContentType());
			} catch (IllegalArgumentException exception) {
				throw new PropertyImageValidationException(exception.getMessage());
			}
			return new PreparedImage(content, contentType, sanitizeFilename(file.getOriginalFilename()));
		} catch (IOException exception) {
			throw new PropertyImageValidationException("Unable to read one of the selected image files.");
		}
	}

	private void normalizeGallery(ObjectId propertyId) {
		var images = new ArrayList<>(imageRepository.findByPropertyIdOrderByDisplayOrderAsc(propertyId));
		if (images.isEmpty()) {
			return;
		}
		var primaryIndex = -1;
		for (var index = 0; index < images.size(); index++) {
			if (images.get(index).isPrimary()) {
				primaryIndex = index;
				break;
			}
		}
		if (primaryIndex < 0) {
			primaryIndex = 0;
		}
		for (var index = 0; index < images.size(); index++) {
			var image = images.get(index);
			image.setDisplayOrder(index);
			image.setPrimary(index == primaryIndex);
		}
		imageRepository.saveAll(images);
	}

	private void cleanupFailedBatch(List<String> uploadedPaths, List<PropertyImage> savedImages) {
		for (var image : savedImages) {
			try {
				imageRepository.delete(image);
			} catch (RuntimeException exception) {
				logger.error("Could not remove property image metadata after upload failure: {}",
						exception.getClass().getSimpleName());
			}
		}
		for (var objectPath : uploadedPaths) {
			try {
				storageService.delete(objectPath);
			} catch (RuntimeException exception) {
				logger.error("Could not remove Supabase object {} after upload failure: {}",
						objectPath, exception.getClass().getSimpleName());
			}
		}
	}

	private PropertyImageResponse toResponse(PropertyImage image) {
		return new PropertyImageResponse(
				image.getId(),
				image.getPropertyId().toHexString(),
				image.getOriginalFileName(),
				image.getContentType(),
				storageService.publicUrl(image.getObjectPath()),
				image.getUploadedAt(),
				image.isPrimary(),
				image.getDisplayOrder());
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

	private record PreparedImage(byte[] content, String contentType, String originalFileName) {
	}
}
