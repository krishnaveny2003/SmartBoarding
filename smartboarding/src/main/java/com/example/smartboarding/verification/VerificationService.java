package com.example.smartboarding.verification;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.example.smartboarding.audit.AuditService;
import com.example.smartboarding.owner.OwnerProfile;
import com.example.smartboarding.owner.OwnerProfileRepository;
import com.example.smartboarding.owner.OwnerVerificationStatus;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserNotFoundException;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserRole;
import com.example.smartboarding.verification.dto.VerificationResponse;
import com.example.smartboarding.verification.dto.VerificationReviewRequest;
import com.example.smartboarding.verification.dto.VerificationSubmissionRequest;

@Service
public class VerificationService {
	private static final Logger logger = LoggerFactory.getLogger(VerificationService.class);
	private static final int ADMIN_QUEUE_LIMIT = 500;

	private final VerificationRequestRepository verificationRepository;
	private final MongoTemplate mongoTemplate;
	private final UserRepository userRepository;
	private final OwnerProfileRepository ownerProfileRepository;
	private final VerificationFileService fileService;
	private final AuditService auditService;

	public VerificationService(
			VerificationRequestRepository verificationRepository,
			MongoTemplate mongoTemplate,
			UserRepository userRepository,
			OwnerProfileRepository ownerProfileRepository,
			VerificationFileService fileService,
			AuditService auditService) {
		this.verificationRepository = verificationRepository;
		this.mongoTemplate = mongoTemplate;
		this.userRepository = userRepository;
		this.ownerProfileRepository = ownerProfileRepository;
		this.fileService = fileService;
		this.auditService = auditService;
	}

	public List<VerificationResponse> getQueue() {
		return verificationRepository.findAllByOrderBySubmittedAtDesc(PageRequest.of(0, ADMIN_QUEUE_LIMIT))
				.stream().map(this::toQueueResponse).toList();
	}

	public VerificationResponse getOwnerVerification(String ownerId, UserPrincipal principal) {
		var ownerObjectId = parseObjectId(ownerId);
		var principalUser = principal.getUser();
		if (principal.getRole() != UserRole.ADMIN
				&& (principal.getRole() != UserRole.OWNER || !principalUser.getId().equals(ownerId))) {
			throw new AccessDeniedException("You cannot access another user's verification record.");
		}
		return verificationRepository.findFirstByOwnerIdOrderBySubmittedAtDesc(ownerObjectId)
				.map(this::toResponse)
				.orElse(null);
	}

	public String upload(String ownerId, String purpose, org.springframework.web.multipart.MultipartFile file) {
		return fileService.upload(ownerId, purpose, file);
	}

