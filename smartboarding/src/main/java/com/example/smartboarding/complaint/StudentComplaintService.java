package com.example.smartboarding.complaint;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.example.smartboarding.audit.AuditService;
import com.example.smartboarding.complaint.dto.ComplaintResponse;
import com.example.smartboarding.complaint.dto.CreateComplaintRequest;
import com.example.smartboarding.complaint.dto.UpdateComplaintStatusRequest;
import com.example.smartboarding.notification.NotificationService;
import com.example.smartboarding.notification.NotificationType;
import com.example.smartboarding.storage.SupabaseStorageService;
import com.example.smartboarding.owner.OwnerProfileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import com.example.smartboarding.property.PropertyStatus;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.User;
import com.example.smartboarding.user.UserRepository;
import com.example.smartboarding.user.UserRole;

@Service
public class StudentComplaintService {
	private final StudentComplaintRepository complaintRepository;
	private final MongoTemplate mongoTemplate;
	private final UserRepository userRepository;
	private final AuditService auditService;
	private final NotificationService notificationService;
	private final SupabaseStorageService storageService;
	private final String evidenceBucket;
	private final int complaintWarningThreshold;
	private final OwnerProfileRepository ownerProfileRepository;

	public StudentComplaintService(
			StudentComplaintRepository complaintRepository,
			MongoTemplate mongoTemplate,
			UserRepository userRepository,
			AuditService auditService,
			NotificationService notificationService,
			SupabaseStorageService storageService,
			@Value("${app.supabase.verification-bucket:verification-evidence}") String evidenceBucket,
			@Value("${app.complaints.warning-verified-threshold:3}") int complaintWarningThreshold,
			OwnerProfileRepository ownerProfileRepository) {
		this.complaintRepository = complaintRepository;
		this.mongoTemplate = mongoTemplate;
		this.userRepository = userRepository;
		this.auditService = auditService;
		this.notificationService = notificationService;
		this.storageService = storageService;
		this.evidenceBucket = evidenceBucket;
		this.complaintWarningThreshold = complaintWarningThreshold;
		this.ownerProfileRepository = ownerProfileRepository;
	}

	public ComplaintResponse submit(CreateComplaintRequest request, UserPrincipal principal) {
		var studentId = requireRole(principal, UserRole.STUDENT);
		var category = ComplaintCategory.fromInput(request.category());
		var now = Instant.now();

		ObjectId propertyId = null;
		ObjectId ownerId = null;
		var targetName = clean(request.targetName());
		var ownerName = (String) null;

		if (request.targetId() != null && !request.targetId().isBlank()) {
			if (!ObjectId.isValid(request.targetId().trim())) {
				throw new IllegalArgumentException("Enter a valid property reference.");
			}
			propertyId = new ObjectId(request.targetId().trim());
			var property = mongoTemplate.findById(propertyId, Document.class, "properties");
			if (property == null || property.getString("status") == null
					|| PropertyStatus.valueOf(property.getString("status")) == PropertyStatus.DELETED
					|| PropertyStatus.valueOf(property.getString("status")) == PropertyStatus.SUSPENDED
					|| PropertyStatus.valueOf(property.getString("status")) != PropertyStatus.ACTIVE) {
				throw new IllegalArgumentException("The referenced property is not available for complaint submission.");
			}
			ownerId = property.getObjectId("ownerId");
			targetName = property.getString("propertyName");
			if (ownerId != null) {
				ownerName = userRepository.findById(ownerId.toHexString())
						.map(User::getFullName).orElse(null);
			}
		}
		if (targetName == null) {
			targetName = "General Complaint";
		}
		var finalTargetName = targetName;

		var student = principal.getUser();
		var complaint = new StudentComplaint();
		complaint.setComplaintNumber("CMP-" + Long.toString(System.currentTimeMillis(), 36).toUpperCase());
		complaint.setStudentId(studentId);
		complaint.setPropertyId(propertyId);
		complaint.setOwnerId(ownerId);
		complaint.setSubmittedBy(student.getFullName());
		complaint.setStudentEmail(student.getEmail());
		complaint.setTargetType(propertyId == null ? "General" : "Property");
		complaint.setTargetName(targetName);
		complaint.setOwnerName(ownerName);
		complaint.setCategory(category);
		complaint.setCategoryDisplay(clean(request.category()));
		complaint.setTitle(request.title().trim());
		complaint.setDescription(request.description().trim());
		complaint.setStatus(ComplaintStatus.RECEIVED);
		complaint.setSubmittedAt(now);
		complaint.setCreatedAt(now);
		complaint.setUpdatedAt(now);
		complaint.setStatusHistory(List.of(new ComplaintStatusHistory(
				ComplaintStatus.RECEIVED, "SYSTEM", "SmartBoarding", "Complaint submitted and received.", now)));
		var saved = complaintRepository.save(complaint);
		if (ownerId != null) {
			notificationService.createComplaint(ownerId, NotificationType.COMPLAINT_SUBMITTED,
					"New complaint received",
					"A new complaint was submitted for " + finalTargetName + ".",
					new ObjectId(saved.getId()), "/owner/complaints");
		}
		userRepository.findByRole(UserRole.ADMIN).forEach(admin ->
				notificationService.createComplaint(new ObjectId(admin.getId()),
						NotificationType.COMPLAINT_SUBMITTED,
						"New complaint submitted",
						"A complaint was submitted against " + finalTargetName + ".",
						new ObjectId(saved.getId()), "/admin/complaints"));
		auditService.recordAuthenticationEvent(student, "COMPLAINT_SUBMITTED",
				"Complaint " + saved.getComplaintNumber() + " submitted for " + finalTargetName);
		return toResponse(saved, principal.getRole());
	}

