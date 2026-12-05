package com.example.smartboarding.complaint;

import java.time.Instant;
import java.util.List;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.example.smartboarding.audit.AuditService;
import com.example.smartboarding.complaint.dto.ComplaintResponse;
import com.example.smartboarding.complaint.dto.CreateComplaintRequest;
import com.example.smartboarding.complaint.dto.UpdateComplaintStatusRequest;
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

	public StudentComplaintService(
			StudentComplaintRepository complaintRepository,
			MongoTemplate mongoTemplate,
			UserRepository userRepository,
			AuditService auditService) {
		this.complaintRepository = complaintRepository;
		this.mongoTemplate = mongoTemplate;
		this.userRepository = userRepository;
		this.auditService = auditService;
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
		complaint.setStatus(ComplaintStatus.SUBMITTED);
		complaint.setSubmittedAt(now);
		complaint.setCreatedAt(now);
		complaint.setUpdatedAt(now);
		var saved = complaintRepository.save(complaint);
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
		if ((nextStatus == ComplaintStatus.RESOLVED || nextStatus == ComplaintStatus.REJECTED)
				&& (request.resolutionNotes() == null || request.resolutionNotes().trim().length() < 5)) {
			throw new IllegalArgumentException("Resolution notes are required for resolved or rejected complaints.");
		}

		var now = Instant.now();
		complaint.setStatus(nextStatus);
		complaint.setResolutionNotes(clean(request.resolutionNotes()));
		complaint.setResolvedBy(principal.getUser().getFullName());
		complaint.setResolvedAt(nextStatus == ComplaintStatus.RESOLVED || nextStatus == ComplaintStatus.REJECTED
				? now : null);
		complaint.setUpdatedAt(now);
		var saved = complaintRepository.save(complaint);
		auditService.recordAuthenticationEvent(
				principal.getUser(),
				"COMPLAINT_STATUS_UPDATED",
				"Complaint " + saved.getComplaintNumber() + " changed from "
						+ previousStatus + " to " + nextStatus);
		return toResponse(saved, UserRole.ADMIN);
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
				complaint.getResolvedAt());
	}

	private static String clean(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}
}
