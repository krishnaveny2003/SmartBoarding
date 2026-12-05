package com.example.smartboarding.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.access.AccessDeniedException;

import com.mongodb.client.result.UpdateResult;
import com.example.smartboarding.audit.AuditService;
import com.example.smartboarding.owner.OwnerProfile;
import com.example.smartboarding.owner.OwnerProfileRepository;
import com.example.smartboarding.owner.OwnerVerificationStatus;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.verification.dto.VerificationReviewRequest;
import com.example.smartboarding.verification.dto.VerificationSubmissionRequest;

@ExtendWith(MockitoExtension.class)
class VerificationServiceTests {
	@Mock
	private VerificationRequestRepository verificationRepository;

	@Mock
	private MongoTemplate mongoTemplate;

	@Mock
	private UserRepository userRepository;

	@Mock
	private OwnerProfileRepository ownerProfileRepository;

	@Mock
	private VerificationFileService fileService;

	@Mock
	private AuditService auditService;

	@Test
	void rejectsOwnerLookupForAnotherAccount() {
		var owner = owner("507f1f77bcf86cd799439011");

		assertThrows(AccessDeniedException.class,
				() -> service().getOwnerVerification(
						"507f1f77bcf86cd799439012", new UserPrincipal(owner)));

		verify(verificationRepository, never()).findFirstByOwnerIdOrderBySubmittedAtDesc(any());
	}

	@Test
	void queueReturnsSubmissionsWithMissingOwnersAsUnavailable() {
		var orphanedOwnerId = new ObjectId("507f1f77bcf86cd799439011");
		var validOwner = owner("507f1f77bcf86cd799439012");
		var orphanedRequest = new VerificationRequest();
		orphanedRequest.setId("507f1f77bcf86cd799439013");
		orphanedRequest.setOwnerId(orphanedOwnerId);
		var validRequest = new VerificationRequest();
		validRequest.setId("507f1f77bcf86cd799439014");
		validRequest.setOwnerId(new ObjectId(validOwner.getId()));

		when(verificationRepository.findAllByOrderBySubmittedAtDesc(any()))
				.thenReturn(List.of(orphanedRequest, validRequest));
		when(userRepository.findById(orphanedOwnerId.toHexString())).thenReturn(Optional.empty());
		when(userRepository.findById(validOwner.getId())).thenReturn(Optional.of(validOwner));

		var queue = service().getQueue();

		assertEquals(2, queue.size());
		assertEquals("Owner account unavailable", queue.get(0).ownerName());
		assertFalse(queue.get(0).ownerAvailable());
		assertEquals(validOwner.getId(), queue.get(1).ownerId());
		assertEquals(validOwner.getFullName(), queue.get(1).ownerName());
		assertTrue(queue.get(1).ownerAvailable());
	}

	@Test
	void createsRequestForAuthenticatedOwnerAndUsesSavedProfileAddress() {
		var owner = owner("507f1f77bcf86cd799439011");
		var profile = new OwnerProfile();
		profile.setUserId(new ObjectId(owner.getId()));
		profile.setNicNumber("NIC-PRIVATE");
		profile.setAddress("Owner address");
		var fileId = "507f1f77bcf86cd799439012";
		var deedId = "507f1f77bcf86cd799439013";
		when(ownerProfileRepository.findByUserId(new ObjectId(owner.getId()))).thenReturn(Optional.of(profile));
		when(verificationRepository.findFirstByOwnerIdOrderBySubmittedAtDesc(new ObjectId(owner.getId())))
				.thenReturn(Optional.empty());
		when(verificationRepository.save(any(VerificationRequest.class))).thenAnswer(invocation -> {
			var request = invocation.getArgument(0, VerificationRequest.class);
			request.setId(new ObjectId().toHexString());
			return request;
		});
		when(userRepository.findById(owner.getId())).thenReturn(Optional.of(owner));

		var result = service().submit(
				new VerificationSubmissionRequest("CEB-123", fileId, null, deedId),
				new UserPrincipal(owner));

		assertEquals(owner.getId(), result.ownerId());
		assertEquals("Owner address", result.propertyAddress());
		assertEquals(fileId, result.documentUrl());
		assertEquals(deedId, result.houseDeedUrl());
		verify(fileService).validateSubmissionFile(owner.getId(), fileId, "utility-bills");
		verify(fileService).validateSubmissionFile(owner.getId(), deedId, "house-deeds");
		verify(fileService).attach(owner.getId(), deedId, "house-deeds", new ObjectId(result.id()));
		verify(fileService, org.mockito.Mockito.times(2)).attach(any(), any(), any(), any());
	}