	public List<ComplaintResponse> list(UserPrincipal principal) {
		var role = principal == null ? null : principal.getRole();
		if (role == UserRole.STUDENT) {
			var studentId = requireRole(principal, UserRole.STUDENT);
			return complaintRepository.findByStudentIdOrderBySubmittedAtDesc(studentId).stream()
					.map(value -> toResponse(value, role)).toList();
		}
		if (role == UserRole.OWNER) {
			var ownerId = requireRole(principal, UserRole.OWNER);
			return complaintRepository.findByOwnerIdOrderBySubmittedAtDesc(ownerId).stream()
					.map(value -> toResponse(value, role)).toList();
		}
		if (role == UserRole.ADMIN) {
			return complaintRepository.findAllByOrderBySubmittedAtDesc().stream()
					.map(value -> toResponse(value, role)).toList();
		}
		throw new AccessDeniedException("You cannot view complaints.");
	}

	public ComplaintResponse getOwnDetail(String complaintId, UserPrincipal principal) {
		var complaint = findComplaint(complaintId);
		if (principal.getRole() == UserRole.STUDENT
				&& !requireRole(principal, UserRole.STUDENT).equals(complaint.getStudentId())) {
			throw new ComplaintNotFoundException();
		}
		if (principal.getRole() == UserRole.OWNER
				&& !requireRole(principal, UserRole.OWNER).equals(complaint.getOwnerId())) {
			throw new ComplaintNotFoundException();
		}
		if (principal.getRole() != UserRole.STUDENT
				&& principal.getRole() != UserRole.OWNER
				&& principal.getRole() != UserRole.ADMIN) {
			throw new AccessDeniedException("You cannot view complaint details.");
		}
		return toResponse(complaint, principal.getRole());
	}

