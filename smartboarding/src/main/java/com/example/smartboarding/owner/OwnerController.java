package com.example.smartboarding.owner;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.smartboarding.common.ApiResponse;
import com.example.smartboarding.owner.dto.OwnerDashboardResponse;
import com.example.smartboarding.security.UserPrincipal;
import com.example.smartboarding.user.dto.ProfileUpdateRequest;
import com.example.smartboarding.user.dto.UserProfileResponse;
import com.example.smartboarding.owner.dto.OwnerWarningExplanationRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/owner")
public class OwnerController {
	private final OwnerService ownerService;
	private final OwnerDashboardService ownerDashboardService;

	public OwnerController(OwnerService ownerService, OwnerDashboardService ownerDashboardService) {
		this.ownerService = ownerService;
		this.ownerDashboardService = ownerDashboardService;
	}

	@GetMapping("/dashboard")
	public ResponseEntity<ApiResponse<OwnerDashboardResponse>> getDashboard(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Owner dashboard retrieved", ownerDashboardService.getDashboard(principal)));
	}

	@GetMapping("/profile")
	public ResponseEntity<ApiResponse<UserProfileResponse>> getProfile(
			@AuthenticationPrincipal UserPrincipal principal) {
		return ResponseEntity.ok(ApiResponse.success(
				"Owner profile retrieved", ownerService.getProfile(principal)));
	}

	@PutMapping("/profile")
	public ResponseEntity<ApiResponse<UserProfileResponse>> updateProfile(
			@AuthenticationPrincipal UserPrincipal principal,
			@Valid @RequestBody ProfileUpdateRequest request) {
		return ResponseEntity.ok(ApiResponse.success(
				"Owner profile updated", ownerService.updateProfile(principal, request)));
	}

	@PostMapping("/complaints/warning-explanation")
	public ResponseEntity<ApiResponse<Void>> submitWarningExplanation(
			@AuthenticationPrincipal UserPrincipal principal,
			@Valid @RequestBody OwnerWarningExplanationRequest request) {
		ownerService.submitWarningExplanation(principal, request);
		return ResponseEntity.ok(ApiResponse.success("Complaint warning explanation submitted", null));
	}
}
