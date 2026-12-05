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

import com.example.smartboarding.common.ApiResponse;
import com.example.smartboarding.complaint.dto.ComplaintResponse;
import com.example.smartboarding.complaint.dto.CreateComplaintRequest;
import com.example.smartboarding.complaint.dto.UpdateComplaintStatusRequest;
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
}