	public ComplaintResponse updateStatus(
			String complaintId,
			UpdateComplaintStatusRequest request,
			UserPrincipal principal) {
		if (principal == null || principal.getRole() != UserRole.ADMIN) {
			throw new AccessDeniedException("Only administrators can update complaint status.");
		}
		var complaint = findComplaint(complaintId);
		var previousStatus = complaint.getStatus();
		var nextStatus = ComplaintStatus.fromInput(request.status());
		if (nextStatus == ComplaintStatus.COMPLETED && previousStatus != ComplaintStatus.VERIFICATION) {
			throw new IllegalArgumentException("A complaint can only be completed after admin verification.");
		}
		if ((nextStatus == ComplaintStatus.COMPLETED || nextStatus == ComplaintStatus.REJECTED)
				&& (request.resolutionNotes() == null || request.resolutionNotes().trim().length() < 5)) {
			throw new IllegalArgumentException("Resolution notes are required for resolved or rejected complaints.");
		}

		var now = Instant.now();
		complaint.setStatus(nextStatus);
		complaint.setResolutionNotes(clean(request.resolutionNotes()));
		complaint.setResolvedBy(principal.getUser().getFullName());
		complaint.setResolvedAt(nextStatus == ComplaintStatus.COMPLETED || nextStatus == ComplaintStatus.REJECTED
				? now : null);
		complaint.setUpdatedAt(now);
		appendHistory(complaint, nextStatus, "ADMIN", principal.getUser().getFullName(), request.resolutionNotes(), now);
		var saved = complaintRepository.save(complaint);
		auditService.recordAuthenticationEvent(
				principal.getUser(),
				"COMPLAINT_STATUS_UPDATED",
				"Complaint " + saved.getComplaintNumber() + " changed from "
						+ previousStatus + " to " + nextStatus);
		return toResponse(saved, UserRole.ADMIN);
	}

	public ComplaintResponse acknowledge(String complaintId, UserPrincipal principal) {
		return ownerTransition(complaintId, ComplaintStatus.RECEIVED, "Complaint acknowledged.",
				principal, false);
	}

	public ComplaintResponse processing(String complaintId, UpdateComplaintStatusRequest request,
			UserPrincipal principal) {
		var complaint = requireOwnerComplaint(complaintId, principal);
		complaint.setInvestigationNotes(clean(request.resolutionNotes()));
		return ownerTransition(complaint, ComplaintStatus.PROCESSING,
				request.resolutionNotes(), principal);
	}

	public ComplaintResponse submitResolution(String complaintId, UpdateComplaintStatusRequest request,
			UserPrincipal principal) {
		var complaint = requireOwnerComplaint(complaintId, principal);
		if (request.resolutionNotes() == null || request.resolutionNotes().trim().length() < 5) {
			throw new IllegalArgumentException("Resolution explanation is required.");
		}
		complaint.setResolutionNotes(request.resolutionNotes().trim());
		complaint.setInvestigationNotes(
				complaint.getInvestigationNotes() == null ? null : complaint.getInvestigationNotes());
		var saved = ownerTransition(complaint, ComplaintStatus.RESOLUTION_SUBMITTED,
				request.resolutionNotes(), principal);
		notificationService.createComplaint(complaint.getStudentId(),
				NotificationType.COMPLAINT_RESOLUTION_SUBMITTED,
				"Resolution submitted",
				"The owner submitted a resolution for " + saved.complaintNumber() + " and requested verification.",
				new ObjectId(complaintId), "/student/reviews-complaints");
		userRepository.findByRole(UserRole.ADMIN).forEach(admin ->
				notificationService.createComplaint(new ObjectId(admin.getId()),
						NotificationType.COMPLAINT_RESOLUTION_SUBMITTED,
						"Resolution requires verification",
						"An owner submitted resolution evidence for " + saved.complaintNumber() + ".",
						new ObjectId(complaintId), "/admin/complaints"));
		return saved;
	}