	public VerificationResponse submit(VerificationSubmissionRequest request, UserPrincipal principal) {
		var owner = principal.getUser();
		if (principal.getRole() != UserRole.OWNER) {
			throw new AccessDeniedException("Only house owners can submit verification documents.");
		}
		var ownerObjectId = parseObjectId(owner.getId());
		var ownerProfile = ownerProfileRepository.findByUserId(ownerObjectId)
				.orElseThrow(UserNotFoundException::new);
		if (!StringUtils.hasText(ownerProfile.getAddress())) {
			throw new IllegalArgumentException("Add an owner address to your profile before submitting verification.");
		}
		var currentRequest = verificationRepository.findFirstByOwnerIdOrderBySubmittedAtDesc(ownerObjectId);
		if (currentRequest.isPresent()) {
			var currentStatus = currentRequest.get().getStatus();
			if (currentStatus != VerificationRequestStatus.PENDING
					&& currentStatus != VerificationRequestStatus.REJECTED
					&& currentStatus != VerificationRequestStatus.CORRECTION_REQUESTED) {
				throw new VerificationConflictException(
						"Only pending, rejected, or correction-requested verification records can be updated.");
			}
		}
		var documentId = request.documentUrl().trim();
		fileService.validateSubmissionFile(owner.getId(), documentId, "utility-bills");
		var nicImageId = StringUtils.hasText(request.nicImageUrl()) ? request.nicImageUrl().trim() : null;
		if (nicImageId != null) {
			fileService.validateSubmissionFile(owner.getId(), nicImageId, "nic");
		}
		var houseDeedId = StringUtils.hasText(request.houseDeedUrl()) ? request.houseDeedUrl().trim() : null;
		if (houseDeedId != null) {
			fileService.validateSubmissionFile(owner.getId(), houseDeedId, "house-deeds");
		}
		if (currentRequest.isPresent()
				&& currentRequest.get().getStatus() == VerificationRequestStatus.PENDING) {
			return updatePendingSubmission(
					currentRequest.get(),
					owner,
					ownerProfile,
					request.electricityAccount().trim(),
					documentId,
					nicImageId,
					houseDeedId);
		}

		var verification = new VerificationRequest();
		verification.setOwnerId(ownerObjectId);
		verification.setElectricityBillNumber(request.electricityAccount().trim());
		verification.setElectricityBillImageUrl(documentId);
		verification.setNicImageUrl(nicImageId);
		verification.setHouseDeedImageUrl(houseDeedId);
		verification.setSubmittedAddress(ownerProfile.getAddress());
		verification.setStatus(VerificationRequestStatus.PENDING);
		verification.setSubmittedAt(Instant.now());
		var savedVerification = verificationRepository.save(verification);
		var attachedFileIds = new ArrayList<String>();
		var savedVerificationId = new ObjectId(savedVerification.getId());
		try {
			fileService.attach(owner.getId(), documentId, "utility-bills", savedVerificationId);
			attachedFileIds.add(documentId);
			if (nicImageId != null) {
				fileService.attach(owner.getId(), nicImageId, "nic", savedVerificationId);
				attachedFileIds.add(nicImageId);
			}
			if (houseDeedId != null) {
				fileService.attach(owner.getId(), houseDeedId, "house-deeds", savedVerificationId);
				attachedFileIds.add(houseDeedId);
			}
		} catch (RuntimeException exception) {
			try {
				verificationRepository.delete(savedVerification);
			} catch (RuntimeException cleanupException) {
				exception.addSuppressed(cleanupException);
				logger.warn("Unable to remove a verification request after an attachment failure: {}",
						cleanupException.getClass().getSimpleName());
			}
			for (var fileId : attachedFileIds) {
				try {
					fileService.detach(owner.getId(), fileId, savedVerificationId);
				} catch (RuntimeException cleanupException) {
					exception.addSuppressed(cleanupException);
					logger.warn("Unable to detach a temporary verification upload after submission failure: {}",
							cleanupException.getClass().getSimpleName());
				}
			}
			throw exception;
		}

		ownerProfile.setVerificationStatus(OwnerVerificationStatus.PENDING);
		ownerProfile.setVerifiedBy(null);
		ownerProfile.setVerifiedAt(null);
		ownerProfile.setUpdatedAt(Instant.now());
		ownerProfileRepository.save(ownerProfile);
		return toResponse(savedVerification);
	}

