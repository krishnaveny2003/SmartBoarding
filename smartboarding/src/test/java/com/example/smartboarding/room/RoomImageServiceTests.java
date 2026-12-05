package com.example.smartboarding.room;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.UpdateDefinition;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;

import com.mongodb.client.result.UpdateResult;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.storage.SupabaseStorageService;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRole;

@ExtendWith(MockitoExtension.class)
class RoomImageServiceTests {
	private static final String PROPERTY_ID = "507f1f77bcf86cd799439011";
	private static final String OWNER_ID = "507f1f77bcf86cd799439012";
	private static final String ROOM_ONE_ID = "507f1f77bcf86cd799439013";
	private static final String ROOM_TWO_ID = "507f1f77bcf86cd799439014";

	@Mock
	private RoomService roomService;

	@Mock
	private MongoTemplate mongoTemplate;

	@Mock
	private SupabaseStorageService storageService;

	private RoomImageService roomImageService;
	private UserPrincipal ownerPrincipal;
	private Room roomOne;
	private Room roomTwo;

	@BeforeEach
	void setUp() {
		roomImageService = new RoomImageService(roomService, mongoTemplate, storageService, 5);
		var owner = new User();
		owner.setId(OWNER_ID);
		owner.setRole(UserRole.OWNER);
		ownerPrincipal = new UserPrincipal(owner);
		roomOne = room(ROOM_ONE_ID);
		roomTwo = room(ROOM_TWO_ID);
	}

	private void stubStorageResponses() {
		when(storageService.validateImage(any(byte[].class), anyString())).thenReturn("image/jpeg");
		when(storageService.publicUrl(anyString())).thenAnswer(invocation ->
				"https://storage.example.test/" + invocation.getArgument(0, String.class));
	}

	private void stubMatchedRoomUpdate() {
		var updateResult = org.mockito.Mockito.mock(UpdateResult.class);
		when(updateResult.getMatchedCount()).thenReturn(1L);
		when(mongoTemplate.updateFirst(any(Query.class), any(UpdateDefinition.class), eq(Room.class)))
				.thenReturn(updateResult);
	}

	@Test
	void uploadsEachBatchIntoItsOwnRoomGallery() {
		stubStorageResponses();
		stubMatchedRoomUpdate();
		when(roomService.getOwnedRoom(ROOM_ONE_ID, ownerPrincipal)).thenReturn(roomOne);
		when(roomService.getOwnedRoom(ROOM_TWO_ID, ownerPrincipal)).thenReturn(roomTwo);

		var firstRoomImages = roomImageService.upload(
				ROOM_ONE_ID,
				List.of(file("one.jpg"), file("two.jpg"), file("three.jpg")),
				ownerPrincipal);
		var secondRoomImages = roomImageService.upload(
				ROOM_TWO_ID,
				List.of(file("four.jpg"), file("five.jpg")),
				ownerPrincipal);

		assertEquals(3, firstRoomImages.size());
		assertEquals(2, secondRoomImages.size());
		assertTrue(firstRoomImages.stream().allMatch(image -> image.roomId().equals(ROOM_ONE_ID)));
		assertTrue(secondRoomImages.stream().allMatch(image -> image.roomId().equals(ROOM_TWO_ID)));
		assertTrue(firstRoomImages.stream().allMatch(image -> image.propertyId().equals(PROPERTY_ID)));
		assertTrue(secondRoomImages.stream().allMatch(image -> image.propertyId().equals(PROPERTY_ID)));

		var paths = ArgumentCaptor.forClass(String.class);
		verify(storageService, times(5)).upload(paths.capture(), any(byte[].class), eq("image/jpeg"));
		var firstRoomPrefix = "properties/" + PROPERTY_ID + "/rooms/" + ROOM_ONE_ID + "/";
		var secondRoomPrefix = "properties/" + PROPERTY_ID + "/rooms/" + ROOM_TWO_ID + "/";
		assertEquals(3, paths.getAllValues().stream().filter(path -> path.startsWith(firstRoomPrefix)).count());
		assertEquals(2, paths.getAllValues().stream().filter(path -> path.startsWith(secondRoomPrefix)).count());

		var queries = ArgumentCaptor.forClass(Query.class);
		var updates = ArgumentCaptor.forClass(UpdateDefinition.class);
		verify(mongoTemplate, times(2)).updateFirst(queries.capture(), updates.capture(), eq(Room.class));
		assertEquals(
				new ObjectId(ROOM_ONE_ID),
				queries.getAllValues().get(0).getQueryObject().get("_id"));
		assertEquals(
				new ObjectId(ROOM_TWO_ID),
				queries.getAllValues().get(1).getQueryObject().get("_id"));
		assertEquals(3, pushedImageCount(updates.getAllValues().get(0)));
		assertEquals(2, pushedImageCount(updates.getAllValues().get(1)));
	}