	public ComplaintResponse studentFeedback(String complaintId, boolean resolved, String notes,
			UserPrincipal principal) {
		var studentId = requireRole(principal, UserRole.STUDENT);
		var complaint = findComplaint(complaintId);
		if (!Objects.equals(studentId, complaint.getStudentId())) {
			throw new ComplaintNotFoundException();
		}
		if (complaint.getStatus() != ComplaintStatus.RESOLUTION_SUBMITTED
				&& complaint.getStatus() != ComplaintStatus.VERIFICATION) {
			throw new IllegalArgumentException("Resolution feedback is only available after owner resolution.");
		}
		var now = Instant.now();
		complaint.setStudentResolutionFeedback(clean(notes));
		complaint.setStudentVerifiedAt(now);
		if (resolved) {
			complaint.setStatus(ComplaintStatus.VERIFICATION);
			appendHistory(complaint, ComplaintStatus.VERIFICATION, "STUDENT",
					principal.getUser().getFullName(), "Student confirmed the resolution.", now);
		} else {
			complaint.setStatus(ComplaintStatus.REOPENED);
			appendHistory(complaint, ComplaintStatus.REOPENED, "STUDENT",
					principal.getUser().getFullName(), clean(notes), now);
			notificationService.createComplaint(complaint.getOwnerId(),
					NotificationType.COMPLAINT_RESOLUTION_DISPUTED,
					"Resolution disputed",
					"The student reported that the issue remains unresolved.",
					new ObjectId(complaintId), "/owner/complaints");
		}
		userRepository.findByRole(UserRole.ADMIN).forEach(admin ->
				notificationService.createComplaint(new ObjectId(admin.getId()),
						resolved ? NotificationType.COMPLAINT_RESOLUTION_SUBMITTED
								: NotificationType.COMPLAINT_RESOLUTION_DISPUTED,
						resolved ? "Student confirmed resolution" : "Student disputed resolution",
						resolved ? "Student feedback is ready for admin verification."
								: "Student reported the resolution was insufficient.",
						new ObjectId(complaintId), "/admin/complaints"));
		complaint.setUpdatedAt(now);
		return toResponse(complaintRepository.save(complaint), UserRole.STUDENT);
	}

	public ComplaintResponse adminApprove(String complaintId, UpdateComplaintStatusRequest request,
			UserPrincipal principal) {
		requireRole(principal, UserRole.ADMIN);
		var complaint = findComplaint(complaintId);
		if (complaint.getStatus() != ComplaintStatus.VERIFICATION
				&& complaint.getStatus() != ComplaintStatus.RESOLUTION_SUBMITTED) {
			throw new IllegalArgumentException("Only a submitted resolution can be approved.");
		}
		return adminDecision(complaint, ComplaintStatus.COMPLETED, request.resolutionNotes(), principal);
	}

	public ComplaintResponse adminReject(String complaintId, UpdateComplaintStatusRequest request,
			UserPrincipal principal) {
		requireRole(principal, UserRole.ADMIN);
		var complaint = findComplaint(complaintId);
		if (request.resolutionNotes() == null || request.resolutionNotes().trim().length() < 5) {
			throw new IllegalArgumentException("A rejection reason is required.");
		}
		var saved = adminDecision(complaint, ComplaintStatus.REJECTED, request.resolutionNotes(), principal);
		maybeWarnOwner(complaint.getOwnerId());
		return saved;
	}

	public ComplaintResponse reopen(String complaintId, UpdateComplaintStatusRequest request,
			UserPrincipal principal) {
		var complaint = findComplaint(complaintId);
		String actorRole;
		String actorName;
		if (principal != null && principal.getRole() == UserRole.ADMIN) {
			requireRole(principal, UserRole.ADMIN);
			actorRole = "ADMIN";
			actorName = principal.getUser().getFullName();
		} else if (principal != null && principal.getRole() == UserRole.STUDENT) {
			var studentId = requireRole(principal, UserRole.STUDENT);
			if (!Objects.equals(studentId, complaint.getStudentId())) {
				throw new ComplaintNotFoundException();
			}
			actorRole = "STUDENT";
			actorName = principal.getUser().getFullName();
		} else {
			throw new AccessDeniedException("Only the student or an administrator can reopen a complaint.");
		}
		var now = Instant.now();
		complaint.setStatus(ComplaintStatus.REOPENED);
		complaint.setAdminRemarks(clean(request.resolutionNotes()));
		appendHistory(complaint, ComplaintStatus.REOPENED, actorRole,
				actorName, request.resolutionNotes(), now);
		complaint.setUpdatedAt(now);
		var saved = complaintRepository.save(complaint);
		if (complaint.getOwnerId() != null) {
			notificationService.createComplaint(complaint.getOwnerId(), NotificationType.COMPLAINT_REOPENED,
					"Complaint reopened", "An administrator reopened " + complaint.getComplaintNumber() + ".",
					new ObjectId(complaintId), "/owner/complaints");
		}
		auditService.recordAuthenticationEvent(principal.getUser(), "COMPLAINT_REOPENED",
				"Complaint " + complaint.getComplaintNumber() + " reopened.");
		return toResponse(saved, UserRole.ADMIN);
	}