	@Test
	void detachesPreviouslyAttachedEvidenceWhenSubmissionAttachmentFails() {
		var owner = owner("507f1f77bcf86cd799439011");
		var ownerObjectId = new ObjectId(owner.getId());
		var profile = new OwnerProfile();
		profile.setUserId(ownerObjectId);
		profile.setAddress("Owner address");
		var billId = "507f1f77bcf86cd799439012";
		var nicId = "507f1f77bcf86cd799439013";
		when(ownerProfileRepository.findByUserId(ownerObjectId)).thenReturn(Optional.of(profile));
		when(verificationRepository.findFirstByOwnerIdOrderBySubmittedAtDesc(ownerObjectId))
				.thenReturn(Optional.empty());
		when(verificationRepository.save(any(VerificationRequest.class))).thenAnswer(invocation -> {
			var request = invocation.getArgument(0, VerificationRequest.class);
			request.setId("507f1f77bcf86cd799439014");
			return request;
		});
		doAnswer(invocation -> {
			if (nicId.equals(invocation.getArgument(1, String.class))) {
				throw new IllegalStateException("File metadata save failed");
			}
			return null;
		}).when(fileService).attach(anyString(), anyString(), anyString(), any(ObjectId.class));

		assertThrows(IllegalStateException.class,
				() -> service().submit(
						new VerificationSubmissionRequest("CEB-123", billId, nicId, null),
						new UserPrincipal(owner)));

		verify(verificationRepository).delete(any(VerificationRequest.class));
		verify(fileService).detach(owner.getId(), billId, new ObjectId("507f1f77bcf86cd799439014"));
	}

