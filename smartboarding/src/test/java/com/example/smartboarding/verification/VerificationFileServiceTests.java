package com.example.smartboarding.verification;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.gridfs.GridFsResource;
import org.springframework.data.mongodb.gridfs.GridFsTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.mock.web.MockMultipartFile;

import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.storage.SupabaseStorageService;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRole;
import com.mongodb.client.gridfs.model.GridFSFile;

@ExtendWith(MockitoExtension.class)
class VerificationFileServiceTests {
	@Mock
	private GridFsTemplate gridFsTemplate;

	@Mock
	private VerificationUploadRepository uploadRepository;

	@Mock
	private SupabaseStorageService storageService;

	private static final String VERIFICATION_BUCKET = "verification-evidence";
	private static final byte[] PNG_CONTENT = {
			(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a
	};

	@Test
	void rejectsImageWithUnsupportedContentsBeforeGridFsStorage() {
		var service = service();
		var file = new MockMultipartFile(
				"file", "evidence.svg", "image/svg+xml", "<svg></svg>".getBytes(java.nio.charset.StandardCharsets.UTF_8));

		assertThrows(IllegalArgumentException.class,
				() -> service.upload("507f1f77bcf86cd799439011", "utility-bills", file));

		verify(storageService, never()).upload(anyString(), anyString(), any(), anyString());
		verify(gridFsTemplate, never()).store(any(), any(String.class), any(String.class), any());
	}

	@Test
	void rejectsVerificationFileByActualBytesWhenMultipartSizeIsMisreported() {
		var service = service();
		var content = new byte[5 * 1024 * 1024 + 1];
		System.arraycopy(PNG_CONTENT, 0, content, 0, PNG_CONTENT.length);
		var file = new org.springframework.web.multipart.MultipartFile() {
			@Override
			public String getName() {
				return "file";
			}

			@Override
			public String getOriginalFilename() {
				return "bill.png";
			}

			@Override
			public String getContentType() {
				return "image/png";
			}

			@Override
			public boolean isEmpty() {
				return false;
			}

			@Override
			public long getSize() {
				return PNG_CONTENT.length;
			}

			@Override
			public byte[] getBytes() {
				return content;
			}

			@Override
			public InputStream getInputStream() {
				return new ByteArrayInputStream(content);
			}

			@Override
			public void transferTo(java.io.File destination) {
				throw new UnsupportedOperationException();
			}
		};

		assertThrows(IllegalArgumentException.class,
				() -> service.upload("507f1f77bcf86cd799439011", "utility-bills", file));

		verify(storageService, never()).upload(anyString(), anyString(), any(), anyString());
	}

	@Test
	void uploadsVerificationImagesToPrivateSupabaseBucketAndStoresMetadata() {
		var ownerId = "507f1f77bcf86cd799439011";
		when(storageService.upload(eq(VERIFICATION_BUCKET), anyString(), any(), eq("image/png")))
				.thenAnswer(invocation -> invocation.getArgument(1));
		when(uploadRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
		var file = new MockMultipartFile("file", "bill.png", "image/png", PNG_CONTENT);

		var fileId = service().upload(ownerId, "utility-bills", file);

		var savedUpload = ArgumentCaptor.forClass(VerificationUpload.class);
		verify(uploadRepository).save(savedUpload.capture());
		assertEquals(fileId, savedUpload.getValue().getId());
		assertEquals("image/png", savedUpload.getValue().getContentType());
		assertTrue(savedUpload.getValue().getStoragePath()
				.startsWith("verification/" + ownerId + "/utility-bills/"));
		verify(storageService).upload(
				eq(VERIFICATION_BUCKET), eq(savedUpload.getValue().getStoragePath()), eq(PNG_CONTENT), eq("image/png"));
		verify(gridFsTemplate, never()).store(any(InputStream.class), anyString(), anyString(), any());
	}

	@Test
	void doesNotAllowAnOwnerToReadAnotherOwnersDocument() {
		var ownerId = new ObjectId("507f1f77bcf86cd799439011");
		var fileId = "507f1f77bcf86cd799439012";
		var upload = new VerificationUpload();
		upload.setId(fileId);
		upload.setOwnerId(ownerId);
		when(uploadRepository.findById(fileId)).thenReturn(Optional.of(upload));

		var otherOwner = new User();
		otherOwner.setId("507f1f77bcf86cd799439013");
		otherOwner.setRole(UserRole.OWNER);

		assertThrows(AccessDeniedException.class,
				() -> service().read(fileId, new UserPrincipal(otherOwner)));

		verify(gridFsTemplate, never()).findOne(any());
	}

	@Test
	void readsSupabaseEvidenceThroughTheAuthenticatedBackend() throws Exception {
		var ownerId = new ObjectId("507f1f77bcf86cd799439011");
		var fileId = "507f1f77bcf86cd799439012";
		var storagePath = "verification/" + ownerId.toHexString() + "/utility-bills/" + fileId + ".png";
		var upload = new VerificationUpload();
		upload.setId(fileId);
		upload.setOwnerId(ownerId);
		upload.setStoragePath(storagePath);
		upload.setContentType("image/png");
		when(uploadRepository.findById(fileId)).thenReturn(Optional.of(upload));
		when(storageService.download(VERIFICATION_BUCKET, storagePath)).thenReturn(PNG_CONTENT);
		var admin = new User();
		admin.setId("507f1f77bcf86cd799439013");
		admin.setRole(UserRole.ADMIN);

		var result = service().read(fileId, new UserPrincipal(admin));
		try (var content = result.resource().getInputStream()) {
			assertArrayEquals(PNG_CONTENT, content.readAllBytes());
		}
		assertEquals("image/png", result.contentType());
		verify(storageService).download(VERIFICATION_BUCKET, storagePath);
		verify(gridFsTemplate, never()).findOne(any());
	}

	@Test
	void migratesLegacyGridFsEvidenceBeforeDeletingItsOriginal() throws Exception {
		var ownerId = new ObjectId("507f1f77bcf86cd799439011");
		var fileId = "507f1f77bcf86cd799439012";
		var upload = new VerificationUpload();
		upload.setId(fileId);
		upload.setOwnerId(ownerId);
		upload.setPurpose("utility-bills");
		var gridFsFile = org.mockito.Mockito.mock(GridFSFile.class);
		var gridFsResource = org.mockito.Mockito.mock(GridFsResource.class);
		when(uploadRepository.findByStoragePathIsNull()).thenReturn(List.of(upload));
		when(gridFsTemplate.findOne(any(Query.class))).thenReturn(gridFsFile);
		when(gridFsTemplate.getResource(gridFsFile)).thenReturn(gridFsResource);
		when(gridFsFile.getMetadata()).thenReturn(new Document("contentType", "image/png"));
		when(gridFsResource.getInputStream()).thenReturn(new ByteArrayInputStream(PNG_CONTENT));
		when(storageService.validateImage(PNG_CONTENT, "image/png")).thenReturn("image/png");
		when(storageService.upload(eq(VERIFICATION_BUCKET), anyString(), eq(PNG_CONTENT), eq("image/png")))
				.thenAnswer(invocation -> invocation.getArgument(1));

		service().migrateLegacyUploadsToSupabase();

		assertEquals("image/png", upload.getContentType());
		assertEquals(
				"verification/" + ownerId.toHexString() + "/utility-bills/" + fileId + ".png",
				upload.getStoragePath());
		var order = inOrder(storageService, uploadRepository, gridFsTemplate);
		order.verify(storageService).upload(
				eq(VERIFICATION_BUCKET), eq(upload.getStoragePath()), eq(PNG_CONTENT), eq("image/png"));
		order.verify(uploadRepository).save(upload);
		order.verify(gridFsTemplate).delete(any(Query.class));
	}

	@Test
	void doesNotAttachAnUploadAlreadyBoundToAnotherVerification() {
		var ownerId = new ObjectId("507f1f77bcf86cd799439011");
		var verificationId = new ObjectId("507f1f77bcf86cd799439012");
		var upload = new VerificationUpload();
		upload.setId("507f1f77bcf86cd799439013");
		upload.setOwnerId(ownerId);
		upload.setPurpose("utility-bills");
		upload.setVerificationId(new ObjectId("507f1f77bcf86cd799439014"));
		when(uploadRepository.findById(upload.getId())).thenReturn(Optional.of(upload));

		assertThrows(AccessDeniedException.class,
				() -> service().attach(ownerId.toHexString(), upload.getId(), "utility-bills", verificationId));

		verify(uploadRepository, never()).save(upload);
	}

	private VerificationFileService service() {
		return new VerificationFileService(
				gridFsTemplate, uploadRepository, storageService, VERIFICATION_BUCKET, 5 * 1024 * 1024);
	}
}