	private VerificationResponse updatePendingSubmission(
			VerificationRequest verification,
			User owner,
			OwnerProfile ownerProfile,
			String electricityAccount,
			String documentId,
			String requestedNicImageId,
			String requestedHouseDeedId) {
		var verificationId = parseObjectId(verification.getId());
		var previousDocumentId = verification.getElectricityBillImageUrl();
		var previousNicImageId = verification.getNicImageUrl();
		var previousHouseDeedId = verification.getHouseDeedImageUrl();
		var nicImageId = requestedNicImageId == null ? previousNicImageId : requestedNicImageId;
		var houseDeedId = requestedHouseDeedId == null ? previousHouseDeedId : requestedHouseDeedId;
		var newlyAttachedFileIds = new ArrayList<String>();
		VerificationRequest savedVerification;

		try {
			if (!documentId.equals(previousDocumentId)) {
				fileService.attach(owner.getId(), documentId, "utility-bills", verificationId);
				newlyAttachedFileIds.add(documentId);
			}
			if (requestedNicImageId != null && !requestedNicImageId.equals(previousNicImageId)) {
				fileService.attach(owner.getId(), requestedNicImageId, "nic", verificationId);
				newlyAttachedFileIds.add(requestedNicImageId);
			}
			if (requestedHouseDeedId != null && !requestedHouseDeedId.equals(previousHouseDeedId)) {
				fileService.attach(owner.getId(), requestedHouseDeedId, "house-deeds", verificationId);
				newlyAttachedFileIds.add(requestedHouseDeedId);
			}

			var update = new Update()
					.set("electricityBillNumber", electricityAccount)
					.set("electricityBillImageUrl", documentId)
					.set("submittedAddress", ownerProfile.getAddress())
					.set("submittedAt", Instant.now());
			if (requestedNicImageId != null) {
				update.set("nicImageUrl", requestedNicImageId);
			}
			if (requestedHouseDeedId != null) {
				update.set("houseDeedImageUrl", requestedHouseDeedId);
			}
			var updateResult = mongoTemplate.updateFirst(
					Query.query(Criteria.where("_id").is(verificationId)
							.and("status").is(VerificationRequestStatus.PENDING)
							.and("submittedAt").is(verification.getSubmittedAt())),
					update,
					VerificationRequest.class);
			if (updateResult.getMatchedCount() != 1) {
				throw new VerificationConflictException(
						"The verification request changed while your update was being submitted.");
			}
		} catch (RuntimeException exception) {
			for (var fileId : newlyAttachedFileIds) {
				try {
					fileService.detach(owner.getId(), fileId, verificationId);
				} catch (RuntimeException cleanupException) {
					exception.addSuppressed(cleanupException);
					logger.warn("Unable to detach a temporary verification upload after an update failure: {}",
							cleanupException.getClass().getSimpleName());
				}
			}
			throw exception;
		}

		savedVerification = verificationRepository.findById(verification.getId())
				.orElseThrow(VerificationNotFoundException::new);
		deleteSupersededFile(owner.getId(), previousDocumentId, documentId, verificationId);
		deleteSupersededFile(owner.getId(), previousNicImageId, nicImageId, verificationId);
		deleteSupersededFile(owner.getId(), previousHouseDeedId, houseDeedId, verificationId);
		return toResponse(savedVerification);
	}

	private void deleteSupersededFile(
			String ownerId,
			String previousFileId,
			String replacementFileId,
			ObjectId verificationId) {
		if (!StringUtils.hasText(previousFileId) || previousFileId.equals(replacementFileId)) {
			return;
		}
		try {
			fileService.deleteAttachedIfExists(ownerId, previousFileId, verificationId);
		} catch (RuntimeException exception) {
			logger.warn("Unable to remove superseded verification evidence: {}",
					exception.getClass().getSimpleName());
		}
	}

	public VerificationResponse review(
			String verificationId,
			VerificationReviewRequest review,
			UserPrincipal administrator) {
		if (!ObjectId.isValid(verificationId)) {
			throw new VerificationNotFoundException();
		}
		if (!StringUtils.hasText(review.reviewNotes())) {
			throw new IllegalArgumentException("Review notes are required.");
		}
		var verification = verificationRepository.findById(verificationId)
				.orElseThrow(VerificationNotFoundException::new);
		if (verification.getStatus() != VerificationRequestStatus.PENDING) {
			throw new VerificationConflictException("Only pending verification requests can be reviewed.");
		}
		var owner = userRepository.findById(verification.getOwnerId().toHexString())
				.orElseThrow(UserNotFoundException::new);
		var ownerProfile = ownerProfileRepository.findByUserId(verification.getOwnerId())
				.orElseThrow(UserNotFoundException::new);
		var status = parseReviewAction(review.action());
		var previousStatus = verification.getStatus();
		var updatedAt = Instant.now();
		var reviewUpdate = new Update()
				.set("status", status)
				.set("adminRemarks", review.reviewNotes().trim())
				.set("reviewedBy", new ObjectId(administrator.getUser().getId()))
				.set("reviewedAt", updatedAt);
		var updateResult = mongoTemplate.updateFirst(
				Query.query(Criteria.where("_id").is(new ObjectId(verificationId))
						.and("status").is(VerificationRequestStatus.PENDING)
						.and("submittedAt").is(verification.getSubmittedAt())),
				reviewUpdate,
				VerificationRequest.class);
		if (updateResult.getMatchedCount() != 1) {
			throw new VerificationConflictException(
					"The verification request changed while the administrator was reviewing it.");
		}
		var savedVerification = verificationRepository.findById(verificationId)
				.orElseThrow(VerificationNotFoundException::new);

		if (status == VerificationRequestStatus.APPROVED) {
			ownerProfile.setVerificationStatus(OwnerVerificationStatus.APPROVED);
			ownerProfile.setVerifiedBy(new ObjectId(administrator.getUser().getId()));
			ownerProfile.setVerifiedAt(Instant.now());
		} else if (status == VerificationRequestStatus.REJECTED) {
			ownerProfile.setVerificationStatus(OwnerVerificationStatus.REJECTED);
			ownerProfile.setVerifiedBy(new ObjectId(administrator.getUser().getId()));
			ownerProfile.setVerifiedAt(Instant.now());
		} else {
			ownerProfile.setVerificationStatus(OwnerVerificationStatus.PENDING);
			ownerProfile.setVerifiedBy(null);
			ownerProfile.setVerifiedAt(null);
		}
		ownerProfile.setUpdatedAt(Instant.now());
		ownerProfileRepository.save(ownerProfile);
		auditService.recordAdminAction(
				administrator.getUser(),
				owner,
				"OWNER_VERIFICATION_" + status.name(),
				"Owner verification request reviewed.",
				review.reviewNotes().trim(),
				previousStatus == null ? null : previousStatus.name(),
				status.name());
		return toResponse(savedVerification);
	}

