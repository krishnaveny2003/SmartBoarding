package com.example.smartboarding.property;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.storage.SupabaseStorageService;
import com.example.smartboarding.property.dto.PropertyImageOrderRequest;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRole;

@ExtendWith(MockitoExtension.class)
class PropertyImageServiceTests {
	private static final String PROPERTY_ID = "507f1f77bcf86cd799439011";
	private static final String OWNER_ID = "507f1f77bcf86cd799439012";
	private static final byte[] PNG_CONTENT = {
			(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a
	};

	@Mock
	private PropertyService propertyService;

	@Mock
	private PropertyImageRepository imageRepository;

	@Mock
	private SupabaseStorageService storageService;

	private PropertyImageService propertyImageService;

	@BeforeEach
	void setUp() {
		propertyImageService = new PropertyImageService(propertyService, imageRepository, storageService, 5);
	}

	@Test
	void uploadsMultipleImagesAndStoresPrivateMetadataAndDisplayOrder() {
		var principal = new UserPrincipal(owner(OWNER_ID));
		when(propertyService.findOwnedProperty(PROPERTY_ID, principal)).thenReturn(property());
		when(storageService.validateImage(any(byte[].class), anyString())).thenReturn("image/png");
		when(imageRepository.findByPropertyIdOrderByDisplayOrderAsc(new ObjectId(PROPERTY_ID)))
				.thenReturn(new ArrayList<>());
		var nextId = new AtomicInteger(1);
		when(imageRepository.save(any(PropertyImage.class))).thenAnswer(invocation -> {
			var image = invocation.getArgument(0, PropertyImage.class);
			image.setId(new ObjectId(String.format("%024x", nextId.getAndIncrement())).toHexString());
			return image;
		});
		when(storageService.publicUrl(anyString())).thenAnswer(invocation ->
				"https://storage.example/" + invocation.getArgument(0, String.class));

		var result = propertyImageService.upload(PROPERTY_ID, List.of(
				image("front.png"), image("room.png")), principal);

		assertEquals(2, result.size());
		assertEquals("front.png", result.get(0).originalFileName());
		assertTrue(result.get(0).primary());
		assertEquals(0, result.get(0).displayOrder());
		assertFalse(result.get(1).primary());
		assertEquals(1, result.get(1).displayOrder());
		verify(storageService).upload(
				eq("properties/" + PROPERTY_ID + "/" + result.get(0).url().substring(
						result.get(0).url().lastIndexOf('/') + 1)),
				eq(PNG_CONTENT),
				eq("image/png"));
	}

	@Test
	void stripsPathAndControlCharactersFromClientFilenames() {
		var principal = new UserPrincipal(owner(OWNER_ID));
		when(propertyService.findOwnedProperty(PROPERTY_ID, principal)).thenReturn(property());
		when(storageService.validateImage(any(byte[].class), anyString())).thenReturn("image/png");
		when(imageRepository.findByPropertyIdOrderByDisplayOrderAsc(new ObjectId(PROPERTY_ID)))
				.thenReturn(new ArrayList<>());
		when(imageRepository.save(any(PropertyImage.class))).thenAnswer(invocation -> {
			var image = invocation.getArgument(0, PropertyImage.class);
			image.setId("507f1f77bcf86cd799439013");
			return image;
		});
		when(storageService.publicUrl(anyString())).thenReturn("https://storage.example/image.png");

		var result = propertyImageService.upload(PROPERTY_ID,
				List.of(image("folder\\front\r\nimage.png")), principal);

		assertEquals("frontimage.png", result.get(0).originalFileName());
	}

	@Test
	void validatesAllImagesBeforeStartingSupabaseUploads() {
		var principal = new UserPrincipal(owner(OWNER_ID));
		when(propertyService.findOwnedProperty(PROPERTY_ID, principal)).thenReturn(property());
		when(storageService.validateImage(any(byte[].class), anyString()))
				.thenReturn("image/png")
				.thenThrow(new IllegalArgumentException("Invalid image"));

		assertThrows(PropertyImageValidationException.class,
				() -> propertyImageService.upload(PROPERTY_ID, List.of(image("one.png"), image("two.png")), principal));

		verify(storageService, never()).upload(anyString(), any(byte[].class), anyString());
	}

	@Test
	void verifiesPropertyOwnershipBeforeDeletingAnImage() {
		var principal = new UserPrincipal(owner(OWNER_ID));
		when(propertyService.findOwnedProperty(PROPERTY_ID, principal))
				.thenThrow(new PropertyNotFoundException());

		assertThrows(PropertyNotFoundException.class,
				() -> propertyImageService.deleteImage(PROPERTY_ID, "507f1f77bcf86cd799439013", principal));

		verify(storageService, never()).delete(anyString());
	}

	@Test
	void updatesImageOrderOnlyWhenEveryPersistedImageIsProvidedOnce() {
		var principal = new UserPrincipal(owner(OWNER_ID));
		var first = propertyImage("507f1f77bcf86cd799439013", 0, true);
		var second = propertyImage("507f1f77bcf86cd799439014", 1, false);
		when(propertyService.findOwnedProperty(PROPERTY_ID, principal)).thenReturn(property());
		when(imageRepository.findByPropertyIdOrderByDisplayOrderAsc(new ObjectId(PROPERTY_ID)))
				.thenReturn(List.of(first, second));
		when(imageRepository.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
		when(storageService.publicUrl(anyString())).thenAnswer(invocation ->
				"https://storage.example/" + invocation.getArgument(0, String.class));

		var result = propertyImageService.updateOrder(PROPERTY_ID,
				new PropertyImageOrderRequest(List.of(second.getId(), first.getId())), principal);

		assertEquals(List.of(second.getId(), first.getId()),
				result.stream().map(image -> image.id()).toList());
		assertTrue(second.isPrimary());
		assertFalse(first.isPrimary());
		assertEquals(0, second.getDisplayOrder());
		assertEquals(1, first.getDisplayOrder());
	}

	@Test
	void rejectsImageOrderWhenAnImageIsMissingOrDuplicated() {
		var principal = new UserPrincipal(owner(OWNER_ID));
		var first = propertyImage("507f1f77bcf86cd799439013", 0, true);
		var second = propertyImage("507f1f77bcf86cd799439014", 1, false);
		when(propertyService.findOwnedProperty(PROPERTY_ID, principal)).thenReturn(property());
		when(imageRepository.findByPropertyIdOrderByDisplayOrderAsc(new ObjectId(PROPERTY_ID)))
				.thenReturn(List.of(first, second));

		assertThrows(PropertyImageValidationException.class,
				() -> propertyImageService.updateOrder(PROPERTY_ID,
						new PropertyImageOrderRequest(List.of(first.getId(), first.getId())), principal));

		verify(imageRepository, never()).saveAll(any());
	}

	private static MockMultipartFile image(String filename) {
		return new MockMultipartFile("files", filename, "image/png", PNG_CONTENT);
	}

	private static PropertyImage propertyImage(String id, int order, boolean primary) {
		var image = new PropertyImage();
		image.setId(id);
		image.setPropertyId(new ObjectId(PROPERTY_ID));
		image.setOwnerId(new ObjectId(OWNER_ID));
		image.setObjectPath("properties/" + PROPERTY_ID + "/" + id + ".png");
		image.setOriginalFileName(id + ".png");
		image.setContentType("image/png");
		image.setDisplayOrder(order);
		image.setPrimary(primary);
		return image;
	}

	private static Property property() {
		var property = new Property();
		property.setId(PROPERTY_ID);
		property.setOwnerId(new ObjectId(OWNER_ID));
		return property;
	}

	private static User owner(String id) {
		var user = new User();
		user.setId(id);
		user.setRole(UserRole.OWNER);
		return user;
	}
}