	private ComplaintResponse ownerTransition(String complaintId, ComplaintStatus nextStatus, String notes,
			UserPrincipal principal, boolean resolution) {
		var complaint = requireOwnerComplaint(complaintId, principal);
		return ownerTransition(complaint, nextStatus, notes, principal);
	}

	private ComplaintResponse ownerTransition(StudentComplaint complaint, ComplaintStatus nextStatus,
			String notes, UserPrincipal principal) {
		var previousStatus = complaint.getStatus();
		var now = Instant.now();
		if (previousStatus == ComplaintStatus.COMPLETED || previousStatus == ComplaintStatus.REJECTED) {
			throw new IllegalArgumentException("A closed complaint cannot be changed by the owner.");
		}
		complaint.setStatus(nextStatus);
		complaint.setUpdatedAt(now);
		appendHistory(complaint, nextStatus, "OWNER", principal.getUser().getFullName(), notes, now);
		var saved = complaintRepository.save(complaint);
		var targetStudentId = complaint.getStudentId();
		notificationService.createComplaint(targetStudentId,
				nextStatus == ComplaintStatus.PROCESSING
						? NotificationType.COMPLAINT_PROCESSING : NotificationType.COMPLAINT_RECEIVED,
				nextStatus == ComplaintStatus.PROCESSING
						? "Complaint processing" : "Complaint acknowledged",
				nextStatus == ComplaintStatus.PROCESSING
						? "The owner is now investigating " + complaint.getComplaintNumber() + "."
						: "The owner acknowledged " + complaint.getComplaintNumber() + ".",
				new ObjectId(saved.getId()),
				"/student/reviews-complaints");
		auditService.recordAuthenticationEvent(principal.getUser(), "COMPLAINT_OWNER_UPDATED",
				"Complaint " + saved.getComplaintNumber() + " changed from " + previousStatus
						+ " to " + nextStatus);
		return toResponse(saved, UserRole.OWNER);
	}

	private StudentComplaint requireOwnerComplaint(String complaintId, UserPrincipal principal) {
		var ownerId = requireRole(principal, UserRole.OWNER);
		var complaint = findComplaint(complaintId);
		if (!Objects.equals(ownerId, complaint.getOwnerId())) {
			throw new ComplaintNotFoundException();
		}
		return complaint;
	}

	private ComplaintResponse adminDecision(StudentComplaint complaint, ComplaintStatus nextStatus,
			String notes, UserPrincipal principal) {
		var previousStatus = complaint.getStatus();
		var now = Instant.now();
		complaint.setStatus(nextStatus);
		complaint.setAdminRemarks(clean(notes));
		complaint.setResolutionNotes(clean(notes));
		complaint.setResolvedBy(principal.getUser().getFullName());
		complaint.setResolvedAt(now);
		complaint.setUpdatedAt(now);
		appendHistory(complaint, nextStatus, "ADMIN", principal.getUser().getFullName(), notes, now);
		var saved = complaintRepository.save(complaint);
		var notificationType = nextStatus == ComplaintStatus.COMPLETED
				? NotificationType.COMPLAINT_RESOLUTION_APPROVED
				: NotificationType.COMPLAINT_RESOLUTION_REJECTED;
		var title = nextStatus == ComplaintStatus.COMPLETED
				? "Resolution approved" : "Resolution rejected";
		notificationService.createComplaint(complaint.getStudentId(), notificationType,
				title, "An administrator " + (nextStatus == ComplaintStatus.COMPLETED
						? "approved" : "rejected") + " the resolution for " + complaint.getComplaintNumber() + ".",
				new ObjectId(saved.getId()), "/student/reviews-complaints");
		notificationService.createComplaint(complaint.getOwnerId(), notificationType,
				title, "The resolution for " + complaint.getComplaintNumber() + " was "
						+ (nextStatus == ComplaintStatus.COMPLETED ? "approved" : "rejected") + " by the admin.",
				new ObjectId(saved.getId()), "/owner/complaints");
		auditService.recordAuthenticationEvent(principal.getUser(), "COMPLAINT_ADMIN_VERIFICATION",
				"Complaint " + saved.getComplaintNumber() + " changed from " + previousStatus
						+ " to " + nextStatus);
		if (nextStatus == ComplaintStatus.COMPLETED) {
			maybeWarnOwner(complaint.getOwnerId());
		}
		return toResponse(saved, UserRole.ADMIN);
	}