	@Test
	void updatesPendingRequestInPlaceAndKeepsExistingNicEvidence() {
		var owner = owner("507f1f77bcf86cd799439011");
		var ownerObjectId = new ObjectId(owner.getId());
		var verificationId = "507f1f77bcf86cd799439012";
		var oldDocumentId = "507f1f77bcf86cd799439013";
		var newDocumentId = "507f1f77bcf86cd799439014";
		var oldNicId = "507f1f77bcf86cd799439015";
		var oldDeedId = "507f1f77bcf86cd799439016";
		var profile = new OwnerProfile();
		profile.setUserId(ownerObjectId);
		profile.setAddress("Updated owner address");
		var verification = new VerificationRequest();
		verification.setId(verificationId);
		verification.setOwnerId(ownerObjectId);
		verification.setStatus(VerificationRequestStatus.PENDING);
		verification.setElectricityBillImageUrl(oldDocumentId);
		verification.setNicImageUrl(oldNicId);
		verification.setHouseDeedImageUrl(oldDeedId);
		when(ownerProfileRepository.findByUserId(ownerObjectId)).thenReturn(Optional.of(profile));
		when(verificationRepository.findFirstByOwnerIdOrderBySubmittedAtDesc(ownerObjectId))
				.thenReturn(Optional.of(verification));
		when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(VerificationRequest.class)))
				.thenAnswer(invocation -> {
					verification.setElectricityBillNumber("CEB-UPDATED");
					verification.setElectricityBillImageUrl(newDocumentId);
					verification.setSubmittedAddress("Updated owner address");
					return UpdateResult.acknowledged(1, 1L, null);
				});
		when(verificationRepository.findById(verificationId)).thenReturn(Optional.of(verification));
		when(userRepository.findById(owner.getId())).thenReturn(Optional.of(owner));

		var result = service().submit(
				new VerificationSubmissionRequest("CEB-UPDATED", newDocumentId, null, null),
				new UserPrincipal(owner));

		assertEquals(verificationId, result.id());
		assertEquals("Pending", result.status());
		assertEquals("CEB-UPDATED", result.electricityAccount());
		assertEquals(newDocumentId, result.documentUrl());
		assertEquals(oldNicId, result.nicImageUrl());
		assertEquals(oldDeedId, result.houseDeedUrl());
		assertEquals("Updated owner address", result.propertyAddress());
		verify(mongoTemplate).updateFirst(any(Query.class), any(Update.class), eq(VerificationRequest.class));
		verify(fileService).attach(owner.getId(), newDocumentId, "utility-bills", new ObjectId(verificationId));
		verify(fileService).deleteAttachedIfExists(owner.getId(), oldDocumentId, new ObjectId(verificationId));
	}

	@Test
	void rollsBackNewAttachmentWhenPendingRequestChangedBeforeUpdate() {
		var owner = owner("507f1f77bcf86cd799439011");
		var ownerObjectId = new ObjectId(owner.getId());
		var verificationId = "507f1f77bcf86cd799439012";
		var newDocumentId = "507f1f77bcf86cd799439014";
		var profile = new OwnerProfile();
		profile.setUserId(ownerObjectId);
		profile.setAddress("Owner address");
		var verification = new VerificationRequest();
		verification.setId(verificationId);
		verification.setOwnerId(ownerObjectId);
		verification.setStatus(VerificationRequestStatus.PENDING);
		verification.setElectricityBillImageUrl("507f1f77bcf86cd799439013");
		when(ownerProfileRepository.findByUserId(ownerObjectId)).thenReturn(Optional.of(profile));
		when(verificationRepository.findFirstByOwnerIdOrderBySubmittedAtDesc(ownerObjectId))
				.thenReturn(Optional.of(verification));
		when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(VerificationRequest.class)))
				.thenReturn(UpdateResult.acknowledged(0, 0L, null));

		assertThrows(VerificationConflictException.class,
				() -> service().submit(
						new VerificationSubmissionRequest("CEB-UPDATED", newDocumentId, null, null),
						new UserPrincipal(owner)));

		verify(fileService).detach(owner.getId(), newDocumentId, new ObjectId(verificationId));
		verify(verificationRepository, never()).save(any(VerificationRequest.class));
	}

	@Test
	void reviewUpdatesOwnerStatusAndCreatesAuditRecord() {
		var owner = owner("507f1f77bcf86cd799439011");
		var administrator = owner("507f1f77bcf86cd799439013");
		administrator.setRole(UserRole.ADMIN);
		var ownerObjectId = new ObjectId(owner.getId());
		var verification = new VerificationRequest();
		verification.setId("507f1f77bcf86cd799439012");
		verification.setOwnerId(ownerObjectId);
		verification.setStatus(VerificationRequestStatus.PENDING);
		var profile = new OwnerProfile();
		profile.setUserId(ownerObjectId);
		when(verificationRepository.findById(verification.getId())).thenReturn(Optional.of(verification));
		when(userRepository.findById(owner.getId())).thenReturn(Optional.of(owner));
		when(ownerProfileRepository.findByUserId(ownerObjectId)).thenReturn(Optional.of(profile));
		when(mongoTemplate.updateFirst(any(Query.class), any(Update.class), eq(VerificationRequest.class)))
				.thenAnswer(invocation -> {
					verification.setStatus(VerificationRequestStatus.APPROVED);
					verification.setAdminRemarks("Utility document verified against the owner profile.");
					verification.setReviewedBy(new ObjectId(administrator.getId()));
					return UpdateResult.acknowledged(1, 1L, null);
				});

		var response = service().review(
				verification.getId(),
				new VerificationReviewRequest("Approved", "Utility document verified against the owner profile."),
				new UserPrincipal(administrator));

		assertEquals("Approved", response.status());
		assertEquals(OwnerVerificationStatus.APPROVED, profile.getVerificationStatus());
		assertEquals(new ObjectId(administrator.getId()), profile.getVerifiedBy());
		verify(auditService).recordAdminAction(
				administrator, owner, "OWNER_VERIFICATION_APPROVED",
				"Owner verification request reviewed.",
				"Utility document verified against the owner profile.",
				"PENDING", "APPROVED");
	}

	private VerificationService service() {
		return new VerificationService(
				verificationRepository, mongoTemplate, userRepository, ownerProfileRepository, fileService, auditService);
	}

	private static User owner(String id) {
		var owner = new User();
		owner.setId(id);
		owner.setFullName("Test Owner");
		owner.setEmail("owner@example.test");
		owner.setRole(UserRole.OWNER);
		return owner;
	}
}