	private VerificationResponse toResponse(VerificationRequest verification) {
		var owner = userRepository.findById(verification.getOwnerId().toHexString())
				.orElseThrow(UserNotFoundException::new);
		return toResponse(verification, owner);
	}

	private VerificationResponse toQueueResponse(VerificationRequest verification) {
		var owner = userRepository.findById(verification.getOwnerId().toHexString()).orElse(null);
		if (owner == null) {
			logger.warn("Verification request {} references missing owner {}",
					verification.getId(), verification.getOwnerId());
		}
		return toResponse(verification, owner);
	}

	private VerificationResponse toResponse(VerificationRequest verification, User owner) {
		var ownerProfile = ownerProfileRepository.findByUserId(verification.getOwnerId())
				.orElse(null);
		var reviewerName = verification.getReviewedBy() == null ? null
				: userRepository.findById(verification.getReviewedBy().toHexString())
						.map(User::getFullName).orElse(null);
		return new VerificationResponse(
				verification.getId(),
				verification.getOwnerId().toHexString(),
				owner == null ? "Owner account unavailable" : owner.getFullName(),
				owner == null ? null : owner.getEmail(),
				owner == null ? null : owner.getPhone(),
				ownerProfile == null ? null : ownerProfile.getNicNumber(),
				verification.getSubmittedAddress(),
				verification.getElectricityBillNumber(),
				verification.getSubmittedAt(),
				toDisplayStatus(verification.getStatus()),
				verification.getAdminRemarks(),
				reviewerName,
				verification.getReviewedAt(),
				verification.getElectricityBillImageUrl(),
				verification.getNicImageUrl(),
				verification.getHouseDeedImageUrl(),
				owner != null);
	}

	private static VerificationRequestStatus parseReviewAction(String action) {
		return switch (action.trim().toLowerCase(Locale.ROOT)) {
			case "approved" -> VerificationRequestStatus.APPROVED;
			case "rejected" -> VerificationRequestStatus.REJECTED;
			case "correction requested" -> VerificationRequestStatus.CORRECTION_REQUESTED;
			default -> throw new IllegalArgumentException("Unsupported verification decision.");
		};
	}

	private static String toDisplayStatus(VerificationRequestStatus status) {
		if (status == null) {
			return null;
		}
		return switch (status) {
			case CORRECTION_REQUESTED -> "Correction Requested";
			case PENDING -> "Pending";
			case APPROVED -> "Approved";
			case REJECTED -> "Rejected";
		};
	}

	private static ObjectId parseObjectId(String value) {
		if (!ObjectId.isValid(value)) {
			throw new VerificationNotFoundException();
		}
		return new ObjectId(value);
	}
}