	private void maybeWarnOwner(ObjectId ownerId) {
		if (ownerId == null) {
			return;
		}
		var complaints = complaintRepository.findByOwnerIdOrderBySubmittedAtDesc(ownerId);
		var verifiedCount = complaints.stream()
				.filter(value -> value.getStatus() == ComplaintStatus.COMPLETED)
				.count();
		if (verifiedCount < complaintWarningThreshold) {
			return;
		}
		var warningKey = "complaint-warning-" + ownerId.toHexString();
		if (!notificationService.hasComplaintWarning(ownerId)) {
			var profile = ownerProfileRepository.findByUserId(ownerId).orElse(null);
			if (profile != null) {
				profile.setComplaintWarningAt(Instant.now());
				profile.setComplaintWarningReason(
						verifiedCount + " verified complaints reached the configured accountability threshold.");
				profile.setUpdatedAt(Instant.now());
				ownerProfileRepository.save(profile);
			}
			userRepository.findByRole(UserRole.ADMIN).forEach(admin ->
					notificationService.createComplaint(new ObjectId(admin.getId()),
							NotificationType.COMPLAINT_OWNER_WARNING,
							"Owner accountability warning",
							"Owner " + ownerId.toHexString() + " has " + verifiedCount
									+ " verified complaints. Administrative review is recommended.",
							null, "/admin/owners"));
			notificationService.createComplaint(ownerId, NotificationType.COMPLAINT_OWNER_WARNING,
					"Complaint accountability warning",
					"You have " + verifiedCount
							+ " verified complaints. Please review your complaint history and submit improvements.",
					null, "/owner/complaints");
		}
		auditService.recordAuthenticationEvent(null, "OWNER_COMPLAINT_WARNING",
				warningKey + ": " + verifiedCount + " verified complaints.");
	}

	private static void appendHistory(StudentComplaint complaint, ComplaintStatus status,
			String actorRole, String actorName, String notes, Instant changedAt) {
		var history = new java.util.ArrayList<>(complaint.getStatusHistory());
		history.add(new ComplaintStatusHistory(status, actorRole, actorName, clean(notes), changedAt));
		complaint.setStatusHistory(history);
	}

	public ComplaintResponse uploadEvidence(
			String complaintId,
			MultipartFile file,
			UserPrincipal principal) {
		if (file == null || file.isEmpty()) {
			throw new IllegalArgumentException("Select a supporting image.");
		}
		var complaint = findComplaint(complaintId);
		var role = principal == null ? null : principal.getRole();
		if (role == UserRole.STUDENT) {
			var studentId = requireRole(principal, UserRole.STUDENT);
			if (!Objects.equals(studentId, complaint.getStudentId())) {
				throw new ComplaintNotFoundException();
			}
		} else if (role == UserRole.OWNER) {
			requireOwnerComplaint(complaintId, principal);
		} else if (role != UserRole.ADMIN) {
			throw new AccessDeniedException("You cannot add complaint evidence.");
		}
		try {
			var content = file.getBytes();
			var contentType = storageService.validateImage(content, file.getContentType());
			var extension = SupabaseStorageService.extensionFor(contentType);
			var objectPath = "complaints/" + complaintId + "/"
					+ role.name().toLowerCase(java.util.Locale.ROOT) + "-"
					+ UUID.randomUUID() + "." + extension;
			storageService.upload(evidenceBucket, objectPath, content, contentType);
			var evidence = new ComplaintEvidence(objectPath, contentType, role.name(), Instant.now());
			var evidenceList = new java.util.ArrayList<>(complaint.getEvidence());
			evidenceList.add(evidence);
			complaint.setEvidence(evidenceList);
			complaint.setUpdatedAt(Instant.now());
			return toResponse(complaintRepository.save(complaint), role);
		} catch (java.io.IOException exception) {
			throw new IllegalArgumentException("The selected evidence could not be read.");
		}
	}