	@Test
	void rejectsAStudentBeforeAccessingRoomStorage() {
		var student = new User();
		student.setId("507f1f77bcf86cd799439015");
		student.setRole(UserRole.STUDENT);
		var studentPrincipal = new UserPrincipal(student);
		when(roomService.getOwnedRoom(ROOM_ONE_ID, studentPrincipal))
				.thenThrow(new AccessDeniedException("Only owners can manage rooms."));

		assertThrows(AccessDeniedException.class, () -> roomImageService.upload(
				ROOM_ONE_ID, List.of(file("one.jpg")), studentPrincipal));

		verify(storageService, never()).upload(anyString(), any(byte[].class), anyString());
		verify(mongoTemplate, never()).updateFirst(any(Query.class), any(UpdateDefinition.class), eq(Room.class));
	}

	@Test
	void deletesOnlyTheRequestedImageFromItsRoom() {
		stubMatchedRoomUpdate();
		var firstImage = image("image-101", "properties/101/room-1.jpg");
		var otherImage = image("image-102", "properties/101/room-2.jpg");
		roomOne.setImages(List.of(firstImage, otherImage));
		when(roomService.getOwnedRoom(ROOM_ONE_ID, ownerPrincipal)).thenReturn(roomOne);

		roomImageService.delete(ROOM_ONE_ID, "image-101", ownerPrincipal);

		verify(storageService).delete("properties/101/room-1.jpg");
		var query = ArgumentCaptor.forClass(Query.class);
		var update = ArgumentCaptor.forClass(UpdateDefinition.class);
		verify(mongoTemplate).updateFirst(query.capture(), update.capture(), eq(Room.class));
		assertEquals(new ObjectId(ROOM_ONE_ID), query.getValue().getQueryObject().get("_id"));
		var pull = (Document) update.getValue().getUpdateObject().get("$pull");
		var removedImage = (Document) pull.get("images");
		assertEquals("image-101", removedImage.get("imageId"));
		assertEquals("properties/101/room-1.jpg", removedImage.get("storagePath"));
	}

	@Test
	void cleansUploadedObjectsWhenAFileInTheBatchFails() {
		when(storageService.validateImage(any(byte[].class), anyString())).thenReturn("image/jpeg");
		when(roomService.getOwnedRoom(ROOM_ONE_ID, ownerPrincipal)).thenReturn(roomOne);
		var uploadCount = new AtomicInteger();
		doAnswer(invocation -> {
			if (uploadCount.incrementAndGet() == 2) {
				throw new IllegalStateException("Storage upload failed");
			}
			return null;
		}).when(storageService).upload(anyString(), any(byte[].class), anyString());

		assertThrows(IllegalStateException.class, () -> roomImageService.upload(
				ROOM_ONE_ID, List.of(file("one.jpg"), file("two.jpg")), ownerPrincipal));

		verify(storageService, times(2)).delete(anyString());
		verify(mongoTemplate, never()).updateFirst(any(Query.class), any(UpdateDefinition.class), eq(Room.class));
	}

	private static int pushedImageCount(UpdateDefinition update) {
		var push = (Document) update.getUpdateObject().get("$push");
		var images = (org.springframework.data.mongodb.core.query.Update.Modifiers) push.get("images");
		var each = images.getModifiers().stream()
				.filter(modifier -> modifier.getKey().equals("$each"))
				.findFirst()
				.orElseThrow();
		return java.lang.reflect.Array.getLength(each.getValue());
	}

	private static MockMultipartFile file(String name) {
		return new MockMultipartFile("files", name, "image/jpeg", new byte[] {1, 2, 3});
	}

	private static Room room(String roomId) {
		var room = new Room();
		room.setId(roomId);
		room.setPropertyId(new ObjectId(PROPERTY_ID));
		room.setOwnerId(new ObjectId(OWNER_ID));
		room.setRoomNumber(roomId.equals(ROOM_ONE_ID) ? "101" : "102");
		room.setType("Single");
		room.setStatus(RoomStatus.ACTIVE);
		return room;
	}

	private static RoomImage image(String imageId, String storagePath) {
		var image = new RoomImage();
		image.setImageId(imageId);
		image.setStoragePath(storagePath);
		return image;
	}
}
