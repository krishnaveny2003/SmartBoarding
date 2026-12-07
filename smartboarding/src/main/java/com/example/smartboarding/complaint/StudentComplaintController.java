package com.example.smartboarding.complaint;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.MediaType;

import com.example.smartboarding.common.ApiResponse;
import com.example.smartboarding.complaint.dto.ComplaintResponse;
import com.example.smartboarding.complaint.dto.CreateComplaintRequest;
import com.example.smartboarding.complaint.dto.UpdateComplaintStatusRequest;
import com.example.smartboarding.complaint.dto.ComplaintFeedbackRequest;
import com.example.smartboarding.security.UserPrincipal;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/complaints")
public class StudentComplaintController {
	private final StudentComplaintService complaintService;

	public StudentComplaintController(StudentComplaintService complaintService) {
		this.complaintService = complaintService;
	}

	@PostMapping
	public ResponseEntity<ApiResponse<ComplaintResponse>> submit(
			@Valid @RequestBody CreateComplaintRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
				"Complaint submitted", complaintService.submit(request, principal)));
	}

	@GetMapping
	public ResponseEntity<ApiResponse<List<ComplaintResponse>>> list(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Complaints retrieved", complaintService.list(principal)));
	}

	@GetMapping("/my")
	public ResponseEntity<ApiResponse<List<ComplaintResponse>>> listMy(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Your complaints retrieved", complaintService.list(principal)));
	}

	@GetMapping("/{complaintId}")
	public ResponseEntity<ApiResponse<ComplaintResponse>> getDetail(
			@PathVariable("complaintId") String complaintId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Complaint retrieved", complaintService.getOwnDetail(complaintId, principal)));
	}

	@PutMapping("/{complaintId}/status")
	public ResponseEntity<ApiResponse<ComplaintResponse>> updateStatus(
			@PathVariable("complaintId") String complaintId,
			@Valid @RequestBody UpdateComplaintStatusRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Complaint status updated", complaintService.updateStatus(complaintId, request, principal)));
	}

	@PutMapping("/{complaintId}/acknowledge")
	public ResponseEntity<ApiResponse<ComplaintResponse>> acknowledge(
			@PathVariable("complaintId") String complaintId,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Complaint acknowledged", complaintService.acknowledge(complaintId, principal)));
	}

	@PutMapping("/{complaintId}/processing")
	public ResponseEntity<ApiResponse<ComplaintResponse>> processing(
			@PathVariable("complaintId") String complaintId,
			@Valid @RequestBody UpdateComplaintStatusRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Complaint processing", complaintService.processing(complaintId, request, principal)));
	}

	@PutMapping("/{complaintId}/resolution")
	public ResponseEntity<ApiResponse<ComplaintResponse>> submitResolution(
			@PathVariable("complaintId") String complaintId,
			@Valid @RequestBody UpdateComplaintStatusRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Resolution submitted", complaintService.submitResolution(complaintId, request, principal)));
	}

	@PostMapping("/{complaintId}/feedback")
	public ResponseEntity<ApiResponse<ComplaintResponse>> studentFeedback(
			@PathVariable("complaintId") String complaintId,
			@Valid @RequestBody ComplaintFeedbackRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Resolution feedback recorded",
				complaintService.studentFeedback(complaintId, request.resolved(), request.notes(), principal)));
	}

	@PostMapping("/{complaintId}/approve")
	public ResponseEntity<ApiResponse<ComplaintResponse>> approveResolution(
			@PathVariable("complaintId") String complaintId,
			@Valid @RequestBody UpdateComplaintStatusRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Resolution approved", complaintService.adminApprove(complaintId, request, principal)));
	}

	@PostMapping("/{complaintId}/reject")
	public ResponseEntity<ApiResponse<ComplaintResponse>> rejectResolution(
			@PathVariable("complaintId") String complaintId,
			@Valid @RequestBody UpdateComplaintStatusRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Resolution rejected", complaintService.adminReject(complaintId, request, principal)));
	}

	@PostMapping("/{complaintId}/reopen")
	public ResponseEntity<ApiResponse<ComplaintResponse>> reopen(
			@PathVariable("complaintId") String complaintId,
			@Valid @RequestBody UpdateComplaintStatusRequest request,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Complaint reopened", complaintService.reopen(complaintId, request, principal)));
	}

	@PostMapping(value = "/{complaintId}/evidence", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<ApiResponse<ComplaintResponse>> uploadEvidence(
			@PathVariable("complaintId") String complaintId,
			@RequestPart("file") MultipartFile file,
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Complaint evidence uploaded",
				complaintService.uploadEvidence(complaintId, file, principal)));
	}

	@GetMapping("/{complaintId}/evidence")
	public ResponseEntity<byte[]> downloadEvidence(
			@PathVariable("complaintId") String complaintId,
			@RequestParam("path") String objectPath,
			@AuthenticationPrincipal UserPrincipal principal) {
		var content = complaintService.downloadEvidence(complaintId, objectPath, principal);
		var contentType = complaintService.evidenceContentType(complaintId, objectPath, principal);
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(contentType))
				.header("Content-Disposition", "inline")
				.body(content);
	}
}