	public byte[] downloadEvidence(
			String complaintId,
			String objectPath,
			UserPrincipal principal) {
		var complaint = findComplaint(complaintId);
		var role = principal == null ? null : principal.getRole();
		if (role == UserRole.STUDENT) {
			var studentId = requireRole(principal, UserRole.STUDENT);
			if (!Objects.equals(studentId, complaint.getStudentId())) {
				throw new ComplaintNotFoundException();
			}
		} else if (role == UserRole.OWNER) {
			requireOwnerComplaint(complaintId, principal);
		} else if (role != UserRole.ADMIN) {
			throw new AccessDeniedException("You cannot download complaint evidence.");
		}
		var permitted = complaint.getEvidence().stream()
				.anyMatch(value -> Objects.equals(value.getObjectPath(), objectPath));
		if (!permitted) {
			throw new ComplaintNotFoundException();
		}
		return storageService.download(evidenceBucket, objectPath);
	}

	public String evidenceContentType(
			String complaintId,
			String objectPath,
			UserPrincipal principal) {
		var complaint = findComplaint(complaintId);
		var role = principal == null ? null : principal.getRole();
		if (role == UserRole.STUDENT) {
			var studentId = requireRole(principal, UserRole.STUDENT);
			if (!Objects.equals(studentId, complaint.getStudentId())) {
				throw new ComplaintNotFoundException();
			}
		} else if (role == UserRole.OWNER) {
			requireOwnerComplaint(complaintId, principal);
		} else if (role != UserRole.ADMIN) {
			throw new AccessDeniedException("You cannot download complaint evidence.");
		}
		return complaint.getEvidence().stream()
				.filter(value -> Objects.equals(value.getObjectPath(), objectPath))
				.map(ComplaintEvidence::getContentType)
				.filter(Objects::nonNull)
				.findFirst()
				.orElse("application/octet-stream");
	}

	private StudentComplaint findComplaint(String complaintId) {
		if (complaintId == null || !ObjectId.isValid(complaintId)) {
			throw new ComplaintNotFoundException();
		}
		return complaintRepository.findById(complaintId).orElseThrow(ComplaintNotFoundException::new);
	}

	private static ObjectId requireRole(UserPrincipal principal, UserRole role) {
		if (principal == null || principal.getRole() != role) {
			throw new AccessDeniedException("Only " + role.name().toLowerCase() + " users can perform this operation.");
		}
		if (!ObjectId.isValid(principal.getUser().getId())) {
			throw new AccessDeniedException("The authenticated account is invalid.");
		}
		return new ObjectId(principal.getUser().getId());
	}

	private static ComplaintResponse toResponse(StudentComplaint complaint, UserRole role) {
		return new ComplaintResponse(
				complaint.getId(),
				complaint.getComplaintNumber(),
				complaint.getCategoryDisplay() == null
						? (complaint.getCategory() == null ? "Other" : complaint.getCategory().name())
						: complaint.getCategoryDisplay(),
				complaint.getTargetName(),
				complaint.getOwnerName(),
				complaint.getSubmittedBy(),
				role == UserRole.OWNER ? null : complaint.getStudentEmail(),
				complaint.getTitle(),
				complaint.getDescription(),
				complaint.getStatus() == null ? "Submitted" : complaint.getStatus().toFrontend(),
				complaint.getResolutionNotes(),
				complaint.getSubmittedAt(),
				complaint.getResolvedAt(),
				complaint.getInvestigationNotes(),
				complaint.getAdminRemarks(),
				complaint.getStudentResolutionFeedback(),
				complaint.getEvidence().stream().map(evidence ->
						new com.example.smartboarding.complaint.dto.ComplaintEvidenceResponse(
								evidence.getObjectPath(), evidence.getContentType(),
								evidence.getUploadedByRole(), evidence.getUploadedAt())).toList(),
				complaint.getStatusHistory().stream().map(history ->
						new com.example.smartboarding.complaint.dto.ComplaintStatusHistoryResponse(
								history.getStatus() == null ? null : history.getStatus().toFrontend(),
								history.getActorRole(), history.getActorName(),
								history.getNotes(), history.getChangedAt())).toList());
	}

	private static String clean(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
